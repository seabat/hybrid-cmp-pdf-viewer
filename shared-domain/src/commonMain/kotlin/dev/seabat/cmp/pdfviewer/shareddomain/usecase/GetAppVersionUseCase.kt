package dev.seabat.cmp.pdfviewer.shareddomain.usecase

import dev.seabat.cmp.pdfviewer.shareddomain.repository.AppInfoRepositoryContract

class GetAppVersionUseCase(
    private val appInfoRepository: AppInfoRepositoryContract
) : GetAppVersionUseCaseContract {
    override suspend fun invoke(): String = appInfoRepository.getVersionName()
}
