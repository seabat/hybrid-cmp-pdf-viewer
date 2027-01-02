package dev.seabat.cmp.pdfviewer.screen.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.seabat.cmp.pdfviewer.shareddomain.usecase.FindPdfFileByNameUseCaseContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** PDF を開けなかった理由 */
enum class PdfLoadError {
    /** ファイルがない、または壊れている */
    UNREADABLE,

    /** 開くのにパスワードが必要 */
    PASSWORD_REQUIRED
}

sealed interface ViewerUiState {
    data object Loading : ViewerUiState

    data class Success(
        val filePath: String
    ) : ViewerUiState

    data class Error(
        val reason: PdfLoadError
    ) : ViewerUiState
}

class ViewerViewModel(
    private val findPdfFileByNameUseCase: FindPdfFileByNameUseCaseContract
) : ViewModel() {
    private val _uiState = MutableStateFlow<ViewerUiState>(ViewerUiState.Loading)
    val uiState: StateFlow<ViewerUiState> = _uiState.asStateFlow()

    fun loadPdf(fileName: String) {
        viewModelScope.launch {
            try {
                val pdfFile = findPdfFileByNameUseCase(fileName)
                _uiState.value =
                    if (pdfFile != null && pdfFile.filePath.isNotEmpty()) {
                        ViewerUiState.Success(pdfFile.filePath)
                    } else {
                        ViewerUiState.Error(PdfLoadError.UNREADABLE)
                    }
            } catch (_: Exception) {
                _uiState.value = ViewerUiState.Error(PdfLoadError.UNREADABLE)
            }
        }
    }

    /** PDF の表示に失敗したことを受け取り、理由を画面に出す */
    fun onPdfLoadError(reason: PdfLoadError) {
        _uiState.value = ViewerUiState.Error(reason)
    }
}
