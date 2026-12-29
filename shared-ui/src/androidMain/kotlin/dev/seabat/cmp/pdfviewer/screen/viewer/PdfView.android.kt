package dev.seabat.cmp.pdfviewer.screen.viewer

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File

@Composable
actual fun PdfView(
    filePath: String,
    onLoadError: (PdfLoadError) -> Unit,
    modifier: Modifier
) {
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }

    DisposableEffect(filePath) {
        val bitmaps =
            try {
                renderPages(File(filePath))
            } catch (_: SecurityException) {
                // PdfRenderer は、開くのにパスワードが必要な PDF で SecurityException を投げる
                onLoadError(PdfLoadError.PASSWORD_REQUIRED)
                emptyList()
            } catch (_: Exception) {
                // 壊れた PDF や空のファイルでは IOException などを投げる
                onLoadError(PdfLoadError.UNREADABLE)
                emptyList()
            }
        pages = bitmaps
        onDispose {
            bitmaps.forEach { it.recycle() }
        }
    }

    LazyColumn(modifier = modifier) {
        itemsIndexed(pages) { _, bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth
            )
        }
    }
}

/** 全ページを画像にする。開けない PDF では例外を投げる */
private fun renderPages(file: File): List<Bitmap> =
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { renderer ->
            (0 until renderer.pageCount).map { index ->
                renderer.openPage(index).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    // 背景色を持たない PDF は画面の灰色が透けるため、先に白で塗る
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    }
