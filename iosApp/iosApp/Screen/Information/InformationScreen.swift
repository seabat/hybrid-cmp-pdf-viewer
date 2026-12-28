import SwiftUI
import SharedUI
import LocalAuthentication

/// Kotlin Composable の InformationScaffold を UIViewControllerRepresentable でラップするビュー
private struct InformationScaffoldComposeView: UIViewControllerRepresentable {
    var onNavigateBack: () -> Void
    var onShowBioAuth: () -> Void
    var onAuthSuccess: () -> Void
    var onNavigateToOssLicenses: () -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        InformationScaffoldViewControllerKt.InformationScaffoldViewController(
            onNavigateBack: { onNavigateBack() },
            onShowBioAuth: { onShowBioAuth() },
            onAuthSuccess: { onAuthSuccess() },
            onNavigateToOssLicenses: { onNavigateToOssLicenses() }
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// インフォメーションページ
/// View プロトコルを実装した SwiftUI コンポーネント
struct InformationScreen: View {
    @Binding var path: [Destination]
    @Environment(\.dismiss) private var dismiss
    @State private var showBioAuth = false
    @State private var showScreenLockAlert = false
    @State private var showAuthSuccessDialog = false

    var body: some View {
        InformationScaffoldComposeView(
            onNavigateBack: { dismiss() },
            onShowBioAuth: { showBioAuth = true },
            onAuthSuccess: { showAuthSuccessDialog = true },
            onNavigateToOssLicenses: { path.append(.ossLicenses) }
        )
        .ignoresSafeArea()
        .navigationBarHidden(true)
        .onChange(of: showBioAuth) { _, newValue in
            if newValue {
                showBioAuth = false
                startBiometricAuth()
            }
        }
        .alert(StringResourcesKt.getString(key: .informationScreenLockTitle), isPresented: $showScreenLockAlert) {
            Button(StringResourcesKt.getString(key: .alertOk)) { showScreenLockAlert = false }
        } message: {
            Text(StringResourcesKt.getString(key: .informationScreenLockMessage))
        }
        .alert(StringResourcesKt.getString(key: .authSuccessTitle), isPresented: $showAuthSuccessDialog) {
            Button(StringResourcesKt.getString(key: .alertOk)) { showAuthSuccessDialog = false }
        } message: {
            Text(StringResourcesKt.getString(key: .authSuccessMessage))
        }
    }

    private func startBiometricAuth() {
        let context = LAContext()
        var error: NSError?
        guard context.canEvaluatePolicy(.deviceOwnerAuthentication, error: &error) else {
            showScreenLockAlert = true
            return
        }
        context.evaluatePolicy(
            .deviceOwnerAuthentication,
            localizedReason: StringResourcesKt.getString(key: .bioAuthSubtitle)
        ) { success, _ in
            if success {
                DispatchQueue.main.async {
                    InformationScaffoldViewControllerKt.notifyInformationAuthSuccess()
                }
            }
        }
    }
}
