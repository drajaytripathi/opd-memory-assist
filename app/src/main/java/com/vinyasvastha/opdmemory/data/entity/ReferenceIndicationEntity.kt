package com.vinyasvastha.opdmemory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reference_indications",
    indices = [
        Index(value = ["disease_name"]),
        Index(value = ["drug_name"]),
        Index(value = ["disease_name", "drug_name", "indication_class"], unique = true)
    ]
)
data class ReferenceIndicationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "disease_name")
    val diseaseName: String,
    @ColumnInfo(name = "drug_name")
    val drugName: String,
    @ColumnInfo(name = "indication_class")
    val indicationClass: String, // "CLASS_1_DM" (disease-modifying) or "CLASS_2_SYM" (symptomatic); not a first/second-line ranking
    @ColumnInfo(name = "description")
    val description: String? = null
)
