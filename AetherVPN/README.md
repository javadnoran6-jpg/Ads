# Aether VPN Client

## Before building
Open `app/src/main/java/com/example/aethervpn/ads/AdiveryConfig.kt` and set `APP_ID` to your Adivery App ID.
Until it is set, the Adivery SDK is not initialized and ads stay off. The app runs normally.

## Build the APK
Push to GitHub and download the `aether-vpn-debug` artifact from the Actions tab,
or run `gradle :app:assembleDebug` locally with Gradle 8.11.1 and JDK 17.

## Ad behavior
- App Open ads use placement `D5061cd0-eeba-462e-8ed9-c1864beb8d70` (in `AdiveryConfig.kt`).
- The ad shows when the app returns to the foreground, and when a locked premium server is tapped.
- Ads never show while connecting or in an error state, and at most once per 4 minutes.

## Layout
- `core`: Aether core bridge (`AetherCore`) and simulated implementation.
- `service`: VpnService, foreground notification, and `TunnelController`.
- `ads`: `AdProvider` interface, `AdManager` policy, `NoOpAdProvider` fallback, `AdiveryAdProvider`.
- `ui`: Compose glassmorphic screen, components, and ViewModel.

## Connecting the real Aether core
Implement `AetherCore` in a new class, then change `AetherCoreFactory.create()` to return it.
Replace the `sim-fail` diagnostics profile before release.
