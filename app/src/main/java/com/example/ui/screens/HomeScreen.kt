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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LinkedPdfInfo
import com.example.data.MaudsleyDataBundle
import com.example.data.UserPrefsState
import com.example.ui.SearchHit
import com.example.ui.SearchHitKind
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    bundle: MaudsleyDataBundle,
    prefs: UserPrefsState,
    linkedPdfInfo: LinkedPdfInfo,
    searchQuery: String,
    searchResults: List<SearchHit>,
    searchSuggestions: List<String>,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenCondition: (String) -> Unit,
    onOpenDrug: (String) -> Unit,
    onOpenConditionsTab: () -> Unit,
    onOpenMedicationsTab: () -> Unit,
    onOpenCoverage: () -> Unit,
    onRequestLinkPdf: () -> Unit,
) {
    val clinical = LocalClinicalColors.current
    val cov = bundle.coverage
    val exampleTopics = bundle.topics.filter { it.isExample }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Minimal clinical header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Phase ${cov.phase} • ${cov.edition}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(
                    text = if (linkedPdfInfo.isLinked) "PDF LINKED" else "NO PDF",
                    containerColor = if (linkedPdfInfo.isLinked) clinical.positiveContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (linkedPdfInfo.isLinked) clinical.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Prominent instant local search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search topics, conditions, drugs, synonyms…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("home_search_clear"),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(searchQuery) }),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input"),
            )
        }

        // As-you-type suggestions
        if (searchQuery.isNotBlank() && searchSuggestions.isNotEmpty()) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    searchSuggestions.forEach { suggestion ->
                        AssistChip(
                            onClick = { onSearchSubmit(suggestion) },
                            label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
            }
        }

        // Live search results
        if (searchQuery.isNotBlank()) {
            if (searchResults.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No matches for \"$searchQuery\". In Phase 0 only the EXAMPLE layout topic is present.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            } else {
                item {
                    SectionHeaderLabel("Search Results (${searchResults.size})")
                }
                items(searchResults, key = { "${it.kind}_${it.id}" }) { hit ->
                    SearchHitRow(
                        hit = hit,
                        onClick = {
                            onSearchSubmit(searchQuery)
                            when (hit.kind) {
                                SearchHitKind.TOPIC -> onOpenTopic(hit.id)
                                SearchHitKind.CONDITION -> onOpenCondition(hit.id)
                                SearchHitKind.DRUG -> onOpenDrug(hit.id)
                            }
                        },
                    )
                }
            }
        } else {
            // Search history chips
            if (prefs.searchHistory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionHeaderLabel("Recent Searches")
                            TextButton(onClick = onClearSearchHistory) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            prefs.searchHistory.take(8).forEach { q ->
                                AssistChip(
                                    onClick = { onSearchQueryChange(q) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text(q, style = MaterialTheme.typography.labelMedium) },
                                )
                            }
                        }
                    }
                }
            }

            // Phase 0 Example topic preview card (automatically disappears when example is removed in Phase 2)
            if (exampleTopics.isNotEmpty()) {
                item {
                    Surface(
                        color = clinical.cautionContainer,
                        border = BorderStroke(1.dp, clinical.caution.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenTopic(exampleTopics.first().id) }
                            .testTag("home_example_topic_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "PHASE ${cov.phase} — EXAMPLE LAYOUT (NOT MEDICAL CONTENT)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clinical.caution,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = exampleTopics.first().title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Tap to inspect the protocol layout, drug auto-linking, verify flags, and offline PDF viewer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open example topic",
                                tint = clinical.caution,
                            )
                        }
                    }
                }
            }

            // Quick browse actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickBrowseCard(
                        title = "Conditions",
                        subtitle = "${bundle.conditions.size} listed",
                        icon = Icons.Filled.MedicalServices,
                        onClick = onOpenConditionsTab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_browse_conditions"),
                    )
                    QuickBrowseCard(
                        title = "Medications",
                        subtitle = "${bundle.drugs.size} listed",
                        icon = Icons.Filled.Medication,
                        onClick = onOpenMedicationsTab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_browse_medications"),
                    )
                }
            }

            // Real data-driven Coverage indicator
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenCoverage)
                        .testTag("home_coverage_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Assessment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Verified Coverage Tracker",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open coverage screen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            CoverageCounterCell("Approved", cov.approvedCount)
                            CoverageCounterCell("Extracted", cov.extractedCount)
                            CoverageCounterCell("Check", cov.needsCheckCount)
                            CoverageCounterCell("Todo", cov.todoCount)
                        }
                    }
                }
            }

            // Prompt to link PDF if not yet linked
            if (!linkedPdfInfo.isLinked) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onRequestLinkPdf)
                            .testTag("home_link_pdf_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Link my Maudsley PDF (Source Verification)",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Stored only on this device. Enables one-tap 'Open p.XXX' source viewing offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Recently viewed
            val recentTopics = prefs.recentTopicIds.mapNotNull { bundle.topicsById[it] }
            val recentConditions = prefs.recentConditionIds.mapNotNull { bundle.conditionsById[it] }
            val recentDrugs = prefs.recentMedicationIds.mapNotNull { bundle.drugsById[it] }

            if (recentTopics.isNotEmpty() || recentConditions.isNotEmpty() || recentDrugs.isNotEmpty()) {
                item { SectionHeaderLabel("Recently Viewed") }
                items(recentTopics.take(4), key = { "rec_topic_${it.id}" }) { t ->
                    SimpleNavRow(
                        title = t.title,
                        subtitle = "Topic • ${t.status.replace('_', ' ')}",
                        onClick = { onOpenTopic(t.id) },
                    )
                }
                items(recentConditions.take(4), key = { "rec_cond_${it.id}" }) { c ->
                    SimpleNavRow(
                        title = c.name,
                        subtitle = "Condition • Ch ${c.chapter}",
                        onClick = { onOpenCondition(c.id) },
                    )
                }
                items(recentDrugs.take(4), key = { "rec_drug_${it.id}" }) { d ->
                    SimpleNavRow(
                        title = d.genericName,
                        subtitle = "Medication • ${d.drugClass}",
                        onClick = { onOpenDrug(d.id) },
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickBrowseCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CoverageCounterCell(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchHitRow(hit: SearchHit, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("search_hit_${hit.kind.name.lowercase()}_${hit.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(hit.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = hit.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusBadge(
                text = hit.badge,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun SimpleNavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
