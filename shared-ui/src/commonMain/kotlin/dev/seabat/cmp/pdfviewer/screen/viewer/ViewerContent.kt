package dev.seabat.cmp.pdfviewer.screen.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seabat.cmp.pdfviewer.di.initComposePreviewKoin
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.Res
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.viewer_error_password_required
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.viewer_error_unreadable
import dev.seabat.cmp.pdfviewer.theme.AppColors
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.mp.KoinPlatform

/**
 * ビューアページのコンテンツ (iOS と Android で共通)
 * fileName をキーに ViewerViewModel が filePath を解決し PdfView でレンダリングする
 */
@Composable
fun ViewerContent(
    fileName: String,
    modifier: Modifier = Modifier
) {
    val viewModel: ViewerViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(fileName) {
        viewModel.loadPdf(fileName)
    }

    Box(
        modifier =
            modifier
                .background(AppColors.contentContainer.toComposeColor())
                .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is ViewerUiState.Loading -> CircularProgressIndicator()
            is ViewerUiState.Success ->
                PdfView(
                    filePath = state.filePath,
                    onLoadError = viewModel::onPdfLoadError,
                    modifier = Modifier.fillMaxSize()
                )
            is ViewerUiState.Error ->
                Text(
                    text =
                        stringResource(
                            when (state.reason) {
                                PdfLoadError.UNREADABLE -> Res.string.viewer_error_unreadable
                                PdfLoadError.PASSWORD_REQUIRED -> Res.string.viewer_error_password_required
                            }
                        ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
        }
    }
}

@Preview
@Composable
fun ViewerContentPreview() {
    if (KoinPlatform.getKoinOrNull() == null) {
        initComposePreviewKoin()
    }
    ViewerContent(fileName = "sample.pdf")
}
