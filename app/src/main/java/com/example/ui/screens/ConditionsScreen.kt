package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDatabase
import com.example.ui.components.ConditionListCard

@Composable
fun ConditionsScreen(
    db: MaudsleyDatabase,
    selectedCategory: String?,
    bookmarkedIds: Set<String>,
    onSelectCategory: (String?) -> Unit,
    onOpenCondition: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var localFilter by remember { mutableStateOf("") }

    val categories = remember(db) { db.chapters.map { it.category }.distinct() }
    val filteredConditions = remember(db, selectedCategory, localFilter) {
        val q = localFilter.trim().lowercase()
        db.conditions.filter { c ->
            val catOk = selectedCategory == null || c.category == selectedCategory
            val qOk = q.isEmpty() ||
                c.title.lowercase().contains(q) ||
                c.chapterTitle.lowercase().contains(q) ||
                c.partTitle.lowercase().contains(q) ||
                c.searchTerms.any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Conditions & Protocols",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onBackground,
            )
            Text(
                text = "${filteredConditions.size} of ${db.conditions.size} Maudsley 15e protocols",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = localFilter,
                onValueChange = { localFilter = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("conditions_filter_input"),
                placeholder = { Text("Filter conditions, symptoms, or chapters…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Filter conditions") },
                trailingIcon = {
                    if (localFilter.isNotEmpty()) {
                        IconButton(onClick = { localFilter = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear filter")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surface,
                    unfocusedContainerColor = cs.surface,
                ),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All 15 Chapters") },
                )
            }
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                    label = { Text(cat) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filteredConditions, key = { it.id }) { cond ->
                ConditionListCard(
                    condition = cond,
                    isBookmarked = cond.id in bookmarkedIds,
                    onClick = { onOpenCondition(cond.id) },
                    onToggleBookmark = { onToggleBookmark(cond.id) },
                )
            }
        }
    }
}
