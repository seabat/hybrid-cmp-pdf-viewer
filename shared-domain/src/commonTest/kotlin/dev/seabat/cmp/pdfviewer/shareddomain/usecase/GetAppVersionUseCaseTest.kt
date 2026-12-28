package dev.seabat.cmp.pdfviewer.shareddomain.usecase

import dev.seabat.cmp.pdfviewer.shareddomain.repository.FakeAppInfoRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GetAppVersionUseCaseTest {
    private lateinit var useCase: GetAppVersionUseCaseContract

    @Test
    fun testGetAppVersionUseCase() {
        useCase = GetAppVersionUseCase(FakeAppInfoRepository())

        runTest {
            // リポジトリのバージョン名を加工せずにそのまま返す
            assertEquals("1.0", useCase())
        }
    }
}
