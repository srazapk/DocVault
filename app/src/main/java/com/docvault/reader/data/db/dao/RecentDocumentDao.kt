package com.docvault.reader.data.db.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.docvault.reader.data.db.entity.RecentDocument

@Dao
interface RecentDocumentDao {

    @Query("SELECT * FROM recent_documents ORDER BY lastOpened DESC LIMIT 50")
    fun getAllRecent(): LiveData<List<RecentDocument>>

    @Query("SELECT * FROM recent_documents ORDER BY lastOpened DESC LIMIT 50")
    suspend fun getAllRecentSync(): List<RecentDocument>

    @Query("SELECT * FROM recent_documents WHERE isFavorite = 1 ORDER BY lastOpened DESC")
    fun getFavorites(): LiveData<List<RecentDocument>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: RecentDocument)

    @Update
    suspend fun update(doc: RecentDocument)

    @Query("SELECT * FROM recent_documents WHERE path = :path LIMIT 1")
    suspend fun getByPath(path: String): RecentDocument?

    @Query("DELETE FROM recent_documents WHERE path = :path")
    suspend fun deleteByPath(path: String)

    @Query("DELETE FROM recent_documents")
    suspend fun clearAll()

    @Query("UPDATE recent_documents SET lastPage = :page WHERE path = :path")
    suspend fun updateLastPage(path: String, page: Int)

    @Query("UPDATE recent_documents SET isFavorite = :fav WHERE path = :path")
    suspend fun setFavorite(path: String, fav: Boolean)
}
