package com.docvault.reader.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "docvault_prefs")

class PreferencesManager(private val context: Context) {

    companion object {
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_PDF_SCROLL_HORIZONTAL = booleanPreferencesKey("pdf_scroll_horizontal")
        val KEY_PDF_SNAP_PAGE = booleanPreferencesKey("pdf_snap_page")
        val KEY_PDF_NIGHT_MODE = booleanPreferencesKey("pdf_night_mode")
        val KEY_PDF_DOUBLE_PAGE = booleanPreferencesKey("pdf_double_page")
        val KEY_TEXT_FONT_SIZE = intPreferencesKey("text_font_size")
        val KEY_SORT_BY = stringPreferencesKey("sort_by")
        val KEY_VIEW_MODE = stringPreferencesKey("view_mode")
        val KEY_SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        const val SORT_NAME = "name"
        const val SORT_DATE = "date"
        const val SORT_SIZE = "size"
        const val SORT_TYPE = "type"

        const val VIEW_LIST = "list"
        const val VIEW_GRID = "grid"
    }

    val theme: Flow<String> = context.dataStore.data.map { it[KEY_THEME] ?: THEME_SYSTEM }
    val pdfScrollHorizontal: Flow<Boolean> = context.dataStore.data.map { it[KEY_PDF_SCROLL_HORIZONTAL] ?: false }
    val pdfSnapPage: Flow<Boolean> = context.dataStore.data.map { it[KEY_PDF_SNAP_PAGE] ?: false }
    val pdfNightMode: Flow<Boolean> = context.dataStore.data.map { it[KEY_PDF_NIGHT_MODE] ?: false }
    val pdfDoublePage: Flow<Boolean> = context.dataStore.data.map { it[KEY_PDF_DOUBLE_PAGE] ?: false }
    val textFontSize: Flow<Int> = context.dataStore.data.map { it[KEY_TEXT_FONT_SIZE] ?: 16 }
    val sortBy: Flow<String> = context.dataStore.data.map { it[KEY_SORT_BY] ?: SORT_DATE }
    val viewMode: Flow<String> = context.dataStore.data.map { it[KEY_VIEW_MODE] ?: VIEW_LIST }
    val keepScreenOn: Flow<Boolean> = context.dataStore.data.map { it[KEY_KEEP_SCREEN_ON] ?: true }

    suspend fun setTheme(theme: String) = context.dataStore.edit { it[KEY_THEME] = theme }
    suspend fun setPdfScrollHorizontal(value: Boolean) = context.dataStore.edit { it[KEY_PDF_SCROLL_HORIZONTAL] = value }
    suspend fun setPdfSnapPage(value: Boolean) = context.dataStore.edit { it[KEY_PDF_SNAP_PAGE] = value }
    suspend fun setPdfNightMode(value: Boolean) = context.dataStore.edit { it[KEY_PDF_NIGHT_MODE] = value }
    suspend fun setPdfDoublePage(value: Boolean) = context.dataStore.edit { it[KEY_PDF_DOUBLE_PAGE] = value }
    suspend fun setTextFontSize(size: Int) = context.dataStore.edit { it[KEY_TEXT_FONT_SIZE] = size }
    suspend fun setSortBy(sort: String) = context.dataStore.edit { it[KEY_SORT_BY] = sort }
    suspend fun setViewMode(mode: String) = context.dataStore.edit { it[KEY_VIEW_MODE] = mode }
    suspend fun setKeepScreenOn(value: Boolean) = context.dataStore.edit { it[KEY_KEEP_SCREEN_ON] = value }
}
