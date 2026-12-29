package dev.seabat.cmp.pdfviewer.screen.viewer

import dev.seabat.cmp.pdfviewer.shareddomain.entity.PdfFile
import dev.seabat.cmp.pdfviewer.shareddomain.usecase.FindPdfFileByNameUseCaseContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ViewerViewModelTest {
    private val pdfFile =
        PdfFile(
            fileName = "a.pdf",
            createdAt = "2026-01-01 10:00",
            size = "1KB",
            filePath = "/pdfs/a.pdf"
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(find: () -> PdfFile?): ViewerViewModel =
        ViewerViewModel(FakeFindPdfFileByNameUseCase(find))

    @Test
    fun testLoadPdfSuccess() =
        runTest {
            val viewModel = createViewModel { pdfFile }
            viewModel.loadPdf("a.pdf")
            assertEquals(ViewerUiState.Success("/pdfs/a.pdf"), viewModel.uiState.value)
        }

    @Test
    fun testLoadPdfNotFoundIsUnreadable() =
        runTest {
            val viewModel = createViewModel { null }
            viewModel.loadPdf("a.pdf")
            assertEquals(ViewerUiState.Error(PdfLoadError.UNREADABLE), viewModel.uiState.value)
        }

    @Test
    fun testLoadPdfExceptionIsUnreadable() =
        runTest {
            val viewModel = createViewModel { throw IllegalStateException() }
            viewModel.loadPdf("a.pdf")
            assertEquals(ViewerUiState.Error(PdfLoadError.UNREADABLE), viewModel.uiState.value)
        }

    @Test
    fun testOnPdfLoadErrorKeepsReason() =
        runTest {
            PdfLoadError.entries.forEach { reason ->
                val viewModel = createViewModel { pdfFile }
                viewModel.loadPdf("a.pdf")
                viewModel.onPdfLoadError(reason)
                assertEquals(ViewerUiState.Error(reason), viewModel.uiState.value)
            }
        }
}

private class FakeFindPdfFileByNameUseCase(
    private val find: () -> PdfFile?
) : FindPdfFileByNameUseCaseContract {
    override suspend fun invoke(fileName: String): PdfFile? = find()
}
