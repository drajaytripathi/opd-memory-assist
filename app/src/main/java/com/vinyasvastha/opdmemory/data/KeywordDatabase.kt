package com.vinyasvastha.opdmemory.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vinyasvastha.opdmemory.data.dao.KeywordDao
import com.vinyasvastha.opdmemory.data.dao.ReferenceDao
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordLinkEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordTagCrossRef
import com.vinyasvastha.opdmemory.data.entity.ReferenceIndicationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray

@Database(
    entities = [
        KeywordEntity::class,
        KeywordLinkEntity::class,
        GlobalTagEntity::class,
        KeywordTagCrossRef::class,
        ReferenceIndicationEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KeywordDatabase : RoomDatabase() {

    abstract fun keywordDao(): KeywordDao
    abstract fun referenceDao(): ReferenceDao

    companion object {
        @Volatile
        private var INSTANCE: KeywordDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `reference_indications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `disease_name` TEXT NOT NULL,
                        `drug_name` TEXT NOT NULL,
                        `indication_class` TEXT NOT NULL,
                        `description` TEXT
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reference_indications_disease_name` ON `reference_indications` (`disease_name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reference_indications_drug_name` ON `reference_indications` (`drug_name`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reference_indications_disease_name_drug_name_indication_class` ON `reference_indications` (`disease_name`, `drug_name`, `indication_class`)")
            }
        }

        // v4 (app 1.004): Pinned and Recent for the home screen. Existing rows are kept.
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `keywords` ADD COLUMN `pinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `keywords` ADD COLUMN `last_opened_at` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): KeywordDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KeywordDatabase::class.java,
                    "opd_memory.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    // Never wipe user data on an upgrade; only the pre-release v1 schema has no migration
                    .fallbackToDestructiveMigrationFrom(1)
                    .addCallback(DatabaseCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(private val appContext: Context) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.let { database ->
                        populateInitialClinicalData(database.keywordDao())
                        populateReferenceDatabase(appContext, database.referenceDao())
                    }
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.let { database ->
                        populateReferenceDatabase(appContext, database.referenceDao())
                    }
                }
            }
        }

        private suspend fun populateReferenceDatabase(context: Context, referenceDao: ReferenceDao) {
            try {
                if (referenceDao.getCount() > 0) return
                val jsonString = context.assets.open("reference_indications.json").bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonString)
                val list = mutableListOf<ReferenceIndicationEntity>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        ReferenceIndicationEntity(
                            diseaseName = obj.getString("diseaseName"),
                            drugName = obj.getString("drugName"),
                            indicationClass = obj.getString("indicationClass"),
                            description = if (obj.has("description") && !obj.isNull("description")) obj.getString("description") else null
                        )
                    )
                }
                referenceDao.insertAll(list)
            } catch (e: Exception) {
                e.printStackTrace()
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
