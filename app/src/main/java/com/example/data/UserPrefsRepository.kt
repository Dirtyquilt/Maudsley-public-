package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.maudsleyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maudsley_user_prefs"
)

data class UserPrefsState(
    val bookmarkedTopicIds: Set<String> = emptySet(),
    val bookmarkedConditionIds: Set<String> = emptySet(),
    val bookmarkedMedicationIds: Set<String> = emptySet(),
    val recentTopicIds: List<String> = emptyList(),
    val recentConditionIds: List<String> = emptyList(),
    val recentMedicationIds: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val fontScale: Float = 1.0f,
    val linkedPdfName: String = "",
    val linkedPdfPageCount: Int = 0,
    val linkedPdfSizeBytes: Long = 0L,
)

class UserPrefsRepository(private val context: Context) {

    private object Keys {
        val BOOKMARKED_TOPICS = stringSetPreferencesKey("bookmarked_topics")
        val BOOKMARKED_CONDITIONS = stringSetPreferencesKey("bookmarked_conditions")
        val BOOKMARKED_MEDICATIONS = stringSetPreferencesKey("bookmarked_medications")
        val RECENT_TOPICS = stringPreferencesKey("recent_topics_ordered")
        val RECENT_CONDITIONS = stringPreferencesKey("recent_conditions_ordered")
        val RECENT_MEDICATIONS = stringPreferencesKey("recent_medications_ordered")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_ordered")
        val THEME_PREF = stringPreferencesKey("theme_preference")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val LINKED_PDF_NAME = stringPreferencesKey("linked_pdf_name")
        val LINKED_PDF_PAGES = intPreferencesKey("linked_pdf_pages")
        val LINKED_PDF_SIZE = longPreferencesKey("linked_pdf_size")
    }

    private val sep = "|||"

    val prefsFlow: Flow<UserPrefsState> = context.maudsleyDataStore.data.map { p ->
        val themeStr = p[Keys.THEME_PREF] ?: ThemePreference.SYSTEM.name
        val theme = runCatching { ThemePreference.valueOf(themeStr) }.getOrDefault(ThemePreference.SYSTEM)
        UserPrefsState(
            bookmarkedTopicIds = p[Keys.BOOKMARKED_TOPICS] ?: emptySet(),
            bookmarkedConditionIds = p[Keys.BOOKMARKED_CONDITIONS] ?: emptySet(),
            bookmarkedMedicationIds = p[Keys.BOOKMARKED_MEDICATIONS] ?: emptySet(),
            recentTopicIds = decodeList(p[Keys.RECENT_TOPICS]),
            recentConditionIds = decodeList(p[Keys.RECENT_CONDITIONS]),
            recentMedicationIds = decodeList(p[Keys.RECENT_MEDICATIONS]),
            searchHistory = decodeList(p[Keys.SEARCH_HISTORY]),
            themePreference = theme,
            fontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            linkedPdfName = p[Keys.LINKED_PDF_NAME] ?: "",
            linkedPdfPageCount = p[Keys.LINKED_PDF_PAGES] ?: 0,
            linkedPdfSizeBytes = p[Keys.LINKED_PDF_SIZE] ?: 0L,
        )
    }

    private fun decodeList(raw: String?): List<String> =
        if (raw.isNullOrBlank()) emptyList() else raw.split(sep).filter { it.isNotBlank() }

    private fun encodeList(items: List<String>): String = items.joinToString(sep)

    suspend fun toggleTopicBookmark(id: String) {
        context.maudsleyDataStore.edit { p ->
            val current = p[Keys.BOOKMARKED_TOPICS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            p[Keys.BOOKMARKED_TOPICS] = current
        }
    }

    suspend fun toggleConditionBookmark(id: String) {
        context.maudsleyDataStore.edit { p ->
            val current = p[Keys.BOOKMARKED_CONDITIONS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            p[Keys.BOOKMARKED_CONDITIONS] = current
        }
    }

    suspend fun toggleMedicationBookmark(id: String) {
        context.maudsleyDataStore.edit { p ->
            val current = p[Keys.BOOKMARKED_MEDICATIONS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            p[Keys.BOOKMARKED_MEDICATIONS] = current
        }
    }

    suspend fun recordRecentTopic(id: String) {
        context.maudsleyDataStore.edit { p ->
            val updated = (listOf(id) + decodeList(p[Keys.RECENT_TOPICS]).filterNot { it == id }).take(15)
            p[Keys.RECENT_TOPICS] = encodeList(updated)
        }
    }

    suspend fun recordRecentCondition(id: String) {
        context.maudsleyDataStore.edit { p ->
            val updated = (listOf(id) + decodeList(p[Keys.RECENT_CONDITIONS]).filterNot { it == id }).take(15)
            p[Keys.RECENT_CONDITIONS] = encodeList(updated)
        }
    }

    suspend fun recordRecentMedication(id: String) {
        context.maudsleyDataStore.edit { p ->
            val updated = (listOf(id) + decodeList(p[Keys.RECENT_MEDICATIONS]).filterNot { it == id }).take(15)
            p[Keys.RECENT_MEDICATIONS] = encodeList(updated)
        }
    }

    suspend fun addSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.maudsleyDataStore.edit { p ->
            val updated = (listOf(clean) + decodeList(p[Keys.SEARCH_HISTORY]).filterNot {
                it.equals(clean, ignoreCase = true)
            }).take(15)
            p[Keys.SEARCH_HISTORY] = encodeList(updated)
        }
    }

    suspend fun clearSearchHistory() {
        context.maudsleyDataStore.edit { p -> p[Keys.SEARCH_HISTORY] = "" }
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.maudsleyDataStore.edit { p -> p[Keys.THEME_PREF] = pref.name }
    }

    suspend fun setFontScale(scale: Float) {
        context.maudsleyDataStore.edit { p -> p[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun saveLinkedPdfInfo(info: LinkedPdfInfo) {
        context.maudsleyDataStore.edit { p ->
            p[Keys.LINKED_PDF_NAME] = info.displayName
            p[Keys.LINKED_PDF_PAGES] = info.pageCount
            p[Keys.LINKED_PDF_SIZE] = info.fileSizeBytes
        }
    }

    suspend fun clearLinkedPdfInfo() {
        context.maudsleyDataStore.edit { p ->
            p[Keys.LINKED_PDF_NAME] = ""
            p[Keys.LINKED_PDF_PAGES] = 0
            p[Keys.LINKED_PDF_SIZE] = 0L
        }
    }
}
