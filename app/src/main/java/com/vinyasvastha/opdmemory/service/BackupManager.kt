package com.vinyasvastha.opdmemory.service

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.vinyasvastha.opdmemory.data.repository.KeywordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class BackupResult {
    data class Success(val message: String, val filePath: String? = null) : BackupResult()
    data class Error(val error: String) : BackupResult()
}

class BackupManager(
    private val context: Context,
    private val repository: KeywordRepository
) {

    suspend fun exportToLocalFile(): BackupResult = withContext(Dispatchers.IO) {
        try {
            val jsonContent = repository.exportToJson()
            val backupsDir = File(context.filesDir, "backups")
            if (!backupsDir.exists()) backupsDir.mkdirs()

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val backupFile = File(backupsDir, "OPD_Memory_Backup_$timestamp.json")
            backupFile.writeText(jsonContent)

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                backupFile
            )

            BackupResult.Success("Backup created successfully: ${backupFile.name}", backupFile.absolutePath)
        } catch (e: Exception) {
            BackupResult.Error("Failed to export backup: ${e.localizedMessage}")
        }
    }

    suspend fun importFromLocalUri(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val stringBuilder = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    var line: String? = reader.readLine()
                    while (line != null) {
                        stringBuilder.append(line)
                        line = reader.readLine()
                    }
                }
            }

            val jsonString = stringBuilder.toString()
            if (jsonString.isBlank()) {
                return@withContext BackupResult.Error("Selected backup file is empty.")
            }

            repository.importFromJson(jsonString)
            BackupResult.Success("Database successfully restored from backup file!")
        } catch (e: Exception) {
            BackupResult.Error("Failed to restore backup: ${e.localizedMessage}")
        }
    }

    /**
     * Uploads the backup JSON directly to Google Drive via Drive REST API v3.
     * Uses standard HttpURLConnection without heavy SDKs to keep APK under 8MB.
     */
    suspend fun uploadToGoogleDrive(accessToken: String): BackupResult = withContext(Dispatchers.IO) {
        try {
            val jsonContent = repository.exportToJson()
            val fileName = "OPD_Memory_Backup_${System.currentTimeMillis()}.json"

            val boundary = "====" + System.currentTimeMillis() + "===="
            val url = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doInput = true
                doOutput = true
                useCaches = false
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }

            conn.outputStream.use { out ->
                val writer = OutputStreamWriter(out, "UTF-8")
                // Metadata part
                writer.write("--$boundary\r\n")
                writer.write("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                writer.write("{\"name\": \"$fileName\", \"mimeType\": \"application/json\"}\r\n")

                // Media part
                writer.write("--$boundary\r\n")
                writer.write("Content-Type: application/json\r\n\r\n")
                writer.write(jsonContent)
                writer.write("\r\n--$boundary--\r\n")
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                BackupResult.Success("Successfully backed up to your Google Drive!")
            } else {
                val errorMsg = conn.errorStream?.bufferedReader()?.readText() ?: "HTTP $responseCode"
                BackupResult.Error("Google Drive upload error: $errorMsg")
            }
        } catch (e: Exception) {
            BackupResult.Error("Drive backup error: ${e.localizedMessage}")
        }
    }
}
