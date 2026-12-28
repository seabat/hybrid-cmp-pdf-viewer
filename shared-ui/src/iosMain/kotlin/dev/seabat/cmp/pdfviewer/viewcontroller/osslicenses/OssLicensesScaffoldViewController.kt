package dev.seabat.cmp.pdfviewer.viewcontroller.osslicenses

import androidx.compose.ui.window.ComposeUIViewController
import dev.seabat.cmp.pdfviewer.screen.osslicenses.OssLicensesScaffold

/**
 * iOS 向けのオープンソースライセンスページ ViewController
 * Kotlin Composable の OssLicensesScaffold を ComposeUIViewController でラップして公開する
 *
 * @param onNavigateBack 戻るボタンをタップしたときに呼ばれるコールバック
 */
fun OssLicensesScaffoldViewController(onNavigateBack: () -> Unit) =
    ComposeUIViewController {
        OssLicensesScaffold(onNavigateBack = onNavigateBack)
    }
