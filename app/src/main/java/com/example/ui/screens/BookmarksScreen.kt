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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDataBundle
import com.example.data.UserPrefsState
import com.example.data.formatTopicTypeLabel
import com.example.ui.components.SectionHeaderLabel

@Composable
fun BookmarksScreen(
    bundle: MaudsleyDataBundle,
    prefs: UserPrefsState,
    onOpenTopic: (String) -> Unit,
    onOpenCondition: (String) -> Unit,
    onOpenDrug: (String) -> Unit,
    onToggleTopicBookmark: (String) -> Unit,
    onToggleConditionBookmark: (String) -> Unit,
    onToggleDrugBookmark: (String) -> Unit,
) {
    val savedTopics = prefs.bookmarkedTopicIds.mapNotNull { bundle.topicsById[it] }
    val savedConditions = prefs.bookmarkedConditionIds.mapNotNull { bundle.conditionsById[it] }
    val savedDrugs = prefs.bookmarkedMedicationIds.mapNotNull { bundle.drugsById[it] }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Bookmarks",
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        if (savedTopics.isEmpty() && savedConditions.isEmpty() && savedDrugs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No bookmarks saved yet. Tap the bookmark icon on any topic, condition, or medication for rapid bedside access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            if (savedTopics.isNotEmpty()) {
                item { SectionHeaderLabel("Topics (${savedTopics.size})") }
                items(savedTopics, key = { "bm_topic_${it.id}" }) { t ->
                    BookmarkItemRow(
                        title = t.title,
                        subtitle = "${formatTopicTypeLabel(t.type)} • ${t.status.replace('_', ' ')}",
                        onClick = { onOpenTopic(t.id) },
                        onRemove = { onToggleTopicBookmark(t.id) },
                    )
                }
            }

            if (savedConditions.isNotEmpty()) {
                item { SectionHeaderLabel("Conditions (${savedConditions.size})") }
                items(savedConditions, key = { "bm_cond_${it.id}" }) { c ->
                    BookmarkItemRow(
                        title = c.name,
                        subtitle = "Chapter ${c.chapter}: ${c.chapterTitle.ifBlank { c.category }}",
                        onClick = { onOpenCondition(c.id) },
                        onRemove = { onToggleConditionBookmark(c.id) },
                    )
                }
            }

            if (savedDrugs.isNotEmpty()) {
                item { SectionHeaderLabel("Medications (${savedDrugs.size})") }
                items(savedDrugs, key = { "bm_drug_${it.id}" }) { d ->
                    BookmarkItemRow(
                        title = d.genericName,
                        subtitle = d.drugClass,
                        onClick = { onOpenDrug(d.id) },
                        onRemove = { onToggleDrugBookmark(d.id) },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun BookmarkItemRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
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
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = "Remove bookmark",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
