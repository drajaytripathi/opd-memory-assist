package com.vinyasvastha.opdmemory.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class ImageStorageManager(private val context: Context) {

    private val photosDir: File
        get() {
            val dir = File(context.filesDir, "drug_photos")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

    fun createTempCameraUri(): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, "camera")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val tempFile = File(cacheDir, "temp_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return Pair(uri, tempFile)
    }

    suspend fun saveAndCompressImage(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val destFile = File(photosDir, "drug_${System.currentTimeMillis()}.webp")

        // Read orientation
        var orientation = ExifInterface.ORIENTATION_NORMAL
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            try {
                val exif = androidx.exifinterface.media.ExifInterface(input)
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } catch (_: Exception) {
            }
        }

        // Decode bitmap bounds first to scale down
        var options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        }

        val maxDimension = 800
        var sampleSize = 1
        val (origWidth, origHeight) = Pair(options.outWidth, options.outHeight)
        if (origHeight > maxDimension || origWidth > maxDimension) {
            val halfHeight = origHeight / 2
            val halfWidth = origWidth / 2
            while ((halfHeight / sampleSize) >= maxDimension && (halfWidth / sampleSize) >= maxDimension) {
                sampleSize *= 2
            }
        }

        options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inJustDecodeBounds = false
        }

        val decodedBitmap: Bitmap? = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        }

        requireNotNull(decodedBitmap) { "Unable to decode image from Uri" }

        // Correct rotation if needed
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        }

        val rotatedBitmap = if (!matrix.isIdentity) {
            Bitmap.createBitmap(
                decodedBitmap,
                0,
                0,
                decodedBitmap.width,
                decodedBitmap.height,
                matrix,
                true
            )
        } else {
            decodedBitmap
        }

        // Compress to WebP (Lossy 80%)
        FileOutputStream(destFile).use { out ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                rotatedBitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 80, out)
            } else {
                @Suppress("DEPRECATION")
                rotatedBitmap.compress(Bitmap.CompressFormat.WEBP, 80, out)
            }
        }

        destFile.absolutePath
    }

    fun getFile(path: String): File {
        return File(path)
    }
}
