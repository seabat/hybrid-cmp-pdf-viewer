package dev.seabat.cmp.pdfviewer.screen.information

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seabat.cmp.pdfviewer.di.initComposePreviewKoin
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.Res
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.information_oss_licenses
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.information_privacy_policy
import dev.seabat.cmp.pdfviewer.sharedui.generated.resources.information_version
import dev.seabat.cmp.pdfviewer.theme.AppColors
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.mp.KoinPlatform

// プライバシーポリシー（Notion の公開ページ）。ストアに登録するポリシーの URL と同じものを使う
private const val PRIVACY_POLICY_URL = "https://seabat.notion.site/PDF-44413cfcd0e780489153ed9aac3e43f7"

@Composable
fun InformationContent(
    modifier: Modifier = Modifier,
    onShowBioAuth: () -> Unit = {},
    onAuthSuccess: () -> Unit = {},
    onNavigateToOssLicenses: () -> Unit = {}
) {
    val viewModel: InformationViewModel = koinViewModel()
    val versionName by viewModel.versionName.collectAsStateWithLifecycle()
    val isAuthSuccess by viewModel.isAuthSuccess.collectAsStateWithLifecycle()
    // 標準のブラウザで開く（アプリ自体は通信しないため INTERNET 権限は不要）
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) {
        viewModel.loadVersionName()
    }

    LaunchedEffect(isAuthSuccess) {
        if (isAuthSuccess) {
            onAuthSuccess()
            viewModel.resetAuthSuccess()
        }
    }

    Column(
        modifier = modifier.background(color = AppColors.contentContainer.toComposeColor()).fillMaxSize()
    ) {
        // バージョンの行のタップで生体認証を始める（見た目では押せることを示さない隠し操作）
        InformationRow(
            label = stringResource(Res.string.information_version),
            onClick = onShowBioAuth
        ) {
            Text(versionName, style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider()
        InformationRow(
            label = stringResource(Res.string.information_privacy_policy),
            onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
        HorizontalDivider()
        InformationRow(
            label = stringResource(Res.string.information_oss_licenses),
            onClick = onNavigateToOssLicenses
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
        HorizontalDivider()
    }
}

/** 左に項目名、右に値やアイコンを置く一覧の1行 */
@Composable
private fun InformationRow(
    label: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        trailing()
    }
}

@Preview
@Composable
fun InformationContentPreview() {
    if (KoinPlatform.getKoinOrNull() == null) {
        initComposePreviewKoin()
    }
    InformationContent()
}
