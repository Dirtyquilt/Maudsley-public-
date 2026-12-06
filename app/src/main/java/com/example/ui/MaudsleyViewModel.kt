package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssembledDrugProfile
import com.example.data.ConditionIndexItem
import com.example.data.DrugAssemblyEngine
import com.example.data.DrugRecord
import com.example.data.LinkedPdfInfo
import com.example.data.LinkedPdfManager
import com.example.data.MaudsleyDataBundle
import com.example.data.MaudsleyRepository
import com.example.data.TopicRecord
import com.example.data.UserPrefsRepository
import com.example.data.UserPrefsState
import com.example.data.formatTopicTypeLabel
import com.example.data.normalizeKey
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface DataLoadState {
    data object Loading : DataLoadState
    data class Ready(val bundle: MaudsleyDataBundle) : DataLoadState
    data class Error(val message: String) : DataLoadState
}

enum class SearchHitKind { TOPIC, CONDITION, DRUG }

data class SearchHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val kind: SearchHitKind,
    val score: Int,
    val isExample: Boolean = false,
)

data class PdfViewerState(
    val isLoading: Boolean = false,
    val currentPage: Int = 1,
    val totalPages: Int = 0,
    val bitmap: Bitmap? = null,
    val error: String? = null,
)

data class MaudsleyUiState(
    val loadState: DataLoadState = DataLoadState.Loading,
    val prefs: UserPrefsState = UserPrefsState(),
    val linkedPdfInfo: LinkedPdfInfo = LinkedPdfInfo(),
    val pdfLinkingInProgress: Boolean = false,
    val pdfStatusMessage: String? = null,
    val searchQuery: String = "",
    val searchResults: List<SearchHit> = emptyList(),
    val searchSuggestions: List<String> = emptyList(),
    val selectedConditionChapter: Int? = null,
    val selectedDrugClassFilter: String = "All",
    val pdfViewerState: PdfViewerState = PdfViewerState(),
)

class MaudsleyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MaudsleyRepository(application.applicationContext)
    private val prefsRepo = UserPrefsRepository(application.applicationContext)
    private val pdfManager = LinkedPdfManager(application.applicationContext)

    private val _uiState = MutableStateFlow(MaudsleyUiState())
    val uiState: StateFlow<MaudsleyUiState> = _uiState.asStateFlow()

    init {
        loadData()
        observePrefs()
    }

    private fun observePrefs() {
        viewModelScope.launch {
            prefsRepo.prefsFlow.collect { prefs ->
                val hasFile = pdfManager.hasLocalPdfFile()
                val pdfInfo = if (hasFile && prefs.linkedPdfPageCount > 0) {
                    LinkedPdfInfo(
                        isLinked = true,
                        displayName = prefs.linkedPdfName.ifBlank { "Linked Maudsley PDF" },
                        pageCount = prefs.linkedPdfPageCount,
                        fileSizeBytes = prefs.linkedPdfSizeBytes,
                    )
                } else if (hasFile) {
                    val count = pdfManager.readCurrentPageCount()
                    LinkedPdfInfo(
                        isLinked = count > 0,
                        displayName = prefs.linkedPdfName.ifBlank { "Linked Maudsley PDF" },
                        pageCount = count,
                        fileSizeBytes = prefs.linkedPdfSizeBytes,
                    )
                } else {
                    LinkedPdfInfo(isLinked = false)
                }

                _uiState.update { it.copy(prefs = prefs, linkedPdfInfo = pdfInfo) }
            }
        }
    }

    fun loadData() {
        _uiState.update { it.copy(loadState = DataLoadState.Loading) }
        viewModelScope.launch {
            runCatching { repository.loadDataBundle() }
                .onSuccess { bundle ->
                    _uiState.update { state ->
                        val hits = computeSearch(bundle, state.searchQuery)
                        val suggestions = computeSuggestions(bundle, state.searchQuery)
                        state.copy(
                            loadState = DataLoadState.Ready(bundle),
                            searchResults = hits,
                            searchSuggestions = suggestions,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(loadState = DataLoadState.Error(err.message ?: "Failed to load /data files"))
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        val bundle = (_uiState.value.loadState as? DataLoadState.Ready)?.bundle
        val hits = if (bundle != null) computeSearch(bundle, query) else emptyList()
        val suggestions = if (bundle != null) computeSuggestions(bundle, query) else emptyList()
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchResults = hits,
                searchSuggestions = suggestions,
            )
        }
    }

    fun submitSearch(query: String) {
        onSearchQueryChange(query)
        viewModelScope.launch { prefsRepo.addSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { prefsRepo.clearSearchHistory() }
    }

    fun selectConditionChapter(chapter: Int?) {
        _uiState.update { it.copy(selectedConditionChapter = chapter) }
    }

    fun selectDrugClassFilter(filter: String) {
        _uiState.update { it.copy(selectedDrugClassFilter = filter) }
    }

    fun toggleTopicBookmark(id: String) {
        viewModelScope.launch { prefsRepo.toggleTopicBookmark(id) }
    }

    fun toggleConditionBookmark(id: String) {
        viewModelScope.launch { prefsRepo.toggleConditionBookmark(id) }
    }

    fun toggleMedicationBookmark(id: String) {
        viewModelScope.launch { prefsRepo.toggleMedicationBookmark(id) }
    }

    fun recordTopicViewed(id: String) {
        viewModelScope.launch { prefsRepo.recordRecentTopic(id) }
    }

    fun recordConditionViewed(id: String) {
        viewModelScope.launch { prefsRepo.recordRecentCondition(id) }
    }

    fun recordMedicationViewed(id: String) {
        viewModelScope.launch { prefsRepo.recordRecentMedication(id) }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { prefsRepo.setThemePreference(pref) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setFontScale(scale) }
    }

    fun linkPdf(uri: Uri) {
        _uiState.update { it.copy(pdfLinkingInProgress = true, pdfStatusMessage = null) }
        viewModelScope.launch {
            pdfManager.linkPdfFromUri(uri)
                .onSuccess { info ->
                    prefsRepo.saveLinkedPdfInfo(info)
                    _uiState.update {
                        it.copy(
                            linkedPdfInfo = info,
                            pdfLinkingInProgress = false,
                            pdfStatusMessage = "Linked '${info.displayName}' (${info.pageCount} pages) locally on this device.",
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            pdfLinkingInProgress = false,
                            pdfStatusMessage = "Could not link PDF: ${err.message ?: "Unknown error"}",
                        )
                    }
                }
        }
    }

    fun unlinkPdf() {
        viewModelScope.launch {
            pdfManager.unlinkPdf()
            prefsRepo.clearLinkedPdfInfo()
            _uiState.update {
                it.copy(
                    linkedPdfInfo = LinkedPdfInfo(isLinked = false),
                    pdfViewerState = PdfViewerState(),
                    pdfStatusMessage = "PDF unlinked and removed from device app storage.",
                )
            }
        }
    }

    fun clearPdfStatusMessage() {
        _uiState.update { it.copy(pdfStatusMessage = null) }
    }

    fun loadPdfPage(oneBasedPage: Int) {
        val total = _uiState.value.linkedPdfInfo.pageCount
        if (!_uiState.value.linkedPdfInfo.isLinked || total <= 0) {
            _uiState.update {
                it.copy(
                    pdfViewerState = PdfViewerState(
                        isLoading = false,
                        currentPage = oneBasedPage.coerceAtLeast(1),
                        totalPages = 0,
                        error = "No PDF is linked yet. Link your Maudsley PDF in More > Link my Maudsley PDF.",
                    )
                )
            }
            return
        }

        val clamped = oneBasedPage.coerceIn(1, total)
        _uiState.update {
            it.copy(
                pdfViewerState = it.pdfViewerState.copy(
                    isLoading = true,
                    currentPage = clamped,
                    totalPages = total,
                    error = null,
                )
            )
        }
        viewModelScope.launch {
            pdfManager.renderPageBitmap(clamped)
                .onSuccess { bmp ->
                    _uiState.update {
                        it.copy(
                            pdfViewerState = PdfViewerState(
                                isLoading = false,
                                currentPage = clamped,
                                totalPages = total,
                                bitmap = bmp,
                                error = null,
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            pdfViewerState = it.pdfViewerState.copy(
                                isLoading = false,
                                error = err.message ?: "Failed to render PDF page $clamped",
                            )
                        )
                    }
                }
        }
    }

    suspend fun exportBackupFile(): File = repository.exportDataBackupJson()

    suspend fun exportBackupJsonText(): String = repository.exportDataBackupJsonString()

    fun getTopicById(id: String): TopicRecord? =
        (_uiState.value.loadState as? DataLoadState.Ready)?.bundle?.topicsById?.get(id)

    fun getConditionById(id: String): ConditionIndexItem? =
        (_uiState.value.loadState as? DataLoadState.Ready)?.bundle?.conditionsById?.get(id)

    fun getDrugById(id: String): DrugRecord? =
        (_uiState.value.loadState as? DataLoadState.Ready)?.bundle?.drugsById?.get(id)

    fun assembleDrugProfile(drugId: String): AssembledDrugProfile? {
        val bundle = (_uiState.value.loadState as? DataLoadState.Ready)?.bundle ?: return null
        val drug = bundle.drugsById[drugId] ?: return null
        return DrugAssemblyEngine.assemble(drug, bundle)
    }

    private fun computeSearch(bundle: MaudsleyDataBundle, rawQuery: String): List<SearchHit> {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }

        val hits = mutableListOf<SearchHit>()

        // 1. Drugs
        val matchedDrugIds = mutableSetOf<String>()
        bundle.drugs.forEach { drug ->
            var score = 0
            val nameL = drug.genericName.lowercase()
            val classL = drug.drugClass.lowercase()
            val brandsL = drug.brands.map { it.lowercase() }
            val synL = drug.synonyms.map { it.lowercase() }

            if (nameL == q) score += 140
            else if (nameL.startsWith(q)) score += 110
            else if (nameL.contains(q)) score += 85

            if (brandsL.any { it == q } || synL.any { it == q }) score += 120
            else if (brandsL.any { it.contains(q) } || synL.any { it.contains(q) }) score += 80

            if (classL.contains(q)) score += 45

            if (score == 0 && tokens.size > 1) {
                val combined = "$nameL $classL ${brandsL.joinToString(" ")} ${synL.joinToString(" ")}"
                if (tokens.all { combined.contains(it) }) score += 55
            }

            if (score > 0) {
                matchedDrugIds.add(normalizeKey(drug.id))
                matchedDrugIds.add(normalizeKey(drug.genericName))
                val topicCount = bundle.topicsForDrug(drug).size
                hits.add(
                    SearchHit(
                        id = drug.id,
                        title = drug.genericName,
                        subtitle = buildString {
                            append(drug.drugClass.ifBlank { "Medication" })
                            if (drug.brands.isNotEmpty()) append(" • ${drug.brands.joinToString(", ")}")
                            append(" • $topicCount topic${if (topicCount == 1) "" else "s"}")
                        },
                        badge = "DRUG",
                        kind = SearchHitKind.DRUG,
                        score = score,
                        isExample = drug.isExample,
                    )
                )
            }
        }

        // 2. Conditions
        bundle.conditions.forEach { cond ->
            var score = 0
            val nameL = cond.name.lowercase()
            val synL = cond.synonyms.map { it.lowercase() }
            val catL = cond.category.lowercase()

            if (nameL == q) score += 135
            else if (nameL.startsWith(q)) score += 105
            else if (nameL.contains(q)) score += 80

            if (synL.any { it == q }) score += 115
            else if (synL.any { it.contains(q) }) score += 75

            if (catL.contains(q)) score += 35

            if (score == 0 && tokens.size > 1) {
                val combined = "$nameL $catL ${synL.joinToString(" ")}"
                if (tokens.all { combined.contains(it) }) score += 50
            }

            if (score > 0) {
                val topicCount = bundle.topicsForCondition(cond).size
                hits.add(
                    SearchHit(
                        id = cond.id,
                        title = cond.name,
                        subtitle = "Ch ${cond.chapter} • $topicCount topic${if (topicCount == 1) "" else "s"} extracted",
                        badge = "CONDITION",
                        kind = SearchHitKind.CONDITION,
                        score = score,
                        isExample = cond.isExample,
                    )
                )
            }
        }

        // 3. Topics (also automatically returns every topic linked to any matched drug!)
        bundle.topics.forEach { topic ->
            var score = 0
            val titleL = topic.title.lowercase()
            val synL = topic.synonyms.map { it.lowercase() }
            val drugTagsL = topic.drugTags.map { it.lowercase() }
            val condTagsL = topic.conditionTags.map { it.lowercase() }

            if (titleL == q) score += 130
            else if (titleL.startsWith(q)) score += 100
            else if (titleL.contains(q)) score += 75

            if (synL.any { it == q }) score += 115
            else if (synL.any { it.contains(q) }) score += 75

            if (drugTagsL.any { it.contains(q) || normalizeKey(it) in matchedDrugIds }) {
                score += 70
            }
            if (condTagsL.any { it.contains(q) }) {
                score += 55
            }

            val bodyText = buildString {
                topic.firstLine.forEach { append(" ${it.drug} ${it.startDose} ${it.usualDose} ${it.maxDose} ${it.notes}") }
                topic.steps.forEach { append(" ${it.action} ${it.drug} ${it.dose} ${it.ifNoResponse}") }
                topic.branches.forEach { append(" ${it.condition} ${it.action}") }
                topic.warnings.forEach { append(" $it") }
            }.lowercase()

            if (bodyText.contains(q)) {
                score += 40
            } else if (score == 0 && tokens.size > 1) {
                val allText = "$titleL ${synL.joinToString(" ")} ${drugTagsL.joinToString(" ")} $bodyText"
                if (tokens.all { allText.contains(it) }) score += 35
            }

            if (score > 0) {
                val pagesInfo = if (topic.source.bookPages.isNotBlank()) " • p.${topic.source.bookPages}" else ""
                hits.add(
                    SearchHit(
                        id = topic.id,
                        title = topic.title,
                        subtitle = "${formatTopicTypeLabel(topic.type)} • ${topic.status.replace('_', ' ')}$pagesInfo",
                        badge = "TOPIC",
                        kind = SearchHitKind.TOPIC,
                        score = score,
                        isExample = topic.isExample,
                    )
                )
            }
        }

        return hits.sortedWith(compareByDescending<SearchHit> { it.score }.thenBy { it.title })
    }

    private fun computeSuggestions(bundle: MaudsleyDataBundle, rawQuery: String): List<String> {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val pool = linkedSetOf<String>()
        bundle.drugs.forEach { d ->
            pool.add(d.genericName)
            d.brands.forEach(pool::add)
            d.synonyms.forEach(pool::add)
        }
        bundle.conditions.forEach { c ->
            pool.add(c.name)
            c.synonyms.forEach(pool::add)
        }
        bundle.topics.forEach { t ->
            pool.add(t.title)
            t.synonyms.forEach(pool::add)
        }
        return pool
            .filter { it.lowercase().contains(q) && !it.equals(rawQuery.trim(), ignoreCase = true) }
            .sortedBy { if (it.lowercase().startsWith(q)) 0 else 1 }
            .take(6)
    }
}
