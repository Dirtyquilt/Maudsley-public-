package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDatabase
import com.example.data.SearchResultItem
import com.example.data.UserPrefsState
import com.example.ui.components.ConditionListCard
import com.example.ui.components.MedicationListCard
import com.example.ui.theme.LocalClinicalColors

private val QUICK_CLINICAL_SEARCHES = listOf(
    "Schizophrenia",
    "TRD",
    "Clozapine",
    "Lithium monitoring",
    "Rapid tranquillisation",
    "QT prolongation",
    "Valproate in pregnancy",
    "Switching antidepressants",
    "Akathisia",
    "Serotonin syndrome",
    "EPS",
    "ADHD",
)

@Composable
fun HomeScreen(
    db: MaudsleyDatabase,
    prefs: UserPrefsState,
    searchQuery: String,
    searchResults: List<SearchResultItem>,
    searchSuggestions: List<String>,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenCondition: (String) -> Unit,
    onOpenMedication: (String) -> Unit,
    onToggleConditionBookmark: (String) -> Unit,
    onToggleMedicationBookmark: (String) -> Unit,
    onBrowseCategory: (String) -> Unit,
    onOpenMedicationsTab: () -> Unit,
    onOpenCoverageTab: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val clinical = LocalClinicalColors.current
    val focusManager = LocalFocusManager.current

    val recentConditions = prefs.recentConditionIds.mapNotNull { id -> db.conditions.find { it.id == id } }.take(6)
    val recentMedications = prefs.recentMedicationIds.mapNotNull { id -> db.medications.find { it.id == id } }.take(6)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Clinical Header Band
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MAUDSLEY 15e",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                        )
                        Text(
                            text = "Prescribing Reference",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground,
                        )
                    }
                    Surface(
                        color = clinical.positiveContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .testTag("coverage_badge_button")
                            .clickable { onOpenCoverageTab() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Book coverage status",
                                tint = clinical.positive,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${db.auditReport.chaptersProcessed}/${db.auditReport.totalChapters} Ch • Offline",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = clinical.positive,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Prominent Instant Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar"),
                    placeholder = {
                        Text(
                            text = "Search disorders, drugs, TRD, EPS, QTc, lithium…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search Maudsley",
                            tint = cs.primary,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surface,
                        unfocusedContainerColor = cs.surface,
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSearchSubmit(searchQuery)
                            focusManager.clearFocus()
                        }
                    ),
                )
            }
        }

        // Active Search Mode: Live Autocomplete Suggestions + Ranked Results
        if (searchQuery.isNotBlank()) {
            if (searchSuggestions.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(searchSuggestions) { suggestion ->
                            val cleanTarget = suggestion.substringBefore(" (")
                            SuggestionChip(
                                onClick = { onSearchSubmit(cleanTarget) },
                                label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${searchResults.size} ranked clinical matches for \"$searchQuery\"",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                )
            }

            if (searchResults.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "No direct matches found",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "Try generic drug names, UK/US brands, or clinical abbreviations (TRD, EPS, NMS, QTc, BPSD).",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(searchResults, key = { item ->
                    when (item) {
                        is SearchResultItem.ConditionMatch -> "c_${item.condition.id}"
                        is SearchResultItem.MedicationMatch -> "m_${item.medication.id}"
                        is SearchResultItem.AbbreviationMatch -> "a_${item.abbr}"
                    }
                }) { result ->
                    when (result) {
                        is SearchResultItem.AbbreviationMatch -> {
                            Surface(
                                color = cs.tertiaryContainer.copy(alpha = 0.7f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSearchSubmit(result.expansion) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Translate,
                                        contentDescription = "Abbreviation",
                                        tint = cs.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "${result.abbr} = ${result.expansion}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cs.onTertiaryContainer,
                                        )
                                        Text(
                                            text = "Maudsley 15e Abbreviation • Tap to search full term",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onTertiaryContainer.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                            }
                        }

                        is SearchResultItem.MedicationMatch -> {
                            MedicationListCard(
                                medication = result.medication,
                                isBookmarked = result.medication.id in prefs.bookmarkedMedicationIds,
                                onClick = {
                                    onSearchSubmit(searchQuery)
                                    onOpenMedication(result.medication.id)
                                },
                                onToggleBookmark = { onToggleMedicationBookmark(result.medication.id) },
                                matchReason = result.matchReason,
                            )
                        }

                        is SearchResultItem.ConditionMatch -> {
                            ConditionListCard(
                                condition = result.condition,
                                isBookmarked = result.condition.id in prefs.bookmarkedConditionIds,
                                onClick = {
                                    onSearchSubmit(searchQuery)
                                    onOpenCondition(result.condition.id)
                                },
                                onToggleBookmark = { onToggleConditionBookmark(result.condition.id) },
                                matchReason = result.matchReason,
                            )
                        }
                    }
                }
            }
        } else {
            // Default Home Dashboard (Bedside Rapid Access)
            // 1. Quick Clinical Queries
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Bedside Lookups",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QUICK_CLINICAL_SEARCHES) { q ->
                            AssistChip(
                                onClick = { onSearchSubmit(q) },
                                label = { Text(q, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                }
            }

            // 2. Persistent Search History (if any)
            if (prefs.searchHistory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurfaceVariant,
                            )
                            TextButton(onClick = onClearSearchHistory) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(prefs.searchHistory.take(8)) { hist ->
                                AssistChip(
                                    onClick = { onSearchSubmit(hist) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(hist, style = MaterialTheme.typography.labelMedium) },
                                )
                            }
                        }
                    }
                }
            }

            // 3. Recently Viewed Conditions
            if (recentConditions.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Recently Viewed Protocols",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentConditions, key = { it.id }) { cond ->
                                Card(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .clickable { onOpenCondition(cond.id) },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = cs.surface),
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "CH ${cond.chapterNumber} • pp. ${cond.bookPageStart}–${cond.bookPageEnd}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = cond.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cs.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Recently Viewed Medications
            if (recentMedications.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Recently Viewed Medications",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentMedications, key = { it.id }) { med ->
                                Card(
                                    modifier = Modifier
                                        .width(185.dp)
                                        .clickable { onOpenMedication(med.id) },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = cs.surface),
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = med.genericName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = med.drugClass,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Max: ${med.maxDose}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Coverage & Quick Jump Cards
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMedicationsTab() },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = cs.primary),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(cs.primary, cs.primary.copy(alpha = 0.82f))
                                )
                            )
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CENTRAL MEDICATION DATABASE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimary.copy(alpha = 0.82f),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${db.medications.size} Psychotropic Monographs",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = cs.onPrimary,
                                )
                                Text(
                                    text = "Doses, titration, TDM ranges, CYP interactions, pregnancy, renal & hepatic rules",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onPrimary.copy(alpha = 0.88f),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Outlined.Medication,
                                contentDescription = "Open Medication Database",
                                tint = cs.onPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }

            // 6. Browse All 15 Chapters by Clinical Domain
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Browse All 15 Maudsley Chapters",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "${db.conditions.size} protocols",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                    )
                }
            }

            items(db.chapters.chunked(2)) { rowChapters ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowChapters.forEach { ch ->
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chapter_card_${ch.chapterNumber}")
                                .clickable { onBrowseCategory(ch.category) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = cs.surface),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "CH ${ch.chapterNumber}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.primary,
                                    )
                                    Text(
                                        text = "${ch.topicsExtracted} topics",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = ch.category,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "pp. ${ch.bookPageStart}–${ch.bookPageEnd}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (rowChapters.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Bottom Book Coverage Summary Footer
            item {
                Surface(
                    color = cs.surfaceVariant.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCoverageTab() },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = "Book coverage audit",
                            tint = cs.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Complete 15th Edition Coverage (${db.auditReport.chaptersProcessed}/${db.auditReport.totalChapters} Chapters)",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "${db.auditReport.conditionsIndexed} protocols • ${db.auditReport.tablesExtracted} tables • ${db.auditReport.verifiedSourceReferences} verified source excerpts • Tap for QA Audit",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
