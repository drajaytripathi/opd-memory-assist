package com.vinyasvastha.opdmemory.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vinyasvastha.opdmemory.data.dao.KeywordDao
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordLinkEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordTagCrossRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        KeywordEntity::class,
        KeywordLinkEntity::class,
        GlobalTagEntity::class,
        KeywordTagCrossRef::class
    ],
    version = 2,
    exportSchema = false
)
abstract class KeywordDatabase : RoomDatabase() {

    abstract fun keywordDao(): KeywordDao

    companion object {
        @Volatile
        private var INSTANCE: KeywordDatabase? = null

        fun getInstance(context: Context): KeywordDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KeywordDatabase::class.java,
                    "opd_memory.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Pre-populate with initial OPD clinical examples
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.let { database ->
                        populateInitialClinicalData(database.keywordDao())
                    }
                }
            }
        }

        private suspend fun populateInitialClinicalData(dao: KeywordDao) {
            val initialKeywords = listOf(
                "Heart Burn", "Sucral O", "Pantop DSR", "do ECG",
                "GERD", "NSAID Gastritis", "Acid Peptic Disease",
                "Chest Pain", "Palpitation", "Syncope", "Angina",
                "Oral Aphthous Ulcer", "Duodenal Ulcer",
                "Bronchial Asthma", "Levosalbutamol", "Budecort Inhaler", "Deriphyllin", "Dry Cough",
                "Type 2 DM", "Metformin", "Glimepiride", "Empagliflozin", "PCOS", "Spironolactone", "Hypertension", "Telmisartan", "Amlodipine"
            )

            val idMap = mutableMapOf<String, Long>()
            initialKeywords.forEach { title ->
                val id = dao.insertKeyword(KeywordEntity(title = title))
                if (id > 0) {
                    idMap[title] = id
                } else {
                    dao.getKeywordByTitle(title)?.let { idMap[title] = it.id }
                }
            }

            val links = listOf(
                // Heart Burn links
                "Heart Burn" to "Sucral O",
                "Heart Burn" to "Pantop DSR",
                "Heart Burn" to "do ECG",

                // Pantop DSR links
                "Pantop DSR" to "GERD",
                "Pantop DSR" to "NSAID Gastritis",
                "Pantop DSR" to "Acid Peptic Disease",

                // do ECG links
                "do ECG" to "Chest Pain",
                "do ECG" to "Palpitation",
                "do ECG" to "Syncope",
                "do ECG" to "Angina",

                // Sucral O links
                "Sucral O" to "Oral Aphthous Ulcer",
                "Sucral O" to "Duodenal Ulcer",

                // Respiratory
                "Bronchial Asthma" to "Levosalbutamol",
                "Bronchial Asthma" to "Budecort Inhaler",
                "Bronchial Asthma" to "Deriphyllin",
                "Dry Cough" to "Levosalbutamol",
                "Dry Cough" to "Bronchial Asthma",

                // Metabolic / Cardio cluster
                "Type 2 DM" to "Metformin",
                "Type 2 DM" to "Glimepiride",
                "Type 2 DM" to "Empagliflozin",
                "PCOS" to "Metformin",
                "PCOS" to "Spironolactone",
                "Hypertension" to "Spironolactone",
                "Hypertension" to "Telmisartan",
                "Hypertension" to "Amlodipine"
            )

            links.forEach { (a, b) ->
                val idA = idMap[a]
                val idB = idMap[b]
                if (idA != null && idB != null && idA != idB) {
                    dao.insertLink(KeywordLinkEntity(nodeAId = idA, nodeBId = idB))
                }
            }

            // Populate Default Global Specialization Tags
            val defaultTags = listOf("Cardiology", "Pedia", "ENT", "Gastro", "Pulmo", "General Med")
            val tagIdMap = mutableMapOf<String, Long>()
            defaultTags.forEach { tagName ->
                val tagId = dao.insertGlobalTag(GlobalTagEntity(name = tagName))
                if (tagId > 0) {
                    tagIdMap[tagName] = tagId
                } else {
                    dao.getTagByName(tagName)?.let { tagIdMap[tagName] = it.id }
                }
            }

            // Assign Tags to Initial Keywords
            val keywordTagAssignments = listOf(
                "Cardiology" to listOf("do ECG", "Chest Pain", "Palpitation", "Syncope", "Angina", "Hypertension", "Telmisartan", "Amlodipine"),
                "Gastro" to listOf("Heart Burn", "Sucral O", "Pantop DSR", "GERD", "NSAID Gastritis", "Acid Peptic Disease", "Duodenal Ulcer"),
                "Pulmo" to listOf("Bronchial Asthma", "Levosalbutamol", "Budecort Inhaler", "Deriphyllin", "Dry Cough"),
                "ENT" to listOf("Oral Aphthous Ulcer", "Dry Cough"),
                "Pedia" to listOf("Levosalbutamol", "Oral Aphthous Ulcer", "Sucral O"),
                "General Med" to listOf("Type 2 DM", "Metformin", "Glimepiride", "Empagliflozin", "PCOS", "Spironolactone")
            )

            keywordTagAssignments.forEach { (tagName, kwList) ->
                val tagId = tagIdMap[tagName]
                if (tagId != null) {
                    kwList.forEach { kwTitle ->
                        val kwId = idMap[kwTitle]
                        if (kwId != null) {
                            dao.insertKeywordTag(KeywordTagCrossRef(keywordId = kwId, tagId = tagId))
                        }
                    }
                }
            }
        }
    }
}
