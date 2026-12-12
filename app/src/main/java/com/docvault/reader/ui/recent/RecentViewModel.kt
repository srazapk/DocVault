package com.docvault.reader.ui.recent

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.docvault.reader.data.db.entity.RecentDocument
import com.docvault.reader.data.repository.DocumentRepository
import kotlinx.coroutines.launch

class RecentViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = DocumentRepository(app)

    val recentDocuments: LiveData<List<RecentDocument>> = repository.allRecent
    val favoriteDocuments: LiveData<List<RecentDocument>> = repository.favorites

    private val _showFavoritesOnly = MutableLiveData(false)
    val showFavoritesOnly: LiveData<Boolean> = _showFavoritesOnly

    fun toggleFavorite(doc: RecentDocument) = viewModelScope.launch {
        repository.toggleFavorite(doc.path, !doc.isFavorite)
    }

    fun removeFromRecent(doc: RecentDocument) = viewModelScope.launch {
        repository.removeFromRecent(doc.path)
    }

    fun clearAllRecent() = viewModelScope.launch {
        repository.clearAllRecent()
    }

    fun toggleFavoritesFilter() {
        _showFavoritesOnly.value = !(_showFavoritesOnly.value ?: false)
    }
}
