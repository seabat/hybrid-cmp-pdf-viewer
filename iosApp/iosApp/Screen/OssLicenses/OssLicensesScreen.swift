import SwiftUI
import SharedUI

/// Kotlin Composable の OssLicensesScaffold を UIViewControllerRepresentable でラップするビュー
struct OssLicensesScaffoldComposeView: UIViewControllerRepresentable {
    var onNavigateBack: () -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        OssLicensesScaffoldViewControllerKt.OssLicensesScaffoldViewController {
            onNavigateBack()
        }
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
