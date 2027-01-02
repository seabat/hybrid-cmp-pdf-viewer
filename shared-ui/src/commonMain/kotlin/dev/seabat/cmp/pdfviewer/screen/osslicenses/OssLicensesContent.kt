package dev.seabat.cmp.pdfviewer.screen.osslicenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.Res
import dev.seabat.cmp.pdfviewer.theme.AppColors

// `./gradlew :shared-ui:exportLibraryDefinitions` で生成し、アプリに同梱しているライブラリ一覧（composeResources/files 配下）
private const val LIBRARIES_JSON_PATH = "files/aboutlibraries.json"

/**
 * アプリが同梱しているオープンソースライブラリの一覧
 * 行には名前・版・作者・ライセンス名を出し、タップでライセンス本文をダイアログで表示する
 */
@Composable
fun OssLicensesContent(modifier: Modifier = Modifier) {
    // アプリ内のリソースから読む（通信しない）
    val libraries by produceLibraries {
        Res.readBytes(LIBRARIES_JSON_PATH).decodeToString()
    }
    val backgroundColor = AppColors.contentContainer.toComposeColor()

    LibrariesContainer(
        libraries = libraries,
        modifier = modifier.background(color = backgroundColor).fillMaxSize(),
        colors = LibraryDefaults.libraryColors(libraryBackgroundColor = backgroundColor),
        // 本文はダイアログで表示する。既定の Inline は Web サイト・ソースへのリンクを出すため使わない
        // （ダイアログには本文と閉じるボタンだけが出る）
        detailMode = LibraryDetailMode.Dialog
    )
}

@Preview
@Composable
fun OssLicensesContentPreview() {
    OssLicensesContent()
}
