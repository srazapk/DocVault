package com.docvault.reader.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val documentPath: String,
    val documentName: String,
    val page: Int,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)
