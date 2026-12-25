# Neon Striker — iOS (SwiftUI) UI-to-UI Port

This folder contains the native **SwiftUI iOS** UI-to-UI version of **Neon Striker**, living in the same repository alongside the Android Jetpack Compose project (`app/`).

## Structure

- `NeonStriker/NeonStrikerApp.swift` — App entry point, screen router, bottom tactical navigation bar, snackbar banners.
- `NeonStriker/Theme/NeonTheme.swift` — Exact 1:1 color palette, typography scale, and tactical card modifiers matching Android `Color.kt` / `Type.kt`.
- `NeonStriker/Models/GameModels.swift` — Shop catalog (16 StoreKit 2 SKUs + 2 rewarded ads), 7-day Daily Rewards (resets to Day 1 after Day 7), Fortune Wheel, 12 Pilot stats, 11 Weapon stats (5-Coins / 5-Gems split), Shop-only Drive Mode consumable (50 Gems, 5.0s duration, 2.5s cooldown), skins, stages, and custom rooms.
- `NeonStriker/Models/LanCryptoAuth.swift` — CryptoKit 256-bit shared key generator and HMAC-SHA256 challenge-response verifier (no room passwords).
- `NeonStriker/State/GameStore.swift` — Central `@MainActor` state store with StoreKit 2 purchase/restore flow and LAN crypto handshake.
- `NeonStriker/Components/` — `SharedComponents.swift`, `FortuneWheelDialog.swift`, `SettingsDialog.swift`.
- `NeonStriker/Screens/` — All 11 screens matching Android 1:1:
  - `XincGrakSplashScreen.swift`
  - `LoadingSceneScreen.swift`
  - `MainMenuScreen.swift`
  - `ArmoryScreen.swift`
  - `PilotScreen.swift`
  - `MissionsScreen.swift`
  - `RoomEditorScreen.swift`
  - `ShopScreen.swift`
  - `LanLobbyScreen.swift`
  - `CutsceneFilmScreen.swift`
  - `CombatScreen.swift`

## Running in Xcode (macOS)

1. Open **Xcode 16+** and choose **File → New → Project → iOS → App**.
   - **Product Name:** `NeonStriker`
   - **Interface:** `SwiftUI`
   - **Language:** `Swift`
   - **Bundle Identifier:** `com.xincgrak.neonstriker`
   - **Minimum Deployment Target:** `iOS 17.0`
2. Replace the generated app files with the contents of `ios/NeonStriker/`.
3. **In-App Purchases (StoreKit 2 & Apple Pay):**
   - In App Store Connect, create the same 16 one-time product IDs listed in `ShopCatalog.storeProductIds` inside `GameModels.swift` (or attach a local `.storekit` configuration file in Xcode for testing).
4. **Rewarded Video Ads (Optional):**
   - Add the **Google Mobile Ads iOS SDK** via Swift Package Manager and wire `GADRewardedAd` inside `GameStore.watchRewardedAd(_:)`.
5. **Local Network / LAN Co-op:**
   - Add `NSLocalNetworkUsageDescription` to `Info.plist` when connecting real Wi-Fi sockets via `Network.framework` (`NWListener` / `NWConnection`).
6. Build & run on the iOS Simulator or a physical iPhone/iPad.
