package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LinkedPdfInfo(
    val isLinked: Boolean = false,
    val displayName: String = "",
    val pageCount: Int = 0,
    val fileSizeBytes: Long = 0L,
)

/**
 * Stores the user's own Maudsley PDF strictly in device-local app-private storage (filesDir).
 * Never uploads it, never bundles it, never includes it in JSON exports.
 */
class LinkedPdfManager(private val context: Context) {

    private val localPdfFile: File
        get() = File(context.filesDir, "maudsley_linked_source.pdf")

    suspend fun linkPdfFromUri(uri: Uri): Result<LinkedPdfInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(uri) ?: "Linked PDF"
            val tempFile = File(context.filesDir, "maudsley_linked_source.tmp.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected PDF file.")

            val pageCount = countPages(tempFile)
            if (pageCount <= 0) {
                tempFile.delete()
                error("Selected file is not a valid readable PDF.")
            }

            if (localPdfFile.exists()) localPdfFile.delete()
            if (!tempFile.renameTo(localPdfFile)) {
                tempFile.copyTo(localPdfFile, overwrite = true)
                tempFile.delete()
            }

            LinkedPdfInfo(
                isLinked = true,
                displayName = displayName,
                pageCount = pageCount,
                fileSizeBytes = localPdfFile.length(),
            )
        }
    }

    suspend fun unlinkPdf(): Unit = withContext(Dispatchers.IO) {
        if (localPdfFile.exists()) {
            localPdfFile.delete()
        }
    }

    fun hasLocalPdfFile(): Boolean = localPdfFile.exists() && localPdfFile.length() > 0L

    suspend fun readCurrentPageCount(): Int = withContext(Dispatchers.IO) {
        if (!hasLocalPdfFile()) return@withContext 0
        runCatching { countPages(localPdfFile) }.getOrDefault(0)
    }

    suspend fun renderPageBitmap(
        oneBasedPage: Int,
        targetWidthPx: Int = 1440,
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasLocalPdfFile()) error("No PDF linked on this device.")
            ParcelFileDescriptor.open(localPdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val pageIndex = (oneBasedPage - 1).coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                    renderer.openPage(pageIndex).use { page ->
                        val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                        val width = targetWidthPx.coerceIn(720, 2200)
                        val height = (width * aspect).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }
    }

    private fun countPages(file: File): Int {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                return renderer.pageCount
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }.getOrNull()
}
