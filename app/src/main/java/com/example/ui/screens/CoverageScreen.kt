package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDataBundle
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.TopicStatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverageScreen(
    bundle: MaudsleyDataBundle,
    onBack: () -> Unit,
    onOpenTopic: (String) -> Unit,
) {
    val cov = bundle.coverage
    val clinical = LocalClinicalColors.current
    val approvedFraction = if (cov.totalItems > 0) cov.approvedCount.toFloat() / cov.totalItems else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Coverage Tracker", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("coverage_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Phase ${cov.phase} • ${cov.edition}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Generated dynamically from /data/tracker.json and /data/topics/*.json. Never hardcoded or estimated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { approvedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StatBox("Approved", cov.approvedCount, clinical.positive)
                            StatBox("Extracted", cov.extractedCount, MaterialTheme.colorScheme.tertiary)
                            StatBox("Needs Check", cov.needsCheckCount, clinical.caution)
                            StatBox("Todo", cov.todoCount, MaterialTheme.colorScheme.onSurfaceVariant)
                            StatBox("Skipped", cov.skippedCount, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (cov.exampleTopicCount > 0) {
                            Text(
                                text = "Note: ${cov.exampleTopicCount} Phase 0 EXAMPLE layout topic present (excluded from clinical coverage totals).",
                                style = MaterialTheme.typography.bodySmall,
                                color = clinical.caution,
                            )
                        }
                    }
                }
            }

            if (bundle.tracker.chapters.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "No chapters mapped yet (Phase 0)",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Once Phase 0 is approved, Phase 1 will read the Maudsley Table of Contents and populate /data/tracker.json with every chapter, topic work-queue item, book page range, PDF page range, and book-to-PDF page offset.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item { SectionHeaderLabel("Chapters (${bundle.tracker.chapters.size})") }
                items(bundle.tracker.chapters, key = { it.chapterNumber }) { chapter ->
                    val stats = cov.chapters.firstOrNull { it.chapterNumber == chapter.chapterNumber }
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
                                text = "Ch ${chapter.chapterNumber}: ${chapter.title}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (stats != null) {
                                Text(
                                    text = "Approved ${stats.approved} • Extracted ${stats.extracted} • Check ${stats.needsCheck} • Todo ${stats.todo} • Skipped ${stats.skipped}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            chapter.items.forEach { item ->
                                val existingTopic = bundle.topicsById[item.id]
                                val rowMod = if (existingTopic != null) {
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onOpenTopic(item.id) }
                                        .padding(vertical = 4.dp)
                                } else {
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                }
                                Row(
                                    modifier = rowMod,
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "Book p.${item.bookPages} • PDF p.${item.pdfPages}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TopicStatusBadge(status = existingTopic?.status ?: item.status)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatBox(label: String, value: Int, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
