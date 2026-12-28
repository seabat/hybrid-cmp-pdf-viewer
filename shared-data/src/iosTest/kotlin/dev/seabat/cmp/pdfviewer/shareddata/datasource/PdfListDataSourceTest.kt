@file:OptIn(ExperimentalForeignApi::class)

package dev.seabat.cmp.pdfviewer.shareddata.datasource

import dev.seabat.cmp.pdfviewer.shareddomain.entity.PdfFile
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PdfListDataSourceTest {
    private val dataSource = PdfListDataSource()
    private val defaults = NSUserDefaults.standardUserDefaults

    @BeforeTest
    @AfterTest
    fun removeListFile() {
        NSFileManager.defaultManager.removeItemAtPath("${PdfStorageDirectory.path}/pdf_list.plist", error = null)
        // standardUserDefaults を汚さないよう、テストで書いた古い形式のキーを消す
        LEGACY_KEYS.forEach { defaults.removeObjectForKey(it) }
    }

    @Test
    fun testReadEmpty() {
        assertEquals(emptyList(), dataSource.read())
    }

    @Test
    fun testSaveAndRead() {
        val pdfList =
            listOf(
                PdfFile(
                    fileName = "契約書.pdf",
                    displayName = "表示名",
                    createdAt = "2025-01-01 10:00",
                    size = "1.2 MB",
                    filePath = "${PdfStorageDirectory.path}/uuid_契約書.pdf"
                ),
                PdfFile(fileName = "b.pdf", createdAt = "2025-01-02 10:00", size = "2 KB")
            )
        dataSource.save(pdfList)
        assertEquals(pdfList, dataSource.read())

        dataSource.save(emptyList())
        assertEquals(emptyList(), dataSource.read())
    }

    @Test
    fun testStorageDirectoryIsExcludedFromBackup() {
        dataSource.save(emptyList())
        val values =
            NSURL
                .fileURLWithPath(PdfStorageDirectory.path)
                .resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), error = null)
        assertEquals(true, values?.get(NSURLIsExcludedFromBackupKey))
    }

    @Test
    fun testReadMigratesFromUserDefaults() {
        // 以前の版の保存形式（filePath は Documents からの相対）
        defaults.setInteger(2, forKey = "pdf_count")
        defaults.setObject("契約書.pdf", forKey = "pdf_0_name")
        defaults.setObject("表示名", forKey = "pdf_0_displayName")
        defaults.setObject("2025-01-01 10:00", forKey = "pdf_0_createdAt")
        defaults.setObject("1.2 MB", forKey = "pdf_0_size")
        defaults.setObject("pdfs/uuid_契約書.pdf", forKey = "pdf_0_filePath")
        defaults.setObject("b.pdf", forKey = "pdf_1_name")
        defaults.setObject("", forKey = "pdf_1_displayName")
        defaults.setObject("2025-01-02 10:00", forKey = "pdf_1_createdAt")
        defaults.setObject("2 KB", forKey = "pdf_1_size")
        defaults.setObject("", forKey = "pdf_1_filePath")
        // 以前の版は一覧が減っても大きい番号のキーを残していた
        defaults.setObject("old.pdf", forKey = "pdf_2_name")

        val expected =
            listOf(
                PdfFile(
                    fileName = "契約書.pdf",
                    displayName = "表示名",
                    createdAt = "2025-01-01 10:00",
                    size = "1.2 MB",
                    filePath = "${PdfStorageDirectory.path}/uuid_契約書.pdf"
                ),
                PdfFile(fileName = "b.pdf", createdAt = "2025-01-02 10:00", size = "2 KB")
            )
        assertEquals(expected, dataSource.read())
        LEGACY_KEYS.forEach { assertNull(defaults.objectForKey(it), "$it が残っている") }
        // 古いキーを消した後も、plist から同じ一覧が読める
        assertEquals(expected, dataSource.read())
    }

    @Test
    fun testReadExcludesStorageDirectoryFromBackup() {
        val url = NSURL.fileURLWithPath(PdfStorageDirectory.path, isDirectory = true)
        dataSource.save(emptyList())
        // 以前の版で作られた、印のないディレクトリを再現する
        url.setResourceValue(false, forKey = NSURLIsExcludedFromBackupKey, error = null)

        dataSource.read()

        val values =
            NSURL
                .fileURLWithPath(PdfStorageDirectory.path)
                .resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), error = null)
        assertEquals(true, values?.get(NSURLIsExcludedFromBackupKey))
    }

    private companion object {
        val LEGACY_KEYS =
            listOf("pdf_count") +
                (0..2).flatMap { i ->
                    listOf("name", "displayName", "createdAt", "size", "filePath").map { "pdf_${i}_$it" }
                }
    }
}
