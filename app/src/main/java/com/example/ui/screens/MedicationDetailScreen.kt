package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDatabase
import com.example.data.MedicationEntry
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedicationDetailScreen(
    medication: MedicationEntry,
    db: MaudsleyDatabase,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenCondition: (String) -> Unit,
    onRecordViewed: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val clinical = LocalClinicalColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(medication.id) {
        onRecordViewed()
    }

    val linkedConditions = remember(medication.id, db) {
        medication.relatedConditionIds.mapNotNull { id -> db.conditions.find { it.id == id } }
    }

    fun buildDrugSummaryText(): String = buildString {
        appendLine("${medication.genericName.uppercase()} (${medication.drugClass})")
        if (medication.brandNames.isNotEmpty()) appendLine("Brands: ${medication.brandNames.joinToString(", ")}")
        appendLine("Starting dose: ${medication.startingDose}")
        appendLine("Minimum effective dose: ${medication.minEffectiveDose}")
        appendLine("Usual dose: ${medication.usualDose}")
        appendLine("Maximum licensed dose: ${medication.maxDose}")
        appendLine("Titration: ${medication.titration}")
        appendLine("Monitoring: ${medication.monitoring}")
        appendLine("Contraindications: ${medication.contraindications}")
        appendLine("Interactions: ${medication.interactions}")
        appendLine("Source: Maudsley 15e — ${medication.sourcePages}")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = medication.genericName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                        onClick = {
                            clipboard.setText(AnnotatedString(buildDrugSummaryText()))
                            Toast.makeText(context, "Medication summary copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_medication_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy monograph")
                    }
                    IconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Maudsley 15e: ${medication.genericName}")
                                putExtra(Intent.EXTRA_TEXT, buildDrugSummaryText())
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share medication guide"))
                        },
                        modifier = Modifier.testTag("share_medication_button"),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share monograph")
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("bookmark_medication_detail_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark medication",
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
            // Monograph Title & Brand Chips
            item {
                Column {
                    Text(
                        text = medication.drugClass.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = medication.genericName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    if (medication.brandNames.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            medication.brandNames.forEach { brand ->
                                Surface(
                                    color = cs.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = brand,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tabular Quick Dosing Summary Card (Monospace numbers for bedside safety)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = cs.surface),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
                ) {
                    SelectionContainer {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Dosing At A Glance (Maudsley 15e)",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.primary,
                            )
                            DoseRow("Starting Dose", medication.startingDose)
                            HorizontalDivider(color = cs.outlineVariant)
                            DoseRow("Minimum Effective", medication.minEffectiveDose)
                            HorizontalDivider(color = cs.outlineVariant)
                            DoseRow("Usual Therapeutic", medication.usualDose)
                            HorizontalDivider(color = cs.outlineVariant)
                            DoseRow("Licensed Maximum", medication.maxDose, highlight = true)
                            if (medication.equivalentDose != "N/A." && medication.equivalentDose != "N/A") {
                                HorizontalDivider(color = cs.outlineVariant)
                                DoseRow("Approximate Equivalence", medication.equivalentDose)
                            }
                        }
                    }
                }
            }

            // Contraindications & Major Warnings Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = clinical.alertContainer),
                    border = BorderStroke(1.dp, clinical.alert.copy(alpha = 0.35f)),
                ) {
                    SelectionContainer {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Contraindications & Critical Precautions",
                                style = MaterialTheme.typography.titleSmall,
                                color = clinical.alert,
                            )
                            Text(
                                text = medication.contraindications,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }

            // Structured Expandable Clinical Sections
            item {
                DrugExpandableSection(
                    title = "Indications in Maudsley",
                    body = medication.indications,
                    initiallyExpanded = true,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Titration Schedule",
                    body = medication.titration,
                    initiallyExpanded = true,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Monitoring Requirements",
                    body = medication.monitoring,
                    initiallyExpanded = true,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Major Drug Interactions",
                    body = medication.interactions,
                    initiallyExpanded = false,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Adverse Effects Profile",
                    body = medication.adverseEffects,
                    initiallyExpanded = false,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Pharmacokinetics, Metabolism & TDM",
                    body = "${medication.pharmacokinetics}\n\nMetabolism: ${medication.metabolism}",
                    initiallyExpanded = false,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Switching & Discontinuation",
                    body = medication.switching,
                    initiallyExpanded = false,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Pregnancy & Breastfeeding (Ch 7)",
                    body = "Pregnancy:\n${medication.pregnancyGuidance}\n\nBreastfeeding:\n${medication.breastfeedingGuidance}",
                    initiallyExpanded = false,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Hepatic & Renal Impairment (Ch 8)",
                    body = "Hepatic Impairment:\n${medication.hepaticGuidance}\n\nRenal Impairment:\n${medication.renalGuidance}",
                    initiallyExpanded = false,
                )
            }
            item {
                DrugExpandableSection(
                    title = "Older Adults & Children/Adolescents (Ch 5 & Ch 6)",
                    body = "Older Adults:\n${medication.olderAdultsGuidance}\n\nChildren & Adolescents:\n${medication.paediatricGuidance}",
                    initiallyExpanded = false,
                )
            }

            // Linked Conditions / Protocols
            if (linkedConditions.isNotEmpty()) {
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
                                text = "Referenced in Maudsley Protocols (${linkedConditions.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            linkedConditions.forEach { cond ->
                                Surface(
                                    color = cs.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenCondition(cond.id) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = cond.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "Ch ${cond.chapterNumber} • p. ${cond.bookPageStart}",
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

            // Source Attribution Footer
            item {
                Surface(
                    color = cs.surfaceVariant.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Source Attribution (Maudsley 15th Edition, 2025)",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.primary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = medication.sourcePages,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Dosing figures verified against Maudsley 15e tables (EMA/FDA labelling as of Dec 2024–Jan 2025); special population guidance directly extracted from Chapters 5–8 & 11.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DoseRow(label: String, value: String, highlight: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) cs.primary else cs.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = cs.onSurface,
        )
    }
}

@Composable
private fun DrugExpandableSection(
    title: String,
    body: String,
    initiallyExpanded: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = cs.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    HorizontalDivider(color = cs.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    SelectionContainer {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                        )
                    }
                }
            }
        }
    }
}
