package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FirstLineOption
import com.example.data.MaudsleyDataBundle
import com.example.data.TopicRecord
import com.example.data.formatTopicTypeLabel
import com.example.data.parsePageRanges
import com.example.ui.components.ClinicalDataTable
import com.example.ui.components.CollapsibleClinicalSection
import com.example.ui.components.ExampleWarningBanner
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.SourcePdfButtonsRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.TappableDrugChip
import com.example.ui.components.TopicStatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TopicDetailScreen(
    topic: TopicRecord,
    bundle: MaudsleyDataBundle,
    isBookmarked: Boolean,
    isPdfLinked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenDrug: (String) -> Unit,
    onOpenCondition: (String) -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
    onRecordViewed: () -> Unit,
) {
    LaunchedEffect(topic.id) { onRecordViewed() }

    val clinical = LocalClinicalColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val pageRefs = remember(topic, bundle.tracker.bookToPdfOffset) {
        topic.source.parsePageRanges(bundle.tracker.bookToPdfOffset)
    }

    val shareText = remember(topic) { buildTopicShareText(topic) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = formatTopicTypeLabel(topic.type),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("topic_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(shareText))
                            scope.launch { snackbarHostState.showSnackbar("Protocol summary copied") }
                        },
                        modifier = Modifier.testTag("topic_copy_button"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy protocol")
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, topic.title)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share protocol"))
                        },
                        modifier = Modifier.testTag("topic_share_button"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share protocol")
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("topic_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark topic",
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
                // 0. Example warning banner
                if (topic.isExample) {
                    item { ExampleWarningBanner() }
                }

                // 1. Title + Type / Status / Provenance badges
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StatusBadge(
                                text = formatTopicTypeLabel(topic.type),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            TopicStatusBadge(status = topic.status, isExample = topic.isExample)
                            StatusBadge(
                                text = "Provenance: ${topic.provenance}",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // 2. Visible amber verify_flags badge / card if any
                if (topic.verifyFlags.isNotEmpty()) {
                    item {
                        Surface(
                            color = clinical.cautionContainer,
                            border = BorderStroke(1.dp, clinical.caution.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("topic_verify_flags_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = "Verify flags",
                                        tint = clinical.caution,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "VERIFY FLAGS (${topic.verifyFlags.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = clinical.caution,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                topic.verifyFlags.forEach { flag ->
                                    Text(
                                        text = "• $flag",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. FIRST-LINE card
                if (topic.firstLine.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeaderLabel("First-Line Treatment")
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("topic_first_line_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    topic.firstLine.forEachIndexed { idx, opt ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                        FirstLineRowBlock(
                                            option = opt,
                                            resolvedDrugId = bundle.resolveDrugId(opt.drugId.ifBlank { opt.drug }),
                                            onOpenDrug = onOpenDrug,
                                        )
                                    }
                                    if (pageRefs.isNotEmpty()) {
                                        SourcePdfButtonsRow(
                                            pageRefs = pageRefs,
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

                // 4. Steps & Branches (numbered, with "if no response" arrows)
                if (topic.steps.isNotEmpty() || topic.branches.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeaderLabel("Protocol Steps & Decision Branches")
                            topic.steps.forEach { step ->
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
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = step.n.toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = step.action,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )

                                                val stepDrugId = bundle.resolveDrugId(step.drugId.ifBlank { step.drug })
                                                if (step.drug.isNotBlank() || step.dose.isNotBlank() || step.duration.isNotBlank()) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        if (step.drug.isNotBlank()) {
                                                            if (stepDrugId != null) {
                                                                TappableDrugChip(
                                                                    label = step.drug,
                                                                    onClick = { onOpenDrug(stepDrugId) },
                                                                )
                                                            } else {
                                                                StatusBadge(
                                                                    text = step.drug,
                                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                )
                                                            }
                                                        }
                                                        if (step.dose.isNotBlank()) {
                                                            DoseMiniPill(label = "Dose", value = step.dose)
                                                        }
                                                        if (step.duration.isNotBlank()) {
                                                            DoseMiniPill(label = "Duration", value = step.duration)
                                                        }
                                                    }
                                                }

                                                if (step.ifNoResponse.isNotBlank()) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(8.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalAlignment = Alignment.Top,
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.SubdirectoryArrowRight,
                                                                contentDescription = "If no response",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                            Text(
                                                                text = "If no response: ${step.ifNoResponse}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            )
                                                        }
                                                    }
                                                }

                                                if (step.branches.isNotEmpty()) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        step.branches.forEach { (cond, act) ->
                                                            Surface(
                                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                                shape = RoundedCornerShape(6.dp),
                                                                modifier = Modifier.fillMaxWidth(),
                                                            ) {
                                                                Text(
                                                                    text = "${cond.replace('_', ' ').replaceFirstChar { it.uppercase() }} → $act",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    modifier = Modifier.padding(8.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (topic.branches.isNotEmpty()) {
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
                                            text = "Decision Branches",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        topic.branches.forEachIndexed { idx, branch ->
                                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = branch.condition,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.SubdirectoryArrowRight,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Text(
                                                        text = branch.action,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (pageRefs.isNotEmpty()) {
                                SourcePdfButtonsRow(
                                    pageRefs = pageRefs,
                                    isPdfLinked = isPdfLinked,
                                    onOpenPdfPage = onOpenPdfPage,
                                    onRequestLinkPdf = onRequestLinkPdf,
                                )
                            }
                        }
                    }
                }

                // 5. Dose and Titration Tables
                if (topic.tables.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeaderLabel("Dose & Titration Tables")
                            topic.tables.forEach { table ->
                                ClinicalDataTable(table = table)
                            }
                        }
                    }
                }

                // 6. Monitoring Table
                if (topic.monitoring.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeaderLabel("Monitoring")
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    topic.monitoring.forEachIndexed { idx, m ->
                                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = m.test,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (m.scheduleText.isNotBlank()) {
                                                Text(
                                                    text = "When: ${m.scheduleText}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (m.actionThreshold.isNotBlank()) {
                                                Text(
                                                    text = "Action threshold: ${m.actionThreshold}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Warnings (highlighted)
                if (topic.warnings.isNotEmpty()) {
                    item {
                        Surface(
                            color = clinical.alertContainer,
                            border = BorderStroke(1.dp, clinical.alert.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = "Clinical warnings",
                                        tint = clinical.alert,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "WARNINGS, CONTRAINDICATIONS & ERRORS TO AVOID",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = clinical.alert,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                topic.warnings.forEach { w ->
                                    Text(
                                        text = "• $w",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. Linked Drugs & Conditions quick navigation
                if (topic.drugTags.isNotEmpty() || topic.conditionTags.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionHeaderLabel("Linked Drugs & Conditions")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                topic.drugTags.forEach { tag ->
                                    val drugId = bundle.resolveDrugId(tag)
                                    val displayName = drugId?.let { bundle.drugsById[it]?.genericName } ?: tag
                                    if (drugId != null) {
                                        TappableDrugChip(
                                            label = displayName,
                                            onClick = { onOpenDrug(drugId) },
                                        )
                                    }
                                }
                                topic.conditionTags.forEach { tag ->
                                    val cond = bundle.conditions.firstOrNull {
                                        it.id.equals(tag, ignoreCase = true) || it.name.equals(tag, ignoreCase = true)
                                    }
                                    if (cond != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            shape = RoundedCornerShape(8.dp),
                                            onClick = { onOpenCondition(cond.id) },
                                        ) {
                                            Text(
                                                text = cond.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 9. Special Populations (collapsible)
                if (topic.specialPopulations.hasAnyContent()) {
                    item {
                        CollapsibleClinicalSection(
                            title = "Special Populations",
                            subtitle = "${topic.specialPopulations.nonEmptyEntries().size} population notes",
                            initiallyExpanded = false,
                            testTag = "topic_special_populations_section",
                        ) {
                            topic.specialPopulations.nonEmptyEntries().forEach { (label, value) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // 10. Notes (collapsible)
                if (topic.notes.isNotEmpty()) {
                    item {
                        CollapsibleClinicalSection(
                            title = "Clinical Notes",
                            subtitle = "${topic.notes.size} note${if (topic.notes.size == 1) "" else "s"}",
                            initiallyExpanded = false,
                            testTag = "topic_notes_section",
                        ) {
                            topic.notes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // 11. Source: View in Maudsley (collapsed by default at bottom)
                item {
                    CollapsibleClinicalSection(
                        title = "Source: View in Maudsley",
                        subtitle = buildString {
                            append("Ch ${topic.source.chapter}")
                            if (topic.source.bookPages.isNotBlank()) append(" • Book p.${topic.source.bookPages}")
                            if (topic.source.pdfPages.isNotBlank()) append(" • PDF p.${topic.source.pdfPages}")
                        },
                        initiallyExpanded = false,
                        testTag = "topic_source_section",
                    ) {
                        Text(
                            text = "Chapter ${topic.source.chapter}: ${topic.source.section.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Book pages: ${topic.source.bookPages.ifBlank { "—" }}  |  PDF pages: ${topic.source.pdfPages.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (topic.source.tablesFigures.isNotEmpty()) {
                            Text(
                                text = "Tables / Figures: ${topic.source.tablesFigures.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Provenance: ${topic.provenance}  |  Status: ${topic.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        SourcePdfButtonsRow(
                            pageRefs = pageRefs,
                            isPdfLinked = isPdfLinked,
                            onOpenPdfPage = onOpenPdfPage,
                            onRequestLinkPdf = onRequestLinkPdf,
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FirstLineRowBlock(
    option: FirstLineOption,
    resolvedDrugId: String?,
    onOpenDrug: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (resolvedDrugId != null) {
            TappableDrugChip(
                label = option.drug,
                onClick = { onOpenDrug(resolvedDrugId) },
                modifier = Modifier.testTag("first_line_drug_$resolvedDrugId"),
            )
        } else {
            Text(
                text = option.drug,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }

        // Strictly separated dose fields — never merged!
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (option.startDose.isNotBlank()) DoseMiniPill(label = "Start", value = option.startDose)
            if (option.usualDose.isNotBlank()) DoseMiniPill(label = "Usual", value = option.usualDose)
            if (option.maxDose.isNotBlank()) DoseMiniPill(label = "Max", value = option.maxDose)
            if (option.route.isNotBlank()) DoseMiniPill(label = "Route", value = option.route)
            if (option.frequency.isNotBlank()) DoseMiniPill(label = "Frequency", value = option.frequency)
        }

        if (option.notes.isNotBlank()) {
            Text(
                text = option.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DoseMiniPill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun buildTopicShareText(topic: TopicRecord): String = buildString {
    if (topic.isExample) appendLine("[EXAMPLE — NOT MEDICAL CONTENT]")
    appendLine(topic.title)
    appendLine("Source: Ch ${topic.source.chapter} • Book p.${topic.source.bookPages} • PDF p.${topic.source.pdfPages}")
    if (topic.firstLine.isNotEmpty()) {
        appendLine("\nFIRST-LINE:")
        topic.firstLine.forEach { f ->
            appendLine("- ${f.drug} | Start: ${f.startDose} | Usual: ${f.usualDose} | Max: ${f.maxDose} | ${f.route} ${f.frequency}")
        }
    }
    if (topic.steps.isNotEmpty()) {
        appendLine("\nSTEPS:")
        topic.steps.forEach { s ->
            appendLine("${s.n}. ${s.action}")
            if (s.ifNoResponse.isNotBlank()) appendLine("   -> If no response: ${s.ifNoResponse}")
        }
    }
    if (topic.warnings.isNotEmpty()) {
        appendLine("\nWARNINGS:")
        topic.warnings.forEach { appendLine("- $it") }
    }
}
