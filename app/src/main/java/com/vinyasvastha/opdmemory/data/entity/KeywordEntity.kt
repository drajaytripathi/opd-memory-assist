package com.vinyasvastha.opdmemory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "keywords",
    indices = [Index(value = ["title"], unique = true)]
)
data class KeywordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "image_path")
    val imagePath: String? = null,
    // Shown to the user as the keyword's "Description"
    @ColumnInfo(name = "notes")
    val notes: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "pinned", defaultValue = "0")
    val pinned: Boolean = false,
    // 0 = never opened; drives the Recent list on the home screen
    @ColumnInfo(name = "last_opened_at", defaultValue = "0")
    val lastOpenedAt: Long = 0
)
