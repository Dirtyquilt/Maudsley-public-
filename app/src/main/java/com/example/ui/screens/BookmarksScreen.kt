package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.MaudsleyDatabase
import com.example.data.UserPrefsState
import com.example.ui.components.ConditionListCard
import com.example.ui.components.MedicationListCard

@Composable
fun BookmarksScreen(
    db: MaudsleyDatabase,
    prefs: UserPrefsState,
    onOpenCondition: (String) -> Unit,
    onOpenMedication: (String) -> Unit,
    onToggleConditionBookmark: (String) -> Unit,
    onToggleMedicationBookmark: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var tab by remember { mutableIntStateOf(0) } // 0 = Protocols, 1 = Medications

    val savedConditions = remember(db, prefs.bookmarkedConditionIds) {
        db.conditions.filter { it.id in prefs.bookmarkedConditionIds }
    }
    val savedMedications = remember(db, prefs.bookmarkedMedicationIds) {
        db.medications.filter { it.id in prefs.bookmarkedMedicationIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = "Saved Bookmarks",
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onBackground,
        )
        Text(
            text = "Pin high-frequency ward protocols & dosing monographs for instant offline recall",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = tab == 0,
                onClick = { tab = 0 },
                label = { Text("Protocols (${savedConditions.size})") },
            )
            FilterChip(
                selected = tab == 1,
                onClick = { tab = 1 },
                label = { Text("Medications (${savedMedications.size})") },
            )
        }

        Spacer(Modifier.height(10.dp))

        if (tab == 0) {
            if (savedConditions.isEmpty()) {
                EmptyBookmarkCard(
                    title = "No bookmarked protocols yet",
                    subtitle = "Tap the bookmark icon on any Maudsley condition or treatment algorithm to keep it pinned here.",
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(savedConditions, key = { it.id }) { cond ->
                        ConditionListCard(
                            condition = cond,
                            isBookmarked = true,
                            onClick = { onOpenCondition(cond.id) },
                            onToggleBookmark = { onToggleConditionBookmark(cond.id) },
                        )
                    }
                }
            }
        } else {
            if (savedMedications.isEmpty()) {
                EmptyBookmarkCard(
                    title = "No bookmarked medications yet",
                    subtitle = "Tap the bookmark icon on any drug monograph (e.g. Clozapine, Lithium, Valproate) for one-tap dosing access.",
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(savedMedications, key = { it.id }) { med ->
                        MedicationListCard(
                            medication = med,
                            isBookmarked = true,
                            onClick = { onOpenMedication(med.id) },
                            onToggleBookmark = { onToggleMedicationBookmark(med.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBookmarkCard(title: String, subtitle: String) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.BookmarkBorder,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
