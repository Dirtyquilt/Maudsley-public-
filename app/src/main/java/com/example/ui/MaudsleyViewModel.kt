package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConditionEntry
import com.example.data.MaudsleyDatabase
import com.example.data.MaudsleyRepository
import com.example.data.MedicationEntry
import com.example.data.SearchResultItem
import com.example.data.UserPrefsRepository
import com.example.data.UserPrefsState
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DatabaseState {
    data object Loading : DatabaseState
    data class Ready(val database: MaudsleyDatabase) : DatabaseState
    data class Error(val message: String) : DatabaseState
}

data class MaudsleyUiState(
    val dbState: DatabaseState = DatabaseState.Loading,
    val prefs: UserPrefsState = UserPrefsState(),
    val searchQuery: String = "",
    val searchResults: List<SearchResultItem> = emptyList(),
    val searchSuggestions: List<String> = emptyList(),
    val selectedConditionCategory: String? = null,
    val selectedDrugClassFilter: String = "All",
)

class MaudsleyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MaudsleyRepository(application.applicationContext)
    private val prefsRepo = UserPrefsRepository(application.applicationContext)

    private val dbStateFlow = MutableStateFlow<DatabaseState>(DatabaseState.Loading)
    private val searchQueryFlow = MutableStateFlow("")
    private val searchResultsFlow = MutableStateFlow<List<SearchResultItem>>(emptyList())
    private val suggestionsFlow = MutableStateFlow<List<String>>(emptyList())
    private val selectedCategoryFlow = MutableStateFlow<String?>(null)
    private val selectedDrugClassFlow = MutableStateFlow("All")

    val uiState: StateFlow<MaudsleyUiState> = combine(
        dbStateFlow,
        prefsRepo.prefsFlow,
        searchQueryFlow,
        searchResultsFlow,
        suggestionsFlow,
    ) { dbState, prefs, query, results, suggestions ->
        MaudsleyUiState(
            dbState = dbState,
            prefs = prefs,
            searchQuery = query,
            searchResults = results,
            searchSuggestions = suggestions,
            selectedConditionCategory = selectedCategoryFlow.value,
            selectedDrugClassFilter = selectedDrugClassFlow.value,
        )
    }.combine(selectedCategoryFlow) { state, cat ->
        state.copy(selectedConditionCategory = cat)
    }.combine(selectedDrugClassFlow) { state, drugFilter ->
        state.copy(selectedDrugClassFilter = drugFilter)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaudsleyUiState(),
    )

    init {
        loadDatabase()
    }

    fun loadDatabase() {
        viewModelScope.launch {
            dbStateFlow.value = DatabaseState.Loading
            runCatching { repository.getDatabase() }
                .onSuccess { db ->
                    dbStateFlow.value = DatabaseState.Ready(db)
                    if (searchQueryFlow.value.isNotBlank()) {
                        runSearch(db, searchQueryFlow.value)
                    }
                }
                .onFailure { err ->
                    dbStateFlow.value = DatabaseState.Error(err.message ?: "Unable to load Maudsley database")
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
        val ready = dbStateFlow.value as? DatabaseState.Ready ?: return
        runSearch(ready.database, query)
    }

    fun submitSearch(query: String) {
        onSearchQueryChange(query)
        viewModelScope.launch { prefsRepo.addSearchHistory(query) }
    }

    private fun runSearch(db: MaudsleyDatabase, query: String) {
        viewModelScope.launch {
            val (results, suggestions) = withContext(Dispatchers.Default) {
                Pair(
                    repository.search(db, query),
                    repository.getSuggestions(db, query),
                )
            }
            searchResultsFlow.value = results
            suggestionsFlow.value = suggestions
        }
    }

    fun selectConditionCategory(category: String?) {
        selectedCategoryFlow.value = category
    }

    fun selectDrugClassFilter(filter: String) {
        selectedDrugClassFlow.value = filter
    }

    fun toggleConditionBookmark(id: String) {
        viewModelScope.launch { prefsRepo.toggleConditionBookmark(id) }
    }

    fun toggleMedicationBookmark(id: String) {
        viewModelScope.launch { prefsRepo.toggleMedicationBookmark(id) }
    }

    fun recordConditionViewed(id: String) {
        viewModelScope.launch { prefsRepo.recordRecentCondition(id) }
    }

    fun recordMedicationViewed(id: String) {
        viewModelScope.launch { prefsRepo.recordRecentMedication(id) }
    }

    fun removeSearchHistory(query: String) {
        viewModelScope.launch { prefsRepo.removeSearchHistoryItem(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { prefsRepo.clearSearchHistory() }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { prefsRepo.setThemePreference(pref) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setFontScale(scale) }
    }

    fun getConditionById(id: String): ConditionEntry? {
        val db = (dbStateFlow.value as? DatabaseState.Ready)?.database ?: return null
        return db.conditions.firstOrNull { it.id == id }
    }

    fun getMedicationById(id: String): MedicationEntry? {
        val db = (dbStateFlow.value as? DatabaseState.Ready)?.database ?: return null
        return db.medications.firstOrNull { it.id == id }
    }

    fun buildDatabaseBackupSummary(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val db = (dbStateFlow.value as? DatabaseState.Ready)?.database ?: return@launch
            val audit = db.auditReport
            val summary = buildString {
                appendLine("MAUDSLEY PRESCRIBING GUIDELINES (15th EDITION) — DATABASE EXPORT SUMMARY")
                appendLine("Edition: ${audit.edition}")
                appendLine("Coverage: ${audit.chaptersProcessed}/${audit.totalChapters} Chapters (Book pp. ${audit.clinicalBookPages})")
                appendLine("Indexed: ${audit.conditionsIndexed} Conditions/Protocols | ${audit.medicationsIndexed} Medications | ${audit.tablesExtracted} Tables | ${audit.abbreviationsIndexed} Abbreviations")
                appendLine("Protocols: ${audit.protocolSectionsExtracted} | Monitoring Sections: ${audit.monitoringProtocolsExtracted} | Verified Source Excerpts: ${audit.verifiedSourceReferences}")
                appendLine("Flagged Figures/Matrices for PDF Verification: ${audit.unresolvedOrFlaggedItems}")
                appendLine()
                appendLine("CHAPTER COVERAGE:")
                db.chapters.forEach { ch ->
                    appendLine("  Ch ${ch.chapterNumber}: ${ch.title} (pp. ${ch.bookPageStart}-${ch.bookPageEnd}) — ${ch.topicsExtracted}/${ch.topicsIdentified} topics [${ch.status}]")
                }
            }
            onReady(summary)
        }
    }

    fun exportFullJsonToCacheFile(onShareIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val raw = repository.readRawAssetJson()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "Maudsley_15e_Prescribing_Database.json")
                // Android Intent binder limit is ~1MB, so share compact clinical backup manifest + JSON metadata cleanly
                val previewPayload = if (raw.length < 250_000) raw else raw.take(200_000) + "\n/* Truncated for share sheet; full 3.85 MB database bundled in assets/maudsley_db.json */"
                putExtra(Intent.EXTRA_TEXT, previewPayload)
            }
            onShareIntentReady(intent)
        }
    }
}
