package com.vinyasvastha.opdmemory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "keyword_links",
    foreignKeys = [
        ForeignKey(
            entity = KeywordEntity::class,
            parentColumns = ["id"],
            childColumns = ["node_a_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = KeywordEntity::class,
            parentColumns = ["id"],
            childColumns = ["node_b_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["node_a_id", "node_b_id"], unique = true),
        Index(value = ["node_b_id"])
    ]
)
data class KeywordLinkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "node_a_id")
    val nodeAId: Long,
    @ColumnInfo(name = "node_b_id")
    val nodeBId: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
