package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TopicSource(
    val chapter: Int = 0,
    val section: String = "",
    @Json(name = "book_pages") val bookPages: String = "",
    @Json(name = "pdf_pages") val pdfPages: String = "",
    @Json(name = "tables_figures") val tablesFigures: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FirstLineOption(
    val drug: String = "",
    @Json(name = "drug_id") val drugId: String = "",
    @Json(name = "start_dose") val startDose: String = "",
    @Json(name = "usual_dose") val usualDose: String = "",
    @Json(name = "max_dose") val maxDose: String = "",
    val route: String = "",
    val frequency: String = "",
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class ProtocolStep(
    val n: Int = 0,
    val action: String = "",
    val drug: String = "",
    @Json(name = "drug_id") val drugId: String = "",
    val dose: String = "",
    val duration: String = "",
    @Json(name = "if_no_response") val ifNoResponse: String = "",
    val branches: Map<String, String> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class ProtocolBranch(
    val condition: String = "",
    val action: String = "",
)

@JsonClass(generateAdapter = true)
data class ClinicalTable(
    val title: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class MonitoringItem(
    val test: String = "",
    val whenDue: String = "",
    @Json(name = "when") val whenField: String = "",
    @Json(name = "action_threshold") val actionThreshold: String = "",
) {
    val scheduleText: String
        get() = whenField.ifBlank { whenDue }
}

@JsonClass(generateAdapter = true)
data class SpecialPopulations(
    val pregnancy: String = "",
    val breastfeeding: String = "",
    val elderly: String = "",
    val children: String = "",
    val renal: String = "",
    val hepatic: String = "",
    val cardiac: String = "",
    @Json(name = "substance_use") val substanceUse: String = "",
) {
    fun hasAnyContent(): Boolean = listOf(
        pregnancy, breastfeeding, elderly, children, renal, hepatic, cardiac, substanceUse
    ).any { it.isNotBlank() }

    fun nonEmptyEntries(): List<Pair<String, String>> = listOf(
        "Pregnancy" to pregnancy,
        "Breastfeeding" to breastfeeding,
        "Elderly" to elderly,
        "Children & Adolescents" to children,
        "Renal Impairment" to renal,
        "Hepatic Impairment" to hepatic,
        "Cardiac" to cardiac,
        "Substance Use" to substanceUse,
    ).filter { it.second.isNotBlank() }
}

@JsonClass(generateAdapter = true)
data class TopicRecord(
    val id: String = "",
    val title: String = "",
    @Json(name = "is_example") val isExample: Boolean = false,
    val type: String = "algorithm",
    @Json(name = "section_group") val sectionGroup: String = "",
    @Json(name = "condition_tags") val conditionTags: List<String> = emptyList(),
    @Json(name = "drug_tags") val drugTags: List<String> = emptyList(),
    @Json(name = "drug_roles") val drugRoles: Map<String, String> = emptyMap(),
    val synonyms: List<String> = emptyList(),
    val source: TopicSource = TopicSource(),
    val provenance: String = "condensed",
    @Json(name = "first_line") val firstLine: List<FirstLineOption> = emptyList(),
    val steps: List<ProtocolStep> = emptyList(),
    val branches: List<ProtocolBranch> = emptyList(),
    val tables: List<ClinicalTable> = emptyList(),
    val monitoring: List<MonitoringItem> = emptyList(),
    @Json(name = "special_populations") val specialPopulations: SpecialPopulations = SpecialPopulations(),
    val warnings: List<String> = emptyList(),
    val notes: List<String> = emptyList(),
    @Json(name = "verify_flags") val verifyFlags: List<String> = emptyList(),
    val status: String = "extracted",
)

@JsonClass(generateAdapter = true)
data class DrugRecord(
    val id: String = "",
    @Json(name = "generic_name") val genericName: String = "",
    @Json(name = "drug_class") val drugClass: String = "",
    val brands: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    @Json(name = "topic_ids") val topicIds: List<String> = emptyList(),
    @Json(name = "is_example") val isExample: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ConditionIndexItem(
    val id: String = "",
    val name: String = "",
    val chapter: Int = 0,
    @Json(name = "chapter_title") val chapterTitle: String = "",
    val category: String = "",
    val synonyms: List<String> = emptyList(),
    @Json(name = "is_example") val isExample: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class DrugIndexItem(
    val id: String = "",
    @Json(name = "generic_name") val genericName: String = "",
    @Json(name = "drug_class") val drugClass: String = "",
    val brands: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    @Json(name = "is_example") val isExample: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class DataIndex(
    @Json(name = "schema_version") val schemaVersion: String = "1.0",
    val phase: Int = 0,
    val note: String = "",
    val conditions: List<ConditionIndexItem> = emptyList(),
    val drugs: List<DrugIndexItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TrackerTopicItem(
    val id: String = "",
    val title: String = "",
    val type: String = "",
    @Json(name = "book_pages") val bookPages: String = "",
    @Json(name = "pdf_pages") val pdfPages: String = "",
    val status: String = "todo",
    val priority: Boolean = false,
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class TrackerChapter(
    @Json(name = "chapter_number") val chapterNumber: Int = 0,
    val title: String = "",
    val items: List<TrackerTopicItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TrackerData(
    @Json(name = "schema_version") val schemaVersion: String = "1.0",
    val phase: Int = 0,
    @Json(name = "book_title") val bookTitle: String = "",
    val edition: String = "",
    @Json(name = "book_to_pdf_offset") val bookToPdfOffset: Int = 0,
    @Json(name = "expected_pdf_pages") val expectedPdfPages: Int = 0,
    val note: String = "",
    val chapters: List<TrackerChapter> = emptyList(),
)

data class PageRangeRef(
    val label: String,
    val pdfStartPage: Int,
    val pdfPagesText: String,
    val bookPagesText: String,
)

fun TopicSource.parsePageRanges(bookToPdfOffset: Int): List<PageRangeRef> {
    val pdfParts = pdfPages.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }
    val bookParts = bookPages.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }

    if (pdfParts.isNotEmpty()) {
        return pdfParts.mapIndexedNotNull { idx, pdfPart ->
            val startNum = Regex("\\d+").find(pdfPart)?.value?.toIntOrNull() ?: return@mapIndexedNotNull null
            val bookPart = bookParts.getOrElse(idx) { bookParts.firstOrNull().orEmpty() }
            val label = if (bookPart.isNotBlank() && bookPart != pdfPart) {
                "Open p.$bookPart (PDF p.$pdfPart)"
            } else {
                "Open p.$pdfPart"
            }
            PageRangeRef(
                label = label,
                pdfStartPage = startNum,
                pdfPagesText = pdfPart,
                bookPagesText = bookPart,
            )
        }
    }

    if (bookParts.isNotEmpty()) {
        return bookParts.mapIndexedNotNull { _, bookPart ->
            val startBook = Regex("\\d+").find(bookPart)?.value?.toIntOrNull() ?: return@mapIndexedNotNull null
            val pdfStart = (startBook + bookToPdfOffset).coerceAtLeast(1)
            PageRangeRef(
                label = "Open p.$bookPart (PDF p.$pdfStart)",
                pdfStartPage = pdfStart,
                pdfPagesText = pdfStart.toString(),
                bookPagesText = bookPart,
            )
        }
    }
    return emptyList()
}

data class ChapterCoverageStats(
    val chapterNumber: Int,
    val title: String,
    val total: Int,
    val todo: Int,
    val extracted: Int,
    val approved: Int,
    val needsCheck: Int,
    val skipped: Int,
)

data class CoverageSummary(
    val phase: Int,
    val edition: String,
    val totalItems: Int,
    val todoCount: Int,
    val extractedCount: Int,
    val approvedCount: Int,
    val needsCheckCount: Int,
    val skippedCount: Int,
    val exampleTopicCount: Int,
    val chapters: List<ChapterCoverageStats>,
    val todoChapterLabels: List<String>,
)

data class MaudsleyDataBundle(
    val tracker: TrackerData,
    val index: DataIndex,
    val topics: List<TopicRecord>,
    val drugs: List<DrugRecord>,
    val conditions: List<ConditionIndexItem>,
    val topicsById: Map<String, TopicRecord>,
    val drugsById: Map<String, DrugRecord>,
    val conditionsById: Map<String, ConditionIndexItem>,
    val coverage: CoverageSummary,
) {
    fun topicsForCondition(condition: ConditionIndexItem): List<TopicRecord> {
        val condIdNorm = normalizeKey(condition.id)
        val condNameNorm = normalizeKey(condition.name)
        return topics.filter { topic ->
            topic.conditionTags.any { tag ->
                val tagNorm = normalizeKey(tag)
                tagNorm == condIdNorm || tagNorm == condNameNorm
            }
        }
    }

    fun topicsForDrug(drug: DrugRecord): List<TopicRecord> {
        val drugIdNorm = normalizeKey(drug.id)
        val drugNameNorm = normalizeKey(drug.genericName)
        return topics.filter { topic ->
            topic.id in drug.topicIds ||
                topic.drugTags.any { tag ->
                    val tagNorm = normalizeKey(tag)
                    tagNorm == drugIdNorm || tagNorm == drugNameNorm
                } ||
                topic.firstLine.any { fl ->
                    normalizeKey(fl.drugId) == drugIdNorm || normalizeKey(fl.drug) == drugNameNorm
                }
        }.distinctBy { it.id }
    }

    fun resolveDrugId(drugNameOrId: String): String? {
        if (drugNameOrId.isBlank()) return null
        val norm = normalizeKey(drugNameOrId)
        drugsById[drugNameOrId]?.let { return it.id }
        return drugs.firstOrNull { d ->
            normalizeKey(d.id) == norm ||
                normalizeKey(d.genericName) == norm ||
                d.brands.any { normalizeKey(it) == norm } ||
                d.synonyms.any { normalizeKey(it) == norm }
        }?.id
    }
}

fun normalizeKey(value: String): String =
    value.lowercase().trim().replace(Regex("[^a-z0-9]+"), "-").trim('-')

object ConditionSectionOrder {
    val ORDERED_GROUPS: List<Pair<String, String>> = listOf(
        "first_line" to "First-Line Treatment",
        "alternatives" to "Alternative First-Line Options",
        "second_line" to "Second-Line Options",
        "treatment_resistant" to "Treatment-Resistant Pathway",
        "augmentation" to "Augmentation Options",
        "doses_titration" to "Doses & Titration",
        "switching" to "Switching & Cross-Taper",
        "duration_maintenance" to "Duration, Maintenance & Discontinuation",
        "monitoring" to "Monitoring",
        "adverse_effects" to "Adverse Effects & Management",
        "special_populations" to "Special Populations",
        "key_considerations" to "Key Considerations & Interactions",
    )

    fun resolveGroupKey(topic: TopicRecord): String {
        if (topic.sectionGroup.isNotBlank()) return topic.sectionGroup
        return when (topic.type.lowercase()) {
            "first_line_options", "algorithm" -> "first_line"
            "titration", "dose_table" -> "doses_titration"
            "switching" -> "switching"
            "discontinuation" -> "duration_maintenance"
            "monitoring" -> "monitoring"
            "adverse_effect" -> "adverse_effects"
            "special_population" -> "special_populations"
            "interaction", "drug_profile" -> "key_considerations"
            else -> "key_considerations"
        }
    }
}

fun formatTopicTypeLabel(type: String): String = when (type.lowercase()) {
    "algorithm" -> "Algorithm"
    "titration" -> "Titration"
    "dose_table" -> "Dose Table"
    "first_line_options" -> "First-Line"
    "monitoring" -> "Monitoring"
    "switching" -> "Switching"
    "adverse_effect" -> "Adverse Effects"
    "special_population" -> "Special Pop."
    "interaction" -> "Interactions"
    "discontinuation" -> "Discontinuation"
    "drug_profile" -> "Drug Profile"
    else -> type.replace("_", " ").replaceFirstChar { it.uppercase() }
}
