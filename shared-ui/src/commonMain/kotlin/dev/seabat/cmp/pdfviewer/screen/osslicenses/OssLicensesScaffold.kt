package dev.seabat.cmp.pdfviewer.screen.osslicenses

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.github.skydoves.navgraph.annotations.NavDestination
import com.github.skydoves.navgraph.annotations.NavPreview
import dev.seabat.cmp.pdfviewer.navigation.Screen
import dev.seabat.cmp.pdfviewer.theme.AppColors

@NavDestination(route = Screen.OssLicenses::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OssLicensesScaffold(onNavigateBack: () -> Unit) {
    Scaffold(
        containerColor = AppColors.contentContainer.toComposeColor(), // 端末最下部のナビゲーションバーの背景
        topBar = {
            OssLicensesHeader(onNavigateBack = onNavigateBack)
        }
    ) { padding ->
        OssLicensesContent(modifier = Modifier.padding(padding))
    }
}

@NavPreview(route = Screen.OssLicenses::class, primary = true)
@Preview
@Composable
fun OssLicensesScaffoldPreview() {
    OssLicensesScaffold(onNavigateBack = {})
}
