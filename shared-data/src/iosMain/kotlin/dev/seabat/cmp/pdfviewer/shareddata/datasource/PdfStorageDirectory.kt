@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package dev.seabat.cmp.pdfviewer.shareddata.datasource

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSLog
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/**
 * PDF 本体と一覧情報を保存するディレクトリ
 *
 * プライバシーポリシーの「外部送信しない」に合わせ、iCloud バックアップの対象から外す。
 * ディレクトリに除外の印を付けると、中のファイルもすべて対象外になる
 */
internal object PdfStorageDirectory {
    /** コンテナ UUID が変わることがあるため、保存せず毎回求める */
    val path: String
        get() {
            val docsDir =
                NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
            return "$docsDir/pdfs"
        }

    /**
     * ディレクトリがなければ作り、バックアップの対象から外す
     *
     * 書き込みの前に必ず呼ぶ。以前の版で作られた印のないディレクトリも外すため、一覧の読み込みでも呼ぶ。
     * 失敗してもアプリの動きは変えず、原因を追えるようにログだけ残す
     */
    fun prepare(): String {
        val directory = path
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val created =
                NSFileManager.defaultManager.createDirectoryAtPath(
                    directory,
                    withIntermediateDirectories = true,
                    attributes = null,
                    error = error.ptr
                )
            if (!created) {
                NSLog("PDF の保存ディレクトリの作成に失敗しました: %@", error.value?.localizedDescription ?: "不明")
            }
        }
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val excluded =
                NSURL
                    .fileURLWithPath(directory, isDirectory = true)
                    .setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = error.ptr)
            if (!excluded) {
                NSLog("PDF の保存ディレクトリをバックアップの対象から外せませんでした: %@", error.value?.localizedDescription ?: "不明")
            }
        }
        return directory
    }
}
