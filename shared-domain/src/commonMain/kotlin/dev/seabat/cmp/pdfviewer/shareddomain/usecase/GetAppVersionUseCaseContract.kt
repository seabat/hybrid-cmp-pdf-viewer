package dev.seabat.cmp.pdfviewer.shareddomain.usecase

interface GetAppVersionUseCaseContract {
    /** アプリのバージョン名（例: "1.0"）を返す */
    suspend operator fun invoke(): String
}
