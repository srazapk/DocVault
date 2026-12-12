package com.docvault.reader.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.docvault.reader.data.repository.DocumentRepository
import com.docvault.reader.utils.FileUtils
import com.docvault.reader.utils.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = DocumentRepository(app)
    private val prefsManager = PreferencesManager(app)

    private val _documents = MutableLiveData<List<FileUtils.DocumentFile>>(emptyList())
    val documents: LiveData<List<FileUtils.DocumentFile>> = _documents

    private val _filteredDocuments = MutableLiveData<List<FileUtils.DocumentFile>>(emptyList())
    val filteredDocuments: LiveData<List<FileUtils.DocumentFile>> = _filteredDocuments

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _currentFilter = MutableLiveData("all")
    val currentFilter: LiveData<String> = _currentFilter

    private var currentQuery = ""

    fun loadDocuments() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.postValue(true)
            val docs = FileUtils.scanDeviceDocuments(getApplication())
            val sorted = sortDocuments(docs, prefsManager.sortBy.first())
            _documents.postValue(sorted)
            applyFilter(sorted, _currentFilter.value ?: "all", currentQuery)
            _isLoading.postValue(false)
        }
    }

    fun setFilter(filter: String) {
        _currentFilter.value = filter
        applyFilter(_documents.value ?: emptyList(), filter, currentQuery)
    }

    fun search(query: String) {
        currentQuery = query
        applyFilter(_documents.value ?: emptyList(), _currentFilter.value ?: "all", query)
    }

    private fun applyFilter(docs: List<FileUtils.DocumentFile>, filter: String, query: String) {
        var result = when (filter) {
            "pdf" -> docs.filter { FileUtils.isPdf(it.mimeType) }
            "word" -> docs.filter { FileUtils.isWord(it.mimeType) }
            "excel" -> docs.filter { FileUtils.isExcel(it.mimeType) }
            "ppt" -> docs.filter { FileUtils.isPpt(it.mimeType) }
            "image" -> docs.filter { FileUtils.isImage(it.mimeType) }
            "text" -> docs.filter { FileUtils.isText(it.mimeType) }
            else -> docs
        }
        if (query.isNotBlank()) {
            result = result.filter { it.name.contains(query, ignoreCase = true) }
        }
        _filteredDocuments.postValue(result)
    }

    fun setSortBy(sort: String) {
        viewModelScope.launch {
            prefsManager.setSortBy(sort)
            val sorted = sortDocuments(_documents.value ?: emptyList(), sort)
            _documents.value = sorted
            applyFilter(sorted, _currentFilter.value ?: "all", currentQuery)
        }
    }

    private fun sortDocuments(docs: List<FileUtils.DocumentFile>, sort: String): List<FileUtils.DocumentFile> {
        return when (sort) {
            PreferencesManager.SORT_NAME -> docs.sortedBy { it.name.lowercase() }
            PreferencesManager.SORT_SIZE -> docs.sortedByDescending { it.size }
            PreferencesManager.SORT_TYPE -> docs.sortedBy { it.mimeType }
            else -> docs.sortedByDescending { it.lastModified }
        }
    }
}
