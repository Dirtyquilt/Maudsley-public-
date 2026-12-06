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
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalClinicalColors

@Composable
fun ConditionsScreen(
    bundle: MaudsleyDataBundle,
    selectedChapter: Int?,
    bookmarkedIds: Set<String>,
    onSelectChapter: (Int?) -> Unit,
    onOpenCondition: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
) {
    var filterQuery by rememberSaveable { mutableStateOf("") }
    val clinical = LocalClinicalColors.current

    val chapters = remember(bundle.conditions) {
        bundle.conditions
            .map { it.chapter to it.chapterTitle.ifBlank { it.category } }
            .distinctBy { it.first }
            .sortedBy { it.first }
    }

    val filtered = remember(bundle.conditions, selectedChapter, filterQuery) {
        val q = filterQuery.trim().lowercase()
        bundle.conditions.filter { cond ->
            val chapterMatch = selectedChapter == null || cond.chapter == selectedChapter
            val queryMatch = q.isEmpty() ||
                cond.name.lowercase().contains(q) ||
                cond.category.lowercase().contains(q) ||
                cond.synonyms.any { it.lowercase().contains(q) }
            chapterMatch && queryMatch
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { "Chapter ${it.chapter}: ${it.chapterTitle.ifBlank { it.category }}" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Conditions",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Grouped by Maudsley chapter / diagnostic group",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter conditions or abbreviations…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (filterQuery.isNotEmpty()) {
                        IconButton(onClick = { filterQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("conditions_filter_input"),
            )
        }

        if (chapters.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedChapter == null,
                            onClick = { onSelectChapter(null) },
                            label = { Text("All") },
                        )
                    }
                    items(chapters, key = { it.first }) { (chNum, chTitle) ->
                        FilterChip(
                            selected = selectedChapter == chNum,
                            onClick = { onSelectChapter(chNum) },
                            label = { Text("Ch $chNum: $chTitle") },
                        )
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No matching conditions. Full condition index is populated in Phase 1 from the Maudsley Table of Contents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            grouped.forEach { (groupHeader, itemsInGroup) ->
                item(key = "grp_$groupHeader") {
                    SectionHeaderLabel(groupHeader)
                }
                items(itemsInGroup, key = { it.id }) { cond ->
                    val topicCount = bundle.topicsForCondition(cond).size
                    val isBookmarked = cond.id in bookmarkedIds
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenCondition(cond.id) }
                            .testTag("condition_row_${cond.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(cond.name, style = MaterialTheme.typography.titleSmall)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "$topicCount topic${if (topicCount == 1) "" else "s"} extracted",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (topicCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (cond.isExample) {
                                        StatusBadge(
                                            text = "EXAMPLE",
                                            containerColor = clinical.cautionContainer,
                                            contentColor = clinical.caution,
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { onToggleBookmark(cond.id) }) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark condition",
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
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
