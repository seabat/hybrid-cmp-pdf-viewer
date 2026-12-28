package dev.seabat.cmp.pdfviewer.shareddata.di

import dev.seabat.cmp.pdfviewer.shareddata.datasource.AppInfoDataSource
import dev.seabat.cmp.pdfviewer.shareddata.datasource.AppInfoDataSourceContract
import dev.seabat.cmp.pdfviewer.shareddata.datasource.PdfFileDataSource
import dev.seabat.cmp.pdfviewer.shareddata.datasource.PdfFileDataSourceContract
import dev.seabat.cmp.pdfviewer.shareddata.datasource.PdfListDataSource
import dev.seabat.cmp.pdfviewer.shareddata.datasource.PdfListDataSourceContract
import dev.seabat.cmp.pdfviewer.shareddata.datasource.PdfThumbnailDataSource
import dev.seabat.cmp.pdfviewer.shareddata.datasource.PdfThumbnailDataSourceContract
import dev.seabat.cmp.pdfviewer.shareddata.repository.AppInfoRepository
import dev.seabat.cmp.pdfviewer.shareddata.repository.PdfFileRepository
import dev.seabat.cmp.pdfviewer.shareddata.repository.PdfListRepository
import dev.seabat.cmp.pdfviewer.shareddata.repository.PdfThumbnailRepository
import dev.seabat.cmp.pdfviewer.shareddomain.repository.AppInfoRepositoryContract
import dev.seabat.cmp.pdfviewer.shareddomain.repository.PdfFileRepositoryContract
import dev.seabat.cmp.pdfviewer.shareddomain.repository.PdfListRepositoryContract
import dev.seabat.cmp.pdfviewer.shareddomain.repository.PdfThumbnailRepositoryContract
import org.koin.dsl.module

// inject を実行するクラスを定義する
val repositoryModule =
    module {
        single<AppInfoRepositoryContract> { AppInfoRepository(get()) }
        single<PdfListRepositoryContract> { PdfListRepository(get()) }
        single<PdfFileRepositoryContract> { PdfFileRepository(get()) }
        single<PdfThumbnailRepositoryContract> { PdfThumbnailRepository(get()) }
    }

val dataSourceModule =
    module {
        single<AppInfoDataSourceContract> { AppInfoDataSource() }
        single<PdfListDataSourceContract> { PdfListDataSource() }
        single<PdfFileDataSourceContract> { PdfFileDataSource() }
        single<PdfThumbnailDataSourceContract> { PdfThumbnailDataSource() }
    }
