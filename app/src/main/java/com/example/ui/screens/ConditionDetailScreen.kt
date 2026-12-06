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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ConditionIndexItem
import com.example.data.ConditionSectionOrder
import com.example.data.MaudsleyDataBundle
import com.example.data.TopicRecord
import com.example.data.formatTopicTypeLabel
import com.example.data.parsePageRanges
import com.example.ui.components.ExampleWarningBanner
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.SourcePdfButtonsRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.TappableDrugChip
import com.example.ui.components.TopicStatusBadge
import com.example.ui.theme.LocalClinicalColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConditionDetailScreen(
    condition: ConditionIndexItem,
    bundle: MaudsleyDataBundle,
    isBookmarked: Boolean,
    isPdfLinked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenDrug: (String) -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
    onRecordViewed: () -> Unit,
) {
    LaunchedEffect(condition.id) { onRecordViewed() }

    val linkedTopics = remember(condition, bundle) { bundle.topicsForCondition(condition) }
    val groupedTopics = remember(linkedTopics) {
        val map = linkedTopics.groupBy { ConditionSectionOrder.resolveGroupKey(it) }
        ConditionSectionOrder.ORDERED_GROUPS.mapNotNull { (key, title) ->
            val items = map[key].orEmpty()
            if (items.isEmpty()) null else title to items
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = condition.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("condition_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("condition_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark condition",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
            if (condition.isExample) {
                item { ExampleWarningBanner() }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = condition.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Chapter ${condition.chapter}: ${condition.chapterTitle.ifBlank { condition.category }} • ${linkedTopics.size} topic${if (linkedTopics.size == 1) "" else "s"} extracted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (groupedTopics.isEmpty()) {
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
                                text = "0 topics extracted",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Protocols for this condition will appear automatically as soon as their topic JSON files are extracted and approved in Phase 2+.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                groupedTopics.forEach { (sectionTitle, topicsInSection) ->
                    item(key = "header_$sectionTitle") {
                        SectionHeaderLabel(sectionTitle)
                    }
                    topicsInSection.forEach { topic ->
                        item(key = "topic_${topic.id}") {
                            ConditionTopicPreviewCard(
                                topic = topic,
                                bundle = bundle,
                                isPdfLinked = isPdfLinked,
                                onOpenTopic = { onOpenTopic(topic.id) },
                                onOpenDrug = onOpenDrug,
                                onOpenPdfPage = onOpenPdfPage,
                                onRequestLinkPdf = onRequestLinkPdf,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionTopicPreviewCard(
    topic: TopicRecord,
    bundle: MaudsleyDataBundle,
    isPdfLinked: Boolean,
    onOpenTopic: () -> Unit,
    onOpenDrug: (String) -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
) {
    val clinical = LocalClinicalColors.current
    val pageRefs = remember(topic, bundle.tracker.bookToPdfOffset) {
        topic.source.parsePageRanges(bundle.tracker.bookToPdfOffset)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenTopic)
            .testTag("condition_topic_card_${topic.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusBadge(
                            text = formatTopicTypeLabel(topic.type),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        TopicStatusBadge(status = topic.status, isExample = topic.isExample)
                        if (topic.verifyFlags.isNotEmpty()) {
                            Surface(
                                color = clinical.cautionContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = null,
                                        tint = clinical.caution,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "${topic.verifyFlags.size} FLAG",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clinical.caution,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open topic",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Bedside first-line drug quick summary with tappable drug links
            if (topic.firstLine.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    topic.firstLine.take(3).forEach { opt ->
                        val drugId = bundle.resolveDrugId(opt.drugId.ifBlank { opt.drug })
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (drugId != null) {
                                TappableDrugChip(label = opt.drug, onClick = { onOpenDrug(drugId) })
                            } else {
                                Text(
                                    text = opt.drug,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (opt.startDose.isNotBlank()) DoseMiniPill("Start", opt.startDose)
                                if (opt.usualDose.isNotBlank()) DoseMiniPill("Usual", opt.usualDose)
                                if (opt.maxDose.isNotBlank()) DoseMiniPill("Max", opt.maxDose)
                            }
                        }
                    }
                }
            } else if (topic.steps.isNotEmpty()) {
                Text(
                    text = "1. ${topic.steps.first().action}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }

            if (pageRefs.isNotEmpty()) {
                SourcePdfButtonsRow(
                    pageRefs = pageRefs,
                    isPdfLinked = isPdfLinked,
                    onOpenPdfPage = onOpenPdfPage,
                    onRequestLinkPdf = onRequestLinkPdf,
                )
            }
        }
    }
}
