package dev.seabat.cmp.pdfviewer.viewcontroller.information

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import dev.seabat.cmp.pdfviewer.screen.information.InformationScaffold
import dev.seabat.cmp.pdfviewer.screen.information.InformationViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import org.koin.compose.viewmodel.koinViewModel

// Swift の生体認証成功を Composable 内の ViewModel へ橋渡しするチャンネル
private val authSuccessChannel = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

/** Swift 側の生体認証成功コールバックから呼び出す */
fun notifyInformationAuthSuccess() {
    authSuccessChannel.tryEmit(Unit)
}

/**
 * iOS 向けのインフォメーションページ ViewController
 * Kotlin Composable の InformationScaffold を ComposeUIViewController でラップして公開する
 *
 * @param onNavigateBack 戻るボタンをタップしたときに呼ばれるコールバック
 * @param onShowBioAuth バージョンの行をタップしたときに Swift 側の認証プロンプトを表示するコールバック
 * @param onAuthSuccess 生体認証成功時に Swift 側でダイアログを表示するコールバック
 * @param onNavigateToOssLicenses オープンソースライセンスの行をタップしたときに呼ばれるコールバック
 */
fun InformationScaffoldViewController(
    onNavigateBack: () -> Unit,
    onShowBioAuth: () -> Unit,
    onAuthSuccess: () -> Unit = {},
    onNavigateToOssLicenses: () -> Unit = {}
) = ComposeUIViewController {
    val viewModel: InformationViewModel = koinViewModel()

    LaunchedEffect(Unit) {
        authSuccessChannel.collect {
            viewModel.notifyAuthSuccess()
        }
    }

    InformationScaffold(
        onNavigateBack = onNavigateBack,
        onShowBioAuth = onShowBioAuth,
        onAuthSuccess = onAuthSuccess,
        onNavigateToOssLicenses = onNavigateToOssLicenses
    )
}
