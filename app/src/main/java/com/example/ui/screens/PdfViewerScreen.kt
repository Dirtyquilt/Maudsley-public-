package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LinkedPdfInfo
import com.example.ui.PdfViewerState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalClinicalColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    initialPdfPage: Int,
    bookToPdfOffset: Int,
    expectedPdfPages: Int,
    linkedPdfInfo: LinkedPdfInfo,
    viewerState: PdfViewerState,
    onLoadPage: (Int) -> Unit,
    onRequestLinkPdf: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(initialPdfPage, linkedPdfInfo.isLinked) {
        onLoadPage(initialPdfPage)
    }

    var scale by remember(viewerState.currentPage) { mutableFloatStateOf(1f) }
    var offset by remember(viewerState.currentPage) { mutableStateOf(Offset.Zero) }
    var goToPageInput by remember(viewerState.currentPage) { mutableStateOf(viewerState.currentPage.toString()) }

    val clinical = LocalClinicalColors.current
    val bookPageEstimate = if (bookToPdfOffset != 0) viewerState.currentPage - bookToPdfOffset else null
    val pageCountMismatch = linkedPdfInfo.isLinked &&
        expectedPdfPages > 0 &&
        linkedPdfInfo.pageCount != expectedPdfPages

    fun submitGoToPage() {
        val parsed = goToPageInput.trim().toIntOrNull()
        if (parsed != null && linkedPdfInfo.pageCount > 0) {
            onLoadPage(parsed.coerceIn(1, linkedPdfInfo.pageCount))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (linkedPdfInfo.isLinked) {
                                "PDF p.${viewerState.currentPage} / ${linkedPdfInfo.pageCount}"
                            } else {
                                "Source PDF Viewer"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                        )
                        if (bookPageEstimate != null && bookPageEstimate > 0) {
                            Text(
                                text = "Book p.$bookPageEstimate (offset ${if (bookToPdfOffset >= 0) "+$bookToPdfOffset" else "$bookToPdfOffset"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to topic")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scale = (scale - 0.5f).coerceIn(1f, 4f)
                            if (scale == 1f) offset = Offset.Zero
                        },
                        modifier = Modifier.testTag("pdf_zoom_out_button"),
                    ) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
                    }
                    IconButton(
                        onClick = { scale = (scale + 0.5f).coerceIn(1f, 4f) },
                        modifier = Modifier.testTag("pdf_zoom_in_button"),
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            if (linkedPdfInfo.isLinked && linkedPdfInfo.pageCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = { onLoadPage((viewerState.currentPage - 1).coerceAtLeast(1)) },
                            enabled = viewerState.currentPage > 1,
                            modifier = Modifier.testTag("pdf_prev_page_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Previous page")
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = goToPageInput,
                                onValueChange = { input ->
                                    if (input.length <= 5 && input.all { it.isDigit() }) {
                                        goToPageInput = input
                                    }
                                },
                                label = { Text("Go to PDF p.") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Go,
                                ),
                                keyboardActions = KeyboardActions(onGo = { submitGoToPage() }),
                                modifier = Modifier
                                    .width(124.dp)
                                    .testTag("pdf_goto_input"),
                            )
                            TextButton(
                                onClick = { submitGoToPage() },
                                modifier = Modifier.testTag("pdf_goto_button"),
                            ) {
                                Text("Go")
                            }
                        }

                        IconButton(
                            onClick = { onLoadPage((viewerState.currentPage + 1).coerceAtMost(linkedPdfInfo.pageCount)) },
                            enabled = viewerState.currentPage < linkedPdfInfo.pageCount,
                            modifier = Modifier.testTag("pdf_next_page_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next page")
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (pageCountMismatch) {
                Surface(
                    color = clinical.cautionContainer,
                    border = BorderStroke(1.dp, clinical.caution.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Page count mismatch",
                            tint = clinical.caution,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Linked PDF has ${linkedPdfInfo.pageCount} pages, expected $expectedPdfPages pages. Page offset may differ from tracker.json.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (!linkedPdfInfo.isLinked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "No Maudsley PDF linked yet",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Select your own copy of the Maudsley PDF once. It is stored strictly on this device and never uploaded or included in backups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onRequestLinkPdf,
                            modifier = Modifier.testTag("pdf_viewer_link_button"),
                        ) {
                            Text("Link my Maudsley PDF")
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clipToBounds()
                        .pointerInput(viewerState.currentPage) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                offset = if (newScale > 1f) offset + pan else Offset.Zero
                            }
                        }
                        .pointerInput(viewerState.currentPage) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.2f
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        viewerState.isLoading -> {
                            CircularProgressIndicator()
                        }
                        viewerState.error != null -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp),
                            ) {
                                Text(
                                    text = viewerState.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = { onLoadPage(viewerState.currentPage) }) {
                                    Text("Retry")
                                }
                            }
                        }
                        viewerState.bitmap != null -> {
                            Image(
                                bitmap = viewerState.bitmap.asImageBitmap(),
                                contentDescription = "PDF page ${viewerState.currentPage}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}
