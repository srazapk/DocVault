package com.docvault.reader.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import com.docvault.reader.data.db.AppDatabase
import com.docvault.reader.data.db.entity.Bookmark
import com.docvault.reader.data.db.entity.RecentDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DocumentRepository(context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val recentDao = db.recentDocumentDao()
    private val bookmarkDao = db.bookmarkDao()

    // Recent Documents
    val allRecent: LiveData<List<RecentDocument>> = recentDao.getAllRecent()
    val favorites: LiveData<List<RecentDocument>> = recentDao.getFavorites()

    suspend fun addToRecent(doc: RecentDocument) = withContext(Dispatchers.IO) {
        recentDao.insert(doc)
    }

    suspend fun updateLastPage(path: String, page: Int) = withContext(Dispatchers.IO) {
        recentDao.updateLastPage(path, page)
    }

    suspend fun toggleFavorite(path: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        recentDao.setFavorite(path, isFavorite)
    }

    suspend fun getRecentByPath(path: String): RecentDocument? = withContext(Dispatchers.IO) {
        recentDao.getByPath(path)
    }

    suspend fun removeFromRecent(path: String) = withContext(Dispatchers.IO) {
        recentDao.deleteByPath(path)
    }

    suspend fun clearAllRecent() = withContext(Dispatchers.IO) {
        recentDao.clearAll()
    }

    // Bookmarks
    val allBookmarks: LiveData<List<Bookmark>> = bookmarkDao.getAllBookmarks()

    fun getBookmarksForDocument(path: String): LiveData<List<Bookmark>> =
        bookmarkDao.getBookmarksForDocument(path)

    suspend fun addBookmark(bookmark: Bookmark): Long = withContext(Dispatchers.IO) {
        bookmarkDao.insert(bookmark)
    }

    suspend fun deleteBookmark(bookmark: Bookmark) = withContext(Dispatchers.IO) {
        bookmarkDao.delete(bookmark)
    }

    suspend fun deleteBookmarkById(id: Long) = withContext(Dispatchers.IO) {
        bookmarkDao.deleteById(id)
    }

    suspend fun getBookmarksForDocumentSync(path: String): List<Bookmark> =
        withContext(Dispatchers.IO) {
            bookmarkDao.getBookmarksForDocumentSync(path)
        }
}
