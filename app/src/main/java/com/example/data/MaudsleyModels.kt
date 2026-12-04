package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MaudsleyDatabase(
    val schemaVersion: Int,
    val edition: String,
    val auditReport: AuditReport,
    val chapters: List<ChapterTracker>,
    val abbreviations: Map<String, String>,
    val conditions: List<ConditionEntry>,
    val medications: List<MedicationEntry>,
)

@JsonClass(generateAdapter = true)
data class AuditReport(
    val edition: String,
    val authors: String,
    val totalPdfPages: Int,
    val clinicalBookPages: String,
    val totalChapters: Int,
    val chaptersProcessed: Int,
    val conditionsIndexed: Int,
    val medicationsIndexed: Int,
    val protocolSectionsExtracted: Int,
    val monitoringProtocolsExtracted: Int,
    val tablesExtracted: Int,
    val abbreviationsIndexed: Int,
    val verifiedSourceReferences: Int,
    val unresolvedOrFlaggedItems: Int,
    val flaggedItemsList: List<FlaggedItem>,
    val auditNote: String,
)

@JsonClass(generateAdapter = true)
data class FlaggedItem(
    val conditionId: String,
    val conditionTitle: String,
    val chapterNumber: Int,
    val note: String,
)

@JsonClass(generateAdapter = true)
data class ChapterTracker(
    val chapterNumber: Int,
    val title: String,
    val category: String,
    val bookPageStart: Int,
    val bookPageEnd: Int,
    val pdfPageStart: Int,
    val pdfPageEnd: Int,
    val topicsIdentified: Int,
    val topicsExtracted: Int,
    val tablesExtracted: Int,
    val verificationFlagsCount: Int,
    val status: String,
    val topicIds: List<String>,
)

@JsonClass(generateAdapter = true)
data class ConditionEntry(
    val id: String,
    val title: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val partTitle: String,
    val category: String,
    val bookPageStart: Int,
    val bookPageEnd: Int,
    val pdfPageStart: Int,
    val pdfPageEnd: Int,
    val quickSummary: String,
    val clinicalWarnings: List<String>,
    val protocolSections: List<ProtocolSection>,
    val tables: List<PrescribingTable>,
    val verificationFlags: List<String>,
    val sourceExcerpts: List<SourceExcerpt>,
    val relatedMedicationIds: List<String>,
    val relatedConditionIds: List<String>,
    val searchTerms: List<String>,
)

@JsonClass(generateAdapter = true)
data class ProtocolSection(
    val heading: String,
    val role: String,
    val attribution: String,
    val bullets: List<String>,
)

@JsonClass(generateAdapter = true)
data class PrescribingTable(
    val tableId: String,
    val title: String,
    val bookPage: Int,
    val pdfPage: Int,
    val headers: List<String>,
    val rows: List<List<String>>,
)

@JsonClass(generateAdapter = true)
data class SourceExcerpt(
    val bookPage: Int,
    val pdfPage: Int,
    val attribution: String,
    val text: String,
)

@JsonClass(generateAdapter = true)
data class MedicationEntry(
    val id: String,
    val genericName: String,
    val drugClass: String,
    val brandNames: List<String>,
    val indications: String,
    val startingDose: String,
    val minEffectiveDose: String,
    val usualDose: String,
    val maxDose: String,
    val titration: String,
    val equivalentDose: String,
    val pharmacokinetics: String,
    val metabolism: String,
    val interactions: String,
    val contraindications: String,
    val adverseEffects: String,
    val monitoring: String,
    val switching: String,
    val pregnancyGuidance: String,
    val breastfeedingGuidance: String,
    val hepaticGuidance: String,
    val renalGuidance: String,
    val olderAdultsGuidance: String,
    val paediatricGuidance: String,
    val relatedConditionIds: List<String>,
    val sourcePages: String,
)

sealed interface SearchResultItem {
    val score: Int

    data class ConditionMatch(
        val condition: ConditionEntry,
        val matchReason: String,
        override val score: Int,
    ) : SearchResultItem

    data class MedicationMatch(
        val medication: MedicationEntry,
        val matchReason: String,
        override val score: Int,
    ) : SearchResultItem

    data class AbbreviationMatch(
        val abbr: String,
        val expansion: String,
        override val score: Int,
    ) : SearchResultItem
}
