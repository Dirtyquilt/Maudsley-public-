package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConditionEntry
import com.example.data.MaudsleyDatabase
import com.example.ui.components.ClinicalWarningBanner
import com.example.ui.components.ExpandableProtocolCard
import com.example.ui.components.PrescribingTableCard
import com.example.ui.components.SourceVerificationDrawer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConditionDetailScreen(
    condition: ConditionEntry,
    db: MaudsleyDatabase,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenMedication: (String) -> Unit,
    onOpenCondition: (String) -> Unit,
    onRecordViewed: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(condition.id) {
        onRecordViewed()
    }

    // First 3 protocol cards expanded by default for 30–90 sec clinical scanning
    val expandedState = remember(condition.id) {
        mutableStateMapOf<Int, Boolean>().apply {
            condition.protocolSections.indices.forEach { idx ->
                put(idx, idx < 3)
            }
        }
    }

    val linkedMeds = remember(condition.id, db) {
        condition.relatedMedicationIds.mapNotNull { id -> db.medications.find { it.id == id } }
    }
    val linkedConds = remember(condition.id, db) {
        condition.relatedConditionIds.mapNotNull { id -> db.conditions.find { it.id == id } }
    }

    fun buildClinicalNoteText(): String = buildString {
        appendLine("${condition.title.uppercase()} — Maudsley 15e (Ch ${condition.chapterNumber}, pp. ${condition.bookPageStart}–${condition.bookPageEnd} | PDF pp. ${condition.pdfPageStart}–${condition.pdfPageEnd})")
        appendLine()
        appendLine("Summary: ${condition.quickSummary}")
        if (condition.clinicalWarnings.isNotEmpty()) {
            appendLine("\nSAFETY WARNINGS:")
            condition.clinicalWarnings.forEach { appendLine("! $it") }
        }
        condition.protocolSections.forEach { sec ->
            appendLine("\n[${sec.role}] ${sec.heading}")
            sec.bullets.forEach { appendLine("• $it") }
        }
        appendLine("\nSource: The Maudsley Prescribing Guidelines in Psychiatry, 15th Edition (2025).")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ch ${condition.chapterNumber} • pp. ${condition.bookPageStart}–${condition.bookPageEnd}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("condition_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(buildClinicalNoteText()))
                            Toast.makeText(context, "Clinical protocol copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_condition_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy clinical note")
                    }
                    IconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Maudsley 15e: ${condition.title}")
                                putExtra(Intent.EXTRA_TEXT, buildClinicalNoteText())
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share clinical note"))
                        },
                        modifier = Modifier.testTag("share_condition_button"),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share clinical note")
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("bookmark_detail_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark protocol",
                            tint = if (isBookmarked) cs.primary else cs.onSurface,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.surface,
                    titleContentColor = cs.onSurface,
                ),
            )
        },
        containerColor = cs.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header Card with Title, Part, Citation & Quick Summary
            item {
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = cs.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = condition.partTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "PDF pp. ${condition.pdfPageStart}–${condition.pdfPageEnd}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = condition.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = cs.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                text = condition.quickSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            }

            // Safety Warnings Banner
            if (condition.clinicalWarnings.isNotEmpty()) {
                item {
                    ClinicalWarningBanner(warnings = condition.clinicalWarnings)
                }
            }

            // Expand / Collapse All Controls
            if (condition.protocolSections.size > 1) {
                item {
                    val allExpanded = condition.protocolSections.indices.all { expandedState[it] == true }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Clinical Protocols (${condition.protocolSections.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground,
                        )
                        TextButton(
                            onClick = {
                                val target = !allExpanded
                                condition.protocolSections.indices.forEach { expandedState[it] = target }
                            },
                            modifier = Modifier.testTag("toggle_all_sections_button"),
                        ) {
                            Text(if (allExpanded) "Collapse all" else "Expand all")
                        }
                    }
                }
            }

            // Structured Protocol Sections
            itemsIndexed(condition.protocolSections) { index, section ->
                ExpandableProtocolCard(
                    section = section,
                    expanded = expandedState[index] ?: (index < 3),
                    onToggle = { expandedState[index] = !(expandedState[index] ?: (index < 3)) },
                )
            }

            // Extracted Prescribing Tables
            if (condition.tables.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Prescribing Tables (${condition.tables.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onBackground,
                    )
                }
                itemsIndexed(condition.tables) { _, table ->
                    PrescribingTableCard(table = table)
                }
            }

            // Linked Medications
            if (linkedMeds.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Linked Medications (${linkedMeds.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                linkedMeds.forEach { med ->
                                    AssistChip(
                                        onClick = { onOpenMedication(med.id) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Medication,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text(med.genericName) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Related Maudsley Protocols
            if (linkedConds.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Related Maudsley Protocols",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            linkedConds.forEach { rel ->
                                Surface(
                                    color = cs.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenCondition(rel.id) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = rel.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "p. ${rel.bookPageStart}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Expandable "View in Maudsley (Source)" Drawer
            item {
                SourceVerificationDrawer(
                    chapterNumber = condition.chapterNumber,
                    chapterTitle = condition.chapterTitle,
                    subsectionTitle = condition.title,
                    bookPageStart = condition.bookPageStart,
                    bookPageEnd = condition.bookPageEnd,
                    pdfPageStart = condition.pdfPageStart,
                    pdfPageEnd = condition.pdfPageEnd,
                    excerpts = condition.sourceExcerpts,
                    verificationFlags = condition.verificationFlags,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
