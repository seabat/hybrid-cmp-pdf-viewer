package dev.seabat.cmp.pdfviewer.screen.viewer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * PDF を表示する
 *
 * @param onLoadError PDF を開けなかったときに理由を通知するコールバック（アプリを落とさずに呼び出し元で知らせるため）
 */
@Composable
expect fun PdfView(
    filePath: String,
    onLoadError: (PdfLoadError) -> Unit,
    modifier: Modifier = Modifier
)
