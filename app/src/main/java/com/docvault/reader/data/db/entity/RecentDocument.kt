package com.docvault.reader.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_documents")
data class RecentDocument(
    @PrimaryKey
    val path: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val lastOpened: Long = System.currentTimeMillis(),
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val isFavorite: Boolean = false
)
