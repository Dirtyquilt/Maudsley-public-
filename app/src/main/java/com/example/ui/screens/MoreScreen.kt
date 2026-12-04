package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDatabase
import com.example.data.UserPrefsState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.theme.ThemePreference

private val FONT_PRESETS = listOf(
    "Compact" to 0.90f,
    "Standard" to 1.00f,
    "Large" to 1.15f,
    "XL" to 1.30f,
)

@Composable
fun MoreScreen(
    db: MaudsleyDatabase,
    prefs: UserPrefsState,
    onSetTheme: (ThemePreference) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onExportAuditReport: ((String) -> Unit) -> Unit,
    onExportJsonBackup: ((Intent) -> Unit) -> Unit,
    onOpenCondition: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val clinical = LocalClinicalColors.current
    val context = LocalContext.current
    val audit = db.auditReport

    var showChapters by remember { mutableStateOf(true) }
    var showFlagged by remember { mutableStateOf(false) }
    var showGlossary by remember { mutableStateOf(false) }
    var abbrQuery by remember { mutableStateOf("") }

    val filteredAbbrs = remember(db.abbreviations, abbrQuery) {
        val q = abbrQuery.trim().lowercase()
        db.abbreviations.entries
            .filter { q.isEmpty() || it.key.lowercase().contains(q) || it.value.lowercase().contains(q) }
            .sortedBy { it.key.lowercase() }
            .take(40)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Settings, Audit & Tools",
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onBackground,
                )
                Text(
                    text = audit.edition,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        // 1. Reading Preferences (Light/Dark + Adjustable Font Size)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Reading Experience (Ward & Night Duty)",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            val label = when (pref) {
                                ThemePreference.SYSTEM -> "System"
                                ThemePreference.LIGHT -> "Light"
                                ThemePreference.DARK -> "Dark"
                            }
                            FilterChip(
                                selected = prefs.themePreference == pref,
                                onClick = { onSetTheme(pref) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}"),
                            )
                        }
                    }

                    Text(
                        text = "Clinical Text Size (${(prefs.fontScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FONT_PRESETS.forEach { (label, scale) ->
                            FilterChip(
                                selected = kotlin.math.abs(prefs.fontScale - scale) < 0.03f,
                                onClick = { onSetFontScale(scale) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("font_chip_${label.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        // 2. Complete Book Coverage & Quality Assurance Audit Report
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Complete coverage",
                            tint = clinical.positive,
                        )
                        Column {
                            Text(
                                text = "Complete Book Coverage & QA Audit",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "${audit.chaptersProcessed} of ${audit.totalChapters} Chapters Processed • ${audit.clinicalBookPages}",
                                style = MaterialTheme.typography.labelSmall,
                                color = clinical.positive,
                            )
                        }
                    }

                    // Key Audit Counters Grid
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuditMetricRow("Chapters Processed", "${audit.chaptersProcessed} / ${audit.totalChapters}")
                        AuditMetricRow("Conditions & Protocols Indexed", "${audit.conditionsIndexed}")
                        AuditMetricRow("Medications in Central Database", "${audit.medicationsIndexed}")
                        AuditMetricRow("Structured Protocol Sections", "${audit.protocolSectionsExtracted}")
                        AuditMetricRow("Monitoring Protocols Extracted", "${audit.monitoringProtocolsExtracted}")
                        AuditMetricRow("Prescribing Tables Extracted", "${audit.tablesExtracted}")
                        AuditMetricRow("Verified Source Excerpts", "${audit.verifiedSourceReferences}")
                        AuditMetricRow("Official Abbreviations Indexed", "${audit.abbreviationsIndexed}")
                        AuditMetricRow("Flagged PDF Figures / Matrices", "${audit.unresolvedOrFlaggedItems}")
                    }

                    Text(
                        text = audit.auditNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onExportAuditReport { text ->
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Maudsley 15e QA Audit Report")
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share QA Audit Report"))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_audit_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Share Audit")
                        }
                        Button(
                            onClick = {
                                onExportJsonBackup { intent ->
                                    context.startActivity(Intent.createChooser(intent, "Export Maudsley JSON Backup"))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_button"),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Export JSON")
                        }
                    }
                }
            }
        }

        // 3. Chapter-by-Chapter Coverage Tracker
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showChapters = !showChapters },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Chapter Coverage Tracker (${db.chapters.size}/15)",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                        )
                        Icon(
                            imageVector = if (showChapters) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle chapter tracker",
                        )
                    }
                    AnimatedVisibility(visible = showChapters) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            db.chapters.forEach { ch ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Ch ${ch.chapterNumber}: ${ch.title}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onSurface,
                                        )
                                        Text(
                                            text = "Book pp. ${ch.bookPageStart}–${ch.bookPageEnd} (PDF ${ch.pdfPageStart}–${ch.pdfPageEnd}) • ${ch.topicsExtracted}/${ch.topicsIdentified} topics • ${ch.tablesExtracted} tables",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        color = clinical.positiveContainer,
                                        shape = RoundedCornerShape(5.dp),
                                    ) {
                                        Text(
                                            text = ch.status.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = clinical.positive,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        // 4. Flagged Figures & Wide Tables Requiring Visual PDF Verification
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = clinical.cautionContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, clinical.caution.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFlagged = !showFlagged },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = clinical.caution,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Items Flagged for Visual PDF Verification (${audit.unresolvedOrFlaggedItems})",
                                style = MaterialTheme.typography.titleSmall,
                                color = clinical.caution,
                            )
                        }
                        Icon(
                            imageVector = if (showFlagged) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle flagged items",
                            tint = clinical.caution,
                        )
                    }
                    AnimatedVisibility(visible = showFlagged) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            audit.flaggedItemsList.forEach { flag ->
                                Surface(
                                    color = cs.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenCondition(flag.conditionId) },
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "Ch ${flag.chapterNumber} • ${flag.conditionTitle}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.primary,
                                        )
                                        Text(
                                            text = flag.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Searchable Official Abbreviations Glossary (226 terms from Maudsley 15e)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showGlossary = !showGlossary },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Translate, contentDescription = null, tint = cs.primary)
                            Text(
                                text = "Maudsley Abbreviations Glossary (${db.abbreviations.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                        }
                        Icon(
                            imageVector = if (showGlossary) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle glossary",
                        )
                    }
                    AnimatedVisibility(visible = showGlossary) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = abbrQuery,
                                onValueChange = { abbrQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Filter abbreviation (e.g. TRD, EPS, QTc)…") },
                                singleLine = true,
                            )
                            filteredAbbrs.forEach { (abbr, exp) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = abbr,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = cs.primary,
                                        modifier = Modifier.weight(0.28f),
                                    )
                                    Text(
                                        text = exp,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                        modifier = Modifier.weight(0.72f),
                                    )
                                }
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        // 6. Clinical Disclaimer
        item {
            Surface(
                color = cs.surfaceVariant.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Clinical Safety & Source Notice",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "${audit.edition} — ${audit.authors}. Designed as an offline rapid-access psychiatric prescribing reference. Always cross-check individual dosing, contraindications, and local formulary guidance (BNF/SPC) prior to prescribing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AuditMetricRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            color = cs.onSurface,
        )
    }
}
