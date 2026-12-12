package com.docvault.reader.ui.bookmarks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.docvault.reader.data.db.entity.Bookmark
import com.docvault.reader.data.repository.DocumentRepository
import kotlinx.coroutines.launch

class BookmarksViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = DocumentRepository(app)
    val allBookmarks = repository.allBookmarks

    fun deleteBookmark(bookmark: Bookmark) = viewModelScope.launch {
        repository.deleteBookmark(bookmark)
    }
}
