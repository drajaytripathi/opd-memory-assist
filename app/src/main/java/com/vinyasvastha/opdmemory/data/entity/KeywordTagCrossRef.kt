package com.vinyasvastha.opdmemory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "keyword_tag_links",
    primaryKeys = ["keyword_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = KeywordEntity::class,
            parentColumns = ["id"],
            childColumns = ["keyword_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GlobalTagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tag_id"])
    ]
)
data class KeywordTagCrossRef(
    @ColumnInfo(name = "keyword_id")
    val keywordId: Long,
    @ColumnInfo(name = "tag_id")
    val tagId: Long
)
