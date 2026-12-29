package dev.seabat.cmp.pdfviewer.screen.viewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.PDFKit.PDFDocument
import platform.PDFKit.PDFView
import platform.PDFKit.kPDFDisplaySinglePageContinuous
import platform.UIKit.UIView

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PdfView(
    filePath: String,
    onLoadError: (PdfLoadError) -> Unit,
    modifier: Modifier
) {
    val document = remember(filePath) { loadDocument(filePath) }

    if (document == null) {
        LaunchedEffect(filePath) {
            onLoadError(PdfLoadError.UNREADABLE)
        }
        return
    }

    // パスワード付きの PDF は、PDFView が入力欄を表示する
    UIKitView<UIView>(
        factory = {
            val pdfView: PDFView? = PDFView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
            pdfView?.apply {
                autoScales = true
                displayMode = kPDFDisplaySinglePageContinuous
            } ?: UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        },
        update = { view ->
            (view as? PDFView)?.document = document
        },
        modifier = modifier
    )
}

/**
 * PDF を読み込む。ファイルがない・壊れているときは null を返す
 *
 * PDFDocument の初期化は壊れた PDF で nil を返し、Kotlin 側では例外になるため、ここで受け止める
 */
private fun loadDocument(filePath: String): PDFDocument? =
    runCatching {
        NSData.dataWithContentsOfFile(filePath)?.let { PDFDocument(data = it) }
    }.getOrNull()
