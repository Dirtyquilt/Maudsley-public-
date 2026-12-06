package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AssembledDrugProfile
import com.example.data.DrugTextBlock
import com.example.data.DrugTopicBlock
import com.example.ui.components.ClinicalDataTable
import com.example.ui.components.ExampleWarningBanner
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.SourcePdfButtonsRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalClinicalColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedicationDetailScreen(
    profile: AssembledDrugProfile,
    isBookmarked: Boolean,
    isPdfLinked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenCondition: (String) -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
    onRecordViewed: () -> Unit,
) {
    val drug = profile.drug
    LaunchedEffect(drug.id) { onRecordViewed() }

    val clinical = LocalClinicalColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = drug.genericName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("medication_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("medication_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark medication",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        SelectionContainer {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (drug.isExample) {
                    item { ExampleWarningBanner() }
                }

                // 1. Class and brands (always shown from /data/drugs/<generic>.json)
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = drug.genericName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Class: ${drug.drugClass.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (drug.brands.isNotEmpty()) {
                                Text(
                                    text = "Brand names: ${drug.brands.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (drug.synonyms.isNotEmpty()) {
                                Text(
                                    text = "Synonyms: ${drug.synonyms.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "Auto-assembled from ${profile.linkedTopicCount} linked topic${if (profile.linkedTopicCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Critical completeness banner: "Not yet extracted" chapters
                item {
                    Surface(
                        color = clinical.cautionContainer,
                        border = BorderStroke(1.dp, clinical.caution.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drug_not_yet_extracted_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Extraction completeness notice",
                                tint = clinical.caution,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Not yet extracted",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = clinical.caution,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (profile.notYetExtractedChapters.isEmpty()) {
                                        "Phase 0 shell: Table of Contents and chapters are not extracted yet. Do not treat this page as a complete monograph."
                                    } else {
                                        "Chapters still marked todo: ${profile.notYetExtractedChapters.joinToString(" • ")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // 2. Indications and where it sits in each condition's pathway
                if (profile.pathwayEntries.isNotEmpty()) {
                    item { SectionHeaderLabel("Indications & Pathway Position") }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                profile.pathwayEntries.forEachIndexed { idx, entry ->
                                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    if (entry.conditionId != null) onOpenCondition(entry.conditionId)
                                                    else onOpenTopic(entry.topicId)
                                                }
                                                .padding(vertical = 2.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.conditionName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = "From: ${entry.topicTitle}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            StatusBadge(
                                                text = entry.role,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            OriginTopicLinkPill(
                                                title = "Open topic",
                                                onClick = { onOpenTopic(entry.topicId) },
                                            )
                                            SourcePdfButtonsRow(
                                                pageRefs = entry.pageRefs,
                                                isPdfLinked = isPdfLinked,
                                                onOpenPdfPage = onOpenPdfPage,
                                                onRequestLinkPdf = onRequestLinkPdf,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Doses (start / usual / max, by indication)
                if (profile.doseEntries.isNotEmpty() || profile.doseTableBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Doses (Start / Usual / Max, by Indication)") }
                    profile.doseEntries.forEach { dose ->
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = dose.indicationTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (dose.option.startDose.isNotBlank()) DoseMiniPill("Start", dose.option.startDose)
                                        if (dose.option.usualDose.isNotBlank()) DoseMiniPill("Usual", dose.option.usualDose)
                                        if (dose.option.maxDose.isNotBlank()) DoseMiniPill("Max", dose.option.maxDose)
                                        if (dose.option.route.isNotBlank()) DoseMiniPill("Route", dose.option.route)
                                        if (dose.option.frequency.isNotBlank()) DoseMiniPill("Freq", dose.option.frequency)
                                    }
                                    if (dose.option.notes.isNotBlank()) {
                                        Text(
                                            text = dose.option.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        OriginTopicLinkPill("Open topic") { onOpenTopic(dose.topicId) }
                                        SourcePdfButtonsRow(
                                            pageRefs = dose.pageRefs,
                                            isPdfLinked = isPdfLinked,
                                            onOpenPdfPage = onOpenPdfPage,
                                            onRequestLinkPdf = onRequestLinkPdf,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    profile.doseTableBlocks.forEach { block ->
                        item {
                            DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf)
                        }
                    }
                }

                // 4. Titration
                if (profile.titrationBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Titration") }
                    profile.titrationBlocks.forEach { block ->
                        item { DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 5. Switching and cross-taper
                if (profile.switchingBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Switching & Cross-Taper") }
                    profile.switchingBlocks.forEach { block ->
                        item { DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 6. Discontinuation
                if (profile.discontinuationBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Discontinuation") }
                    profile.discontinuationBlocks.forEach { block ->
                        item { DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 7. Monitoring
                if (profile.monitoringBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Monitoring") }
                    profile.monitoringBlocks.forEach { mb ->
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    mb.items.forEachIndexed { idx, m ->
                                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(m.test, style = MaterialTheme.typography.titleSmall)
                                            if (m.scheduleText.isNotBlank()) {
                                                Text("When: ${m.scheduleText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (m.actionThreshold.isNotBlank()) {
                                                Text("Threshold: ${m.actionThreshold}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        OriginTopicLinkPill(mb.topicTitle) { onOpenTopic(mb.topicId) }
                                        SourcePdfButtonsRow(mb.pageRefs, isPdfLinked, onOpenPdfPage, onRequestLinkPdf)
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Adverse effects and their management
                if (profile.adverseEffectBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Adverse Effects & Management") }
                    profile.adverseEffectBlocks.forEach { block ->
                        item { DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 9. Interactions
                if (profile.interactionBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Interactions") }
                    profile.interactionBlocks.forEach { block ->
                        item { DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 10. Contraindications and precautions
                if (profile.contraindicationBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Contraindications & Precautions") }
                    profile.contraindicationBlocks.forEach { block ->
                        item { DrugTextBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 11. Pregnancy and breastfeeding
                if (profile.pregnancyBreastfeedingBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Pregnancy & Breastfeeding") }
                    profile.pregnancyBreastfeedingBlocks.forEach { block ->
                        item { DrugTextBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 12. Elderly, children, renal, hepatic
                if (profile.specialPopBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Elderly, Children, Renal & Hepatic") }
                    profile.specialPopBlocks.forEach { block ->
                        item { DrugTextBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 13. Overdose / toxicity
                if (profile.overdoseToxicityBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Overdose / Toxicity") }
                    profile.overdoseToxicityBlocks.forEach { block ->
                        item { DrugTopicBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                // 14. Plasma levels
                if (profile.plasmaLevelBlocks.isNotEmpty()) {
                    item { SectionHeaderLabel("Plasma Levels") }
                    profile.plasmaLevelBlocks.forEach { block ->
                        item { DrugTextBlockCard(block, isPdfLinked, onOpenTopic, onOpenPdfPage, onRequestLinkPdf) }
                    }
                }

                if (profile.linkedTopicCount == 0) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "0 topics extracted for this medication so far. Headings populate automatically as topics tagging this drug are extracted and approved.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrugTopicBlockCard(
    block: DrugTopicBlock,
    isPdfLinked: Boolean,
    onOpenTopic: (String) -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(block.topicTitle, style = MaterialTheme.typography.titleSmall)
            block.summaryLines.forEach { line ->
                Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            block.tables.forEach { table ->
                ClinicalDataTable(table = table)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OriginTopicLinkPill("Open topic") { onOpenTopic(block.topicId) }
                SourcePdfButtonsRow(block.pageRefs, isPdfLinked, onOpenPdfPage, onRequestLinkPdf)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrugTextBlockCard(
    block: DrugTextBlock,
    isPdfLinked: Boolean,
    onOpenTopic: (String) -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            block.lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OriginTopicLinkPill(block.topicTitle) { onOpenTopic(block.topicId) }
                SourcePdfButtonsRow(block.pageRefs, isPdfLinked, onOpenPdfPage, onRequestLinkPdf)
            }
        }
    }
}

@Composable
private fun OriginTopicLinkPill(
    title: String,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
