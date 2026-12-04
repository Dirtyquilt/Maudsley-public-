package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    val bookmarkedConditionIds: Set<String> = emptySet(),
    val bookmarkedMedicationIds: Set<String> = emptySet(),
    val recentConditionIds: List<String> = emptyList(),
    val recentMedicationIds: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val fontScale: Float = 1.0f,
)

class UserPrefsRepository(private val context: Context) {

    private object Keys {
        val BOOKMARKED_CONDITIONS = stringSetPreferencesKey("bookmarked_conditions")
        val BOOKMARKED_MEDICATIONS = stringSetPreferencesKey("bookmarked_medications")
        val RECENT_CONDITIONS = stringPreferencesKey("recent_conditions_ordered")
        val RECENT_MEDICATIONS = stringPreferencesKey("recent_medications_ordered")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_ordered")
        val THEME_PREF = stringPreferencesKey("theme_preference")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    private val sep = "|||"

    val prefsFlow: Flow<UserPrefsState> = context.maudsleyDataStore.data.map { p ->
        val themeStr = p[Keys.THEME_PREF] ?: ThemePreference.SYSTEM.name
        val theme = runCatching { ThemePreference.valueOf(themeStr) }.getOrDefault(ThemePreference.SYSTEM)
        UserPrefsState(
            bookmarkedConditionIds = p[Keys.BOOKMARKED_CONDITIONS] ?: emptySet(),
            bookmarkedMedicationIds = p[Keys.BOOKMARKED_MEDICATIONS] ?: emptySet(),
            recentConditionIds = decodeList(p[Keys.RECENT_CONDITIONS]),
            recentMedicationIds = decodeList(p[Keys.RECENT_MEDICATIONS]),
            searchHistory = decodeList(p[Keys.SEARCH_HISTORY]),
            themePreference = theme,
            fontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
        )
    }

    private fun decodeList(raw: String?): List<String> =
        if (raw.isNullOrBlank()) emptyList() else raw.split(sep).filter { it.isNotBlank() }

    private fun encodeList(items: List<String>): String = items.joinToString(sep)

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

    suspend fun removeSearchHistoryItem(query: String) {
        context.maudsleyDataStore.edit { p ->
            val updated = decodeList(p[Keys.SEARCH_HISTORY]).filterNot { it == query }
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
}
