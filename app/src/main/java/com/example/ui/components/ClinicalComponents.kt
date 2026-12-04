package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConditionEntry
import com.example.data.MedicationEntry
import com.example.data.PrescribingTable
import com.example.data.ProtocolSection
import com.example.data.SourceExcerpt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors

@Composable
fun ProtocolRoleBadge(role: String, modifier: Modifier = Modifier) {
    val clinical = LocalClinicalColors.current
    val cs = MaterialTheme.colorScheme
    val (label, bg, fg) = when (role.uppercase()) {
        "FIRST_LINE" -> Triple("FIRST-LINE", clinical.positiveContainer, clinical.positive)
        "ALGORITHM" -> Triple("ALGORITHM", cs.primaryContainer, cs.onPrimaryContainer)
        "SECOND_LINE" -> Triple("SECOND-LINE", cs.tertiaryContainer, cs.onTertiaryContainer)
        "RESISTANT" -> Triple("RESISTANT", clinical.resistantContainer, clinical.resistant)
        "DOSING" -> Triple("DOSING", cs.primaryContainer, cs.onPrimaryContainer)
        "SWITCHING" -> Triple("SWITCHING", clinical.cautionContainer, clinical.caution)
        "MAINTENANCE" -> Triple("MAINTENANCE", cs.secondaryContainer, cs.onSecondaryContainer)
        "MONITORING" -> Triple("MONITORING", cs.tertiaryContainer, cs.onTertiaryContainer)
        "ADVERSE_EFFECTS" -> Triple("ADVERSE EFFECTS", clinical.alertContainer, clinical.alert)
        "SPECIAL_POPULATIONS" -> Triple("SPECIAL POP.", clinical.cautionContainer, clinical.caution)
        "SAFETY" -> Triple("SAFETY", clinical.alertContainer, clinical.alert)
        else -> Triple("PROTOCOL", cs.surfaceVariant, cs.onSurfaceVariant)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun ClinicalWarningBanner(
    warnings: List<String>,
    modifier: Modifier = Modifier,
) {
    if (warnings.isEmpty()) return
    val clinical = LocalClinicalColors.current
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = clinical.alertContainer),
        border = BorderStroke(1.dp, clinical.alert.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Clinical safety warning",
                        tint = clinical.alert,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Clinical Safety Warnings (${warnings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = clinical.alert,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse warnings" else "Expand warnings",
                    tint = clinical.alert,
                )
            }
            AnimatedVisibility(visible = expanded) {
                SelectionContainer {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        warnings.forEach { warning ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = clinical.alert,
                                )
                                Text(
                                    text = warning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandableProtocolCard(
    section: ProtocolSection,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    ProtocolRoleBadge(role = section.role)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = section.heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse section" else "Expand section",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                ) {
                    HorizontalDivider(color = cs.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            section.bullets.forEach { bullet ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = "▪",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.primary,
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = section.attribution,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun PrescribingTableCard(
    table: PrescribingTable,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceVariant.copy(alpha = 0.65f))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TableChart,
                        contentDescription = "Prescribing table",
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "${table.tableId}  •  p. ${table.bookPage} (PDF p. ${table.pdfPage})",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                        )
                        Text(
                            text = table.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse table" else "Expand table",
                    tint = cs.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = expanded) {
                val hScroll = rememberScrollState()
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll)
                            .padding(12.dp),
                    ) {
                        // Table Headers
                        Row(
                            modifier = Modifier
                                .background(cs.primaryContainer.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            table.headers.forEachIndexed { idx, header ->
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer,
                                    modifier = Modifier.widthIn(min = if (idx == 0) 130.dp else 110.dp, max = 210.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        // Rows
                        table.rows.forEachIndexed { rIdx, row ->
                            val rowBg = if (rIdx % 2 == 1) cs.surfaceVariant.copy(alpha = 0.35f) else Color.Transparent
                            Row(
                                modifier = Modifier
                                    .background(rowBg, RoundedCornerShape(4.dp))
                                    .padding(vertical = 7.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                row.forEachIndexed { cIdx, cell ->
                                    val isNumeric = cell.any { it.isDigit() } && (cell.contains("mg") || cell.contains("mcg") || cell.contains("mmol") || cell.contains("mL"))
                                    Text(
                                        text = cell.ifBlank { "—" },
                                        style = if (isNumeric) {
                                            MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        } else if (cIdx == 0) {
                                            MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        } else {
                                            MaterialTheme.typography.bodySmall
                                        },
                                        color = cs.onSurface,
                                        modifier = Modifier.widthIn(min = if (cIdx == 0) 130.dp else 110.dp, max = 210.dp),
                                    )
                                }
                            }
                            if (rIdx < table.rows.lastIndex) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SourceVerificationDrawer(
    chapterNumber: Int,
    chapterTitle: String,
    subsectionTitle: String,
    bookPageStart: Int,
    bookPageEnd: Int,
    pdfPageStart: Int,
    pdfPageEnd: Int,
    excerpts: List<SourceExcerpt>,
    verificationFlags: List<String>,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val clinical = LocalClinicalColors.current
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("source_maudsley_drawer"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = "View in Maudsley source",
                        tint = cs.primary,
                    )
                    Column {
                        Text(
                            text = "View in Maudsley (15th Edition Source)",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.primary,
                        )
                        Text(
                            text = "Ch $chapterNumber: $chapterTitle • Book pp. $bookPageStart–$bookPageEnd (PDF pp. $pdfPageStart–$pdfPageEnd)",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Hide source text" else "Show source text",
                    tint = cs.primary,
                )
            }

            if (verificationFlags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = clinical.cautionContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Manual PDF verification note",
                                tint = clinical.caution,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "PDF Visual Verification Note",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = clinical.caution,
                            )
                        }
                        verificationFlags.forEach { flag ->
                            Text(
                                text = "• $flag",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                SelectionContainer {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Subsection: $subsectionTitle",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                        )
                        excerpts.forEach { ex ->
                            Surface(
                                color = cs.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Book p. ${ex.bookPage}  |  PDF p. ${ex.pdfPage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary,
                                        )
                                        Text(
                                            text = ex.attribution,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = ex.text,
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
}

@Composable
fun ConditionListCard(
    condition: ConditionEntry,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    matchReason: String? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("condition_card_${condition.id}")
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = cs.primaryContainer,
                        shape = RoundedCornerShape(5.dp),
                    ) {
                        Text(
                            text = "CH ${condition.chapterNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "pp. ${condition.bookPageStart}–${condition.bookPageEnd}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                    if (condition.tables.isNotEmpty()) {
                        Text(
                            text = "• ${condition.tables.size} tbl",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = condition.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = condition.quickSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!matchReason.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = matchReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                    )
                }
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("bookmark_condition_${condition.id}"),
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark protocol",
                    tint = if (isBookmarked) cs.primary else cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun MedicationListCard(
    medication: MedicationEntry,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    matchReason: String? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("medication_card_${medication.id}")
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(cs.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Medication,
                    contentDescription = null,
                    tint = cs.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medication.genericName,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                )
                Text(
                    text = medication.drugClass,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (medication.brandNames.isNotEmpty()) {
                    Text(
                        text = medication.brandNames.joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Usual: ${medication.usualDose}  •  Max: ${medication.maxDose}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!matchReason.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = matchReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.tertiary,
                    )
                }
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("bookmark_medication_${medication.id}"),
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove medication bookmark" else "Bookmark medication",
                    tint = if (isBookmarked) cs.primary else cs.onSurfaceVariant,
                )
            }
        }
    }
}
