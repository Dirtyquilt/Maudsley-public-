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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDataBundle
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalClinicalColors

@Composable
fun MedicationsScreen(
    bundle: MaudsleyDataBundle,
    selectedClassFilter: String,
    bookmarkedIds: Set<String>,
    onSelectClassFilter: (String) -> Unit,
    onOpenDrug: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val clinical = LocalClinicalColors.current

    val classes = remember(bundle.drugs) {
        listOf("All") + bundle.drugs.map { it.drugClass }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(bundle.drugs, selectedClassFilter, query) {
        val q = query.trim().lowercase()
        bundle.drugs.filter { drug ->
            val classOk = selectedClassFilter == "All" || drug.drugClass.equals(selectedClassFilter, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                drug.genericName.lowercase().contains(q) ||
                drug.drugClass.lowercase().contains(q) ||
                drug.brands.any { it.lowercase().contains(q) } ||
                drug.synonyms.any { it.lowercase().contains(q) }
            classOk && queryOk
        }.sortedBy { it.genericName.lowercase() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Medications",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "A–Z index • Each drug page auto-assembles from linked topics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search generic name, brand, class…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("medications_search_input"),
            )
        }

        if (classes.size > 2) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classes, key = { it }) { cls ->
                        FilterChip(
                            selected = selectedClassFilter == cls,
                            onClick = { onSelectClassFilter(cls) },
                            label = { Text(cls) },
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No matching medications. Full drug list is populated in Phase 1 from Maudsley drug tables and index.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { drug ->
                val topicCount = bundle.topicsForDrug(drug).size
                val isBookmarked = drug.id in bookmarkedIds
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenDrug(drug.id) }
                        .testTag("medication_row_${drug.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(drug.genericName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = buildString {
                                    append(drug.drugClass.ifBlank { "Unclassified" })
                                    if (drug.brands.isNotEmpty()) append(" • ${drug.brands.joinToString(", ")}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$topicCount topic${if (topicCount == 1) "" else "s"} extracted",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (topicCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (drug.isExample) {
                                    StatusBadge(
                                        text = "EXAMPLE",
                                        containerColor = clinical.cautionContainer,
                                        contentColor = clinical.caution,
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { onToggleBookmark(drug.id) }) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark medication",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
