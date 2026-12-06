package com.example.data

data class DrugPathwayEntry(
    val conditionId: String?,
    val conditionName: String,
    val role: String,
    val topicId: String,
    val topicTitle: String,
    val pageRefs: List<PageRangeRef>,
)

data class DrugDoseEntry(
    val indicationTitle: String,
    val option: FirstLineOption,
    val topicId: String,
    val pageRefs: List<PageRangeRef>,
)

data class DrugTopicBlock(
    val topicId: String,
    val topicTitle: String,
    val topicType: String,
    val summaryLines: List<String>,
    val tables: List<ClinicalTable>,
    val pageRefs: List<PageRangeRef>,
)

data class DrugMonitoringBlock(
    val topicId: String,
    val topicTitle: String,
    val items: List<MonitoringItem>,
    val pageRefs: List<PageRangeRef>,
)

data class DrugTextBlock(
    val topicId: String,
    val topicTitle: String,
    val label: String,
    val lines: List<String>,
    val pageRefs: List<PageRangeRef>,
)

/**
 * Auto-assembled Drug Page view derived purely from linked TopicRecords (single source of truth).
 * Empty lists mean the heading is hidden in the UI.
 */
data class AssembledDrugProfile(
    val drug: DrugRecord,
    val linkedTopicCount: Int,
    val pathwayEntries: List<DrugPathwayEntry>,
    val doseEntries: List<DrugDoseEntry>,
    val doseTableBlocks: List<DrugTopicBlock>,
    val titrationBlocks: List<DrugTopicBlock>,
    val switchingBlocks: List<DrugTopicBlock>,
    val discontinuationBlocks: List<DrugTopicBlock>,
    val monitoringBlocks: List<DrugMonitoringBlock>,
    val adverseEffectBlocks: List<DrugTopicBlock>,
    val interactionBlocks: List<DrugTopicBlock>,
    val contraindicationBlocks: List<DrugTextBlock>,
    val pregnancyBreastfeedingBlocks: List<DrugTextBlock>,
    val specialPopBlocks: List<DrugTextBlock>,
    val overdoseToxicityBlocks: List<DrugTopicBlock>,
    val plasmaLevelBlocks: List<DrugTextBlock>,
    val notYetExtractedChapters: List<String>,
)

object DrugAssemblyEngine {

    fun assemble(drug: DrugRecord, bundle: MaudsleyDataBundle): AssembledDrugProfile {
        val topics = bundle.topicsForDrug(drug)
        val offset = bundle.tracker.bookToPdfOffset
        val drugIdNorm = normalizeKey(drug.id)
        val drugNameNorm = normalizeKey(drug.genericName)

        fun matchesDrug(name: String, id: String): Boolean {
            return normalizeKey(id) == drugIdNorm ||
                normalizeKey(name) == drugNameNorm ||
                (name.isNotBlank() && drug.genericName.contains(name, ignoreCase = true))
        }

        // 2. Indications & pathway position
        val pathwayEntries = mutableListOf<DrugPathwayEntry>()
        topics.forEach { topic ->
            val refs = topic.source.parsePageRanges(offset)
            val role = topic.drugRoles.entries.firstOrNull { (k, _) ->
                normalizeKey(k) == drugIdNorm || normalizeKey(k) == drugNameNorm
            }?.value ?: formatTopicTypeLabel(topic.type)

            if (topic.conditionTags.isEmpty()) {
                pathwayEntries.add(
                    DrugPathwayEntry(
                        conditionId = null,
                        conditionName = topic.title,
                        role = role,
                        topicId = topic.id,
                        topicTitle = topic.title,
                        pageRefs = refs,
                    )
                )
            } else {
                topic.conditionTags.forEach { tag ->
                    val matchedCond = bundle.conditions.firstOrNull {
                        normalizeKey(it.id) == normalizeKey(tag) || normalizeKey(it.name) == normalizeKey(tag)
                    }
                    pathwayEntries.add(
                        DrugPathwayEntry(
                            conditionId = matchedCond?.id,
                            conditionName = matchedCond?.name ?: tag,
                            role = role,
                            topicId = topic.id,
                            topicTitle = topic.title,
                            pageRefs = refs,
                        )
                    )
                }
            }
        }

        // 3. Doses (start / usual / max by indication)
        val doseEntries = topics.flatMap { topic ->
            val refs = topic.source.parsePageRanges(offset)
            topic.firstLine
                .filter { matchesDrug(it.drug, it.drugId) }
                .map { opt ->
                    DrugDoseEntry(
                        indicationTitle = topic.title,
                        option = opt,
                        topicId = topic.id,
                        pageRefs = refs,
                    )
                }
        }

        fun filterTablesForDrug(tables: List<ClinicalTable>): List<ClinicalTable> {
            val needles = buildList {
                add(drug.genericName.lowercase())
                add(drug.id.replace('-', ' ').lowercase())
                // First word of generic name for compound names like "Xanomeline and trospium chloride"
                val firstWord = drug.genericName.lowercase().split(" ", "/", "-").firstOrNull { it.length >= 4 }
                if (firstWord != null) add(firstWord)
                drug.brands.forEach { if (it.length >= 4) add(it.lowercase()) }
                drug.synonyms.forEach { if (it.length >= 4) add(it.lowercase()) }
            }.distinct()

            return tables.mapNotNull { tbl ->
                val drugColIdx = tbl.headers.indexOfFirst { h ->
                    val hl = h.lowercase()
                    hl.contains("drug") || hl.contains("antipsychotic") || hl.contains("agent") || hl.contains("medication")
                }
                if (drugColIdx < 0 || tbl.rows.size <= 3) {
                    tbl
                } else {
                    val matchedRows = tbl.rows.filter { row ->
                        val cell = row.getOrElse(drugColIdx) { row.firstOrNull().orEmpty() }.lowercase()
                        needles.any { n -> cell.contains(n) }
                    }
                    if (matchedRows.isNotEmpty()) tbl.copy(rows = matchedRows) else null
                }
            }
        }

        fun topicToBlock(topic: TopicRecord): DrugTopicBlock {
            val lines = buildList {
                topic.steps.forEach { s ->
                    val prefix = if (s.n > 0) "${s.n}. " else "• "
                    val doseSuffix = if (s.dose.isNotBlank()) " [${s.dose}]" else ""
                    add("$prefix${s.action}$doseSuffix")
                }
                topic.branches.forEach { b ->
                    add("If ${b.condition}: ${b.action}")
                }
            }
            return DrugTopicBlock(
                topicId = topic.id,
                topicTitle = topic.title,
                topicType = topic.type,
                summaryLines = lines,
                tables = filterTablesForDrug(topic.tables),
                pageRefs = topic.source.parsePageRanges(offset),
            )
        }

        val doseTableBlocks = topics
            .filter { it.type.equals("dose_table", ignoreCase = true) }
            .map(::topicToBlock)

        // 4. Titration
        val titrationBlocks = topics
            .filter { it.type.equals("titration", ignoreCase = true) }
            .map(::topicToBlock)

        // 5. Switching & cross-taper
        val switchingBlocks = topics
            .filter { it.type.equals("switching", ignoreCase = true) }
            .map(::topicToBlock)

        // 6. Discontinuation
        val discontinuationBlocks = topics
            .filter { it.type.equals("discontinuation", ignoreCase = true) }
            .map(::topicToBlock)

        // 7. Monitoring
        val monitoringBlocks = topics
            .filter { it.monitoring.isNotEmpty() }
            .map { topic ->
                DrugMonitoringBlock(
                    topicId = topic.id,
                    topicTitle = topic.title,
                    items = topic.monitoring,
                    pageRefs = topic.source.parsePageRanges(offset),
                )
            }

        // 8. Adverse effects & management
        val adverseEffectBlocks = topics
            .filter { it.type.equals("adverse_effect", ignoreCase = true) }
            .map(::topicToBlock)

        // 9. Interactions
        val interactionBlocks = topics
            .filter { it.type.equals("interaction", ignoreCase = true) }
            .map(::topicToBlock)

        // 10. Contraindications & precautions (warnings)
        val contraindicationBlocks = topics
            .filter { it.warnings.isNotEmpty() }
            .map { topic ->
                DrugTextBlock(
                    topicId = topic.id,
                    topicTitle = topic.title,
                    label = "Warnings & Precautions",
                    lines = topic.warnings,
                    pageRefs = topic.source.parsePageRanges(offset),
                )
            }

        // 11. Pregnancy & breastfeeding
        val pregnancyBreastfeedingBlocks = topics.mapNotNull { topic ->
            val lines = buildList {
                if (topic.specialPopulations.pregnancy.isNotBlank()) {
                    add("Pregnancy: ${topic.specialPopulations.pregnancy}")
                }
                if (topic.specialPopulations.breastfeeding.isNotBlank()) {
                    add("Breastfeeding: ${topic.specialPopulations.breastfeeding}")
                }
            }
            if (lines.isEmpty()) null
            else DrugTextBlock(
                topicId = topic.id,
                topicTitle = topic.title,
                label = "Pregnancy & Breastfeeding",
                lines = lines,
                pageRefs = topic.source.parsePageRanges(offset),
            )
        }

        // 12. Elderly, children, renal, hepatic, cardiac, substance use
        val specialPopBlocks = topics.mapNotNull { topic ->
            val sp = topic.specialPopulations
            val lines = buildList {
                if (sp.elderly.isNotBlank()) add("Elderly: ${sp.elderly}")
                if (sp.children.isNotBlank()) add("Children & Adolescents: ${sp.children}")
                if (sp.renal.isNotBlank()) add("Renal: ${sp.renal}")
                if (sp.hepatic.isNotBlank()) add("Hepatic: ${sp.hepatic}")
                if (sp.cardiac.isNotBlank()) add("Cardiac: ${sp.cardiac}")
                if (sp.substanceUse.isNotBlank()) add("Substance use: ${sp.substanceUse}")
            }
            if (lines.isEmpty()) null
            else DrugTextBlock(
                topicId = topic.id,
                topicTitle = topic.title,
                label = "Special Populations",
                lines = lines,
                pageRefs = topic.source.parsePageRanges(offset),
            )
        }

        // 13. Overdose / toxicity
        val overdoseToxicityBlocks = topics
            .filter { t ->
                t.sectionGroup.contains("overdose", ignoreCase = true) ||
                    t.title.contains("overdose", ignoreCase = true) ||
                    t.title.contains("toxicity", ignoreCase = true)
            }
            .map(::topicToBlock)

        // 14. Plasma levels
        val plasmaLevelBlocks = topics.mapNotNull { topic ->
            val plasmaMonitoring = topic.monitoring.filter { m ->
                m.test.contains("plasma", ignoreCase = true) ||
                    m.test.contains("level", ignoreCase = true) ||
                    m.test.contains("serum", ignoreCase = true) ||
                    m.actionThreshold.contains("plasma", ignoreCase = true) ||
                    m.actionThreshold.contains("mcg/l", ignoreCase = true) ||
                    m.actionThreshold.contains("mmol/l", ignoreCase = true)
            }.map { "${it.test} (${it.scheduleText}): ${it.actionThreshold}" }

            val plasmaSteps = topic.steps.filter { s ->
                s.action.contains("plasma level", ignoreCase = true) ||
                    s.action.contains("serum level", ignoreCase = true)
            }.map { it.action }

            val combined = (plasmaMonitoring + plasmaSteps).distinct()
            if (combined.isEmpty()) null
            else DrugTextBlock(
                topicId = topic.id,
                topicTitle = topic.title,
                label = "Plasma Levels",
                lines = combined,
                pageRefs = topic.source.parsePageRanges(offset),
            )
        }

        return AssembledDrugProfile(
            drug = drug,
            linkedTopicCount = topics.size,
            pathwayEntries = pathwayEntries,
            doseEntries = doseEntries,
            doseTableBlocks = doseTableBlocks,
            titrationBlocks = titrationBlocks,
            switchingBlocks = switchingBlocks,
            discontinuationBlocks = discontinuationBlocks,
            monitoringBlocks = monitoringBlocks,
            adverseEffectBlocks = adverseEffectBlocks,
            interactionBlocks = interactionBlocks,
            contraindicationBlocks = contraindicationBlocks,
            pregnancyBreastfeedingBlocks = pregnancyBreastfeedingBlocks,
            specialPopBlocks = specialPopBlocks,
            overdoseToxicityBlocks = overdoseToxicityBlocks,
            plasmaLevelBlocks = plasmaLevelBlocks,
            notYetExtractedChapters = bundle.coverage.todoChapterLabels,
        )
    }
}
