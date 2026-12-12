package com.docvault.reader.data.db.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.docvault.reader.data.db.entity.Bookmark

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): LiveData<List<Bookmark>>

    @Query("SELECT * FROM bookmarks WHERE documentPath = :path ORDER BY page ASC")
    fun getBookmarksForDocument(path: String): LiveData<List<Bookmark>>

    @Query("SELECT * FROM bookmarks WHERE documentPath = :path ORDER BY page ASC")
    suspend fun getBookmarksForDocumentSync(path: String): List<Bookmark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: Bookmark): Long

    @Delete
    suspend fun delete(bookmark: Bookmark)

    @Query("DELETE FROM bookmarks WHERE documentPath = :path")
    suspend fun deleteAllForDocument(path: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
