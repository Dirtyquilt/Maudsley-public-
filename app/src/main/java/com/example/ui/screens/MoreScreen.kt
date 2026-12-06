package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.LinkedPdfInfo
import com.example.data.MaudsleyDataBundle
import com.example.data.UserPrefsState
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@Composable
fun MoreScreen(
    bundle: MaudsleyDataBundle,
    prefs: UserPrefsState,
    linkedPdfInfo: LinkedPdfInfo,
    pdfLinkingInProgress: Boolean,
    pdfStatusMessage: String?,
    onRequestLinkPdf: () -> Unit,
    onUnlinkPdf: () -> Unit,
    onOpenPdfPage: (Int) -> Unit,
    onOpenCoverage: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onExportBackupFile: suspend () -> File,
    onExportBackupJsonText: suspend () -> String,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val clinical = LocalClinicalColors.current
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val expectedPages = bundle.tracker.expectedPdfPages
    val pageCountMismatch = linkedPdfInfo.isLinked && expectedPages > 0 && linkedPdfInfo.pageCount != expectedPages

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("More", style = MaterialTheme.typography.headlineMedium)
        }

        // 1. OPEN IN MY PDF (Source Verification)
        item { SectionHeaderLabel("Source Verification PDF") }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Link my Maudsley PDF", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (linkedPdfInfo.isLinked) {
                                    "${linkedPdfInfo.displayName} • ${linkedPdfInfo.pageCount} pages"
                                } else {
                                    "Not linked yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (linkedPdfInfo.isLinked) clinical.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = "Your PDF stays strictly in this device's private app storage. It is never uploaded, never bundled into the app, and never included in JSON data exports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (pageCountMismatch) {
                        Surface(
                            color = clinical.cautionContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, clinical.caution.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = clinical.caution, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Warning: Linked PDF has ${linkedPdfInfo.pageCount} pages, expected $expectedPages. Book-to-PDF page offset may be wrong.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    if (pdfLinkingInProgress) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Copying PDF locally to device storage…", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (!pdfStatusMessage.isNullOrBlank()) {
                        Text(
                            text = pdfStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onRequestLinkPdf,
                            enabled = !pdfLinkingInProgress,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("more_link_pdf_button"),
                        ) {
                            Text(if (linkedPdfInfo.isLinked) "Replace PDF" else "Pick PDF File")
                        }
                        if (linkedPdfInfo.isLinked) {
                            OutlinedButton(
                                onClick = { onOpenPdfPage(1) },
                                modifier = Modifier.testTag("more_test_pdf_viewer_button"),
                            ) {
                                Text("Open p.1")
                            }
                            OutlinedButton(
                                onClick = onUnlinkPdf,
                                modifier = Modifier.testTag("more_unlink_pdf_button"),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Unlink PDF", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 2. Coverage Screen entry
        item { SectionHeaderLabel("Verification & Coverage") }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenCoverage)
                    .testTag("more_coverage_row"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Coverage Tracker", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Approved ${bundle.coverage.approvedCount} • Extracted ${bundle.coverage.extractedCount} • Check ${bundle.coverage.needsCheckCount} • Todo ${bundle.coverage.todoCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 3. Export /data JSON backup
        item { SectionHeaderLabel("Data Backup") }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Export /data JSON Backup", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Exports tracker.json, index.json, all topics, and all drugs as one JSON file. Never includes your linked PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    runCatching { onExportBackupFile() }
                                        .onSuccess { file ->
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file,
                                            )
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, "Maudsley /data JSON Backup")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Export /data JSON Backup"))
                                            exportStatus = "Exported ${file.name} (${file.length()} bytes)"
                                        }
                                        .onFailure { err ->
                                            exportStatus = "Export failed: ${err.message}"
                                        }
                                }
                            },
                            modifier = Modifier.testTag("more_export_json_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching { onExportBackupJsonText() }
                                        .onSuccess { raw ->
                                            clipboard.setText(AnnotatedString(raw))
                                            exportStatus = "Copied /data JSON backup to clipboard (${raw.length} chars)"
                                        }
                                        .onFailure { err ->
                                            exportStatus = "Copy failed: ${err.message}"
                                        }
                                }
                            },
                            modifier = Modifier.testTag("more_copy_json_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Copy JSON")
                        }
                    }
                    if (!exportStatus.isNullOrBlank()) {
                        Text(
                            text = exportStatus.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // 4. Reading Settings
        item { SectionHeaderLabel("Reading Preferences") }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Appearance", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = prefs.themePreference == pref,
                                onClick = { onSetTheme(pref) },
                                label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Font size", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(prefs.fontScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = prefs.fontScale,
                        onValueChange = onSetFontScale,
                        valueRange = 0.85f..1.35f,
                        steps = 9,
                        modifier = Modifier.testTag("font_scale_slider"),
                    )
                }
            }
        }

        // 5. Clinical disclaimer
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.clinical_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
