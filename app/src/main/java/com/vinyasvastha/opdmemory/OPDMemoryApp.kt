package com.vinyasvastha.opdmemory

import android.app.Application
import com.vinyasvastha.opdmemory.data.KeywordDatabase
import com.vinyasvastha.opdmemory.data.repository.KeywordRepository
import com.vinyasvastha.opdmemory.service.BackupManager
import com.vinyasvastha.opdmemory.service.ImageStorageManager

class OPDMemoryApp : Application() {

    val database by lazy { KeywordDatabase.getInstance(this) }
    val repository by lazy { KeywordRepository(database.keywordDao(), database.referenceDao()) }
    val imageStorageManager by lazy { ImageStorageManager(this) }
    val backupManager by lazy { BackupManager(this, repository) }

    override fun onCreate() {
        super.onCreate()
    }
}
