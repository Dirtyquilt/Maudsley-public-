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
import com.example.data.MedicationEntry
import com.example.ui.components.MedicationListCard

private val DRUG_CLASS_FILTERS = listOf(
    "All",
    "Antipsychotics (SGA)",
    "Antipsychotics (FGA)",
    "Mood Stabilisers",
    "SSRIs",
    "SNRIs & Atypical",
    "TCAs & MAOIs",
    "Anxiolytics & Sleep",
    "ADHD",
    "Dementia & EPS",
    "Addictions",
)

private fun matchesDrugClassFilter(med: MedicationEntry, filter: String): Boolean {
    if (filter == "All") return true
    val c = med.drugClass.lowercase()
    return when (filter) {
        "Antipsychotics (SGA)" -> c.contains("second-generation") || c.contains("muscarinic") || c.contains("5-ht2a inverse") || c.contains("substituted benzamide")
        "Antipsychotics (FGA)" -> c.contains("first-generation")
        "Mood Stabilisers" -> c.contains("mood stabiliser")
        "SSRIs" -> c.contains("ssri")
        "SNRIs & Atypical" -> c.contains("snri") || c.contains("nassa") || c.contains("ndri") || c.contains("multimodal") || c.contains("melatonin mt") || c.contains("sari") || c.contains("nmda") || c.contains("selective noradrenaline") || c.contains("5-ht1a receptor")
        "TCAs & MAOIs" -> c.contains("tricyclic") || c.contains("maoi") || c.contains("mao-a")
        "Anxiolytics & Sleep" -> c.contains("benzodiazepine") || c.contains("z-drug") || c.contains("gabapentinoid") || c.contains("anxiolytic") || c.contains("antihistamine") || c.contains("melatonin receptor")
        "ADHD" -> c.contains("stimulant") || c.contains("adhd") || c.contains("alpha-2a")
        "Dementia & EPS" -> c.contains("cholinesterase") || c.contains("memantine") || c.contains("anticholinergic") || c.contains("beta-blocker") || c.contains("vmat-2") || med.id == "memantine"
        "Addictions" -> c.contains("alcohol") || c.contains("opioid") || c.contains("nicotinic")
        else -> true
    }
}

@Composable
fun MedicationsScreen(
    db: MaudsleyDatabase,
    selectedFilter: String,
    bookmarkedIds: Set<String>,
    onSelectFilter: (String) -> Unit,
    onOpenMedication: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var localQuery by remember { mutableStateOf("") }

    val filteredMeds = remember(db, selectedFilter, localQuery) {
        val q = localQuery.trim().lowercase()
        db.medications
            .filter { med ->
                val clsOk = matchesDrugClassFilter(med, selectedFilter)
                val qOk = q.isEmpty() ||
                    med.genericName.lowercase().contains(q) ||
                    med.drugClass.lowercase().contains(q) ||
                    med.brandNames.any { it.lowercase().contains(q) } ||
                    med.indications.lowercase().contains(q)
                clsOk && qOk
            }
            .sortedBy { it.genericName }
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
                text = "Medication Database",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onBackground,
            )
            Text(
                text = "${filteredMeds.size} of ${db.medications.size} psychotropic monographs (Maudsley 15e)",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = localQuery,
                onValueChange = { localQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("medications_filter_input"),
                placeholder = { Text("Search generic name, brand name, or class…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search medications") },
                trailingIcon = {
                    if (localQuery.isNotEmpty()) {
                        IconButton(onClick = { localQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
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
            items(DRUG_CLASS_FILTERS) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filteredMeds, key = { it.id }) { med ->
                MedicationListCard(
                    medication = med,
                    isBookmarked = med.id in bookmarkedIds,
                    onClick = { onOpenMedication(med.id) },
                    onToggleBookmark = { onToggleBookmark(med.id) },
                )
            }
        }
    }
}
