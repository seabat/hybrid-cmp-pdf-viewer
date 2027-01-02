@file:OptIn(ExperimentalForeignApi::class)

package dev.seabat.cmp.pdfviewer.shareddata.datasource

import dev.seabat.cmp.pdfviewer.shareddomain.entity.PdfFile
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSLog
import platform.Foundation.NSPropertyListSerialization
import platform.Foundation.NSPropertyListXMLFormat_v1_0
import platform.Foundation.NSUserDefaults
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile

/**
 * PDF 一覧を plist ファイルで保存する
 *
 * NSUserDefaults はバックアップから外せず、ファイル名が iCloud に残るため使わない。
 * 以前の版が NSUserDefaults に保存した一覧は、読み込み時に plist へ移してから消す
 */
actual class PdfListDataSource actual constructor() : PdfListDataSourceContract {
    override fun save(pdfList: List<PdfFile>) {
        if (!write(PdfStorageDirectory.prepare(), pdfList)) {
            NSLog("PDF 一覧の保存に失敗しました")
        }
    }

    override fun read(): List<PdfFile> {
        // 起動のたびに通るため、ここでも除外の印を付け、閲覧だけの利用者の既存ディレクトリもバックアップから外す
        val directory = PdfStorageDirectory.prepare()
        migrateFromUserDefaults(directory)
        val data = NSData.dataWithContentsOfFile("$directory/$LIST_FILE_NAME") ?: return emptyList()
        val entries =
            NSPropertyListSerialization.propertyListWithData(
                data,
                options = 0u,
                format = null,
                error = null
            ) as? List<*> ?: return emptyList()
        return entries.mapNotNull { entry ->
            val values = entry as? Map<*, *> ?: return@mapNotNull null
            val relativePath = values[KEY_FILE_PATH] as? String ?: ""
            PdfFile(
                fileName = values[KEY_NAME] as? String ?: return@mapNotNull null,
                displayName = values[KEY_DISPLAY_NAME] as? String ?: "",
                createdAt = values[KEY_CREATED_AT] as? String ?: return@mapNotNull null,
                size = values[KEY_SIZE] as? String ?: return@mapNotNull null,
                // 実行時の保存ディレクトリを基準に絶対パスを復元する
                filePath = if (relativePath.isNotEmpty()) "$directory/$relativePath" else ""
            )
        }
    }

    /** 一覧を plist に書き込む。成功したら true を返す */
    private fun write(directory: String, pdfList: List<PdfFile>): Boolean {
        val entries =
            pdfList.map { file ->
                mapOf(
                    KEY_NAME to file.fileName,
                    KEY_DISPLAY_NAME to file.displayName,
                    KEY_CREATED_AT to file.createdAt,
                    KEY_SIZE to file.size,
                    // コンテナ UUID が変わっても有効なよう、保存ディレクトリからの相対パスで保存する
                    KEY_FILE_PATH to file.filePath.removePrefix("$directory/")
                )
            }
        val data =
            NSPropertyListSerialization.dataWithPropertyList(
                entries,
                // バイナリ形式は Kotlin のコレクションを渡すと読み戻せないデータになるため、XML 形式を使う
                format = NSPropertyListXMLFormat_v1_0,
                options = 0u,
                error = null
            )
        return data?.writeToFile("$directory/$LIST_FILE_NAME", atomically = true) == true
    }

    /**
     * 以前の版が NSUserDefaults に保存した一覧を plist に移し、古いキーを消す
     *
     * plist がすでにあるときは移さず、古いキーを消すだけにする。
     * 書き込みに失敗したときは一覧を失わないよう、古いキーを残して次の読み込みでやり直す
     */
    private fun migrateFromUserDefaults(directory: String) {
        val defaults = NSUserDefaults.standardUserDefaults
        if (defaults.objectForKey(LEGACY_KEY_COUNT) == null) return

        val listPath = "$directory/$LIST_FILE_NAME"
        if (!NSFileManager.defaultManager.fileExistsAtPath(listPath)) {
            val count = defaults.integerForKey(LEGACY_KEY_COUNT).toInt()
            val legacyList =
                (0 until count).mapNotNull { i ->
                    // 古い filePath は Documents からの相対（pdfs/uuid_x.pdf）なので、保存ディレクトリからの相対に直す
                    val relativePath =
                        (defaults.stringForKey("pdf_${i}_filePath") ?: "").removePrefix("$LEGACY_DIRECTORY_NAME/")
                    PdfFile(
                        fileName = defaults.stringForKey("pdf_${i}_name") ?: return@mapNotNull null,
                        displayName = defaults.stringForKey("pdf_${i}_displayName") ?: "",
                        createdAt = defaults.stringForKey("pdf_${i}_createdAt") ?: return@mapNotNull null,
                        size = defaults.stringForKey("pdf_${i}_size") ?: return@mapNotNull null,
                        filePath = if (relativePath.isNotEmpty()) "$directory/$relativePath" else ""
                    )
                }
            if (!write(directory, legacyList)) {
                NSLog("PDF 一覧の移行に失敗しました")
                return
            }
        }

        // 以前の版は一覧が減っても大きい番号のキーを消していなかったため、件数ではなくキー名で探して消す
        defaults
            .dictionaryRepresentation()
            .keys
            .filterIsInstance<String>()
            .filter { it == LEGACY_KEY_COUNT || LEGACY_ITEM_KEY.matches(it) }
            .forEach { defaults.removeObjectForKey(it) }
    }

    private companion object {
        const val LIST_FILE_NAME = "pdf_list.plist"
        const val KEY_NAME = "name"
        const val KEY_DISPLAY_NAME = "displayName"
        const val KEY_CREATED_AT = "createdAt"
        const val KEY_SIZE = "size"
        const val KEY_FILE_PATH = "filePath"

        /** 以前の版が NSUserDefaults に保存していたキー */
        const val LEGACY_KEY_COUNT = "pdf_count"
        val LEGACY_ITEM_KEY = Regex("""pdf_\d+_(name|displayName|createdAt|size|filePath)""")

        /** 以前の版の filePath の基準（Documents）から見た保存ディレクトリの名前 */
        const val LEGACY_DIRECTORY_NAME = "pdfs"
    }
}
