package com.vinyasvastha.opdmemory.data.dao

import com.vinyasvastha.opdmemory.data.model.ReferenceDiseaseCount
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vinyasvastha.opdmemory.data.entity.ReferenceIndicationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReferenceDao {

    @Query("SELECT * FROM reference_indications WHERE disease_name LIKE '%' || :query || '%' OR drug_name LIKE '%' || :query || '%' ORDER BY disease_name ASC, indication_class ASC")
    fun searchAny(query: String): Flow<List<ReferenceIndicationEntity>>

    @Query("SELECT * FROM reference_indications WHERE disease_name = :diseaseName ORDER BY indication_class ASC, drug_name ASC")
    fun getIndicationsForDisease(diseaseName: String): Flow<List<ReferenceIndicationEntity>>

    @Query("SELECT * FROM reference_indications WHERE drug_name = :drugName ORDER BY indication_class ASC, disease_name ASC")
    fun getIndicationsForDrug(drugName: String): Flow<List<ReferenceIndicationEntity>>

    @Query("SELECT DISTINCT disease_name FROM reference_indications WHERE disease_name LIKE '%' || :query || '%' ORDER BY disease_name ASC LIMIT 25")
    suspend fun getMatchingDiseases(query: String): List<String>

    @Query("SELECT DISTINCT drug_name FROM reference_indications WHERE drug_name LIKE '%' || :query || '%' ORDER BY drug_name ASC LIMIT 25")
    suspend fun getMatchingDrugs(query: String): List<String>

    @Query("SELECT DISTINCT disease_name FROM reference_indications ORDER BY disease_name ASC")
    fun getAllDiseases(): Flow<List<String>>

    @Query("""
        SELECT disease_name AS name, COUNT(*) AS cnt FROM reference_indications
        GROUP BY disease_name ORDER BY disease_name COLLATE NOCASE ASC
    """)
    fun getDiseaseCounts(): Flow<List<ReferenceDiseaseCount>>

    @Query("SELECT COUNT(*) FROM reference_indications")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(indications: List<ReferenceIndicationEntity>)
}
