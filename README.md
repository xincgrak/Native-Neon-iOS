# Neon Striker (iOS — SwiftUI + Codemagic)

Native SwiftUI iOS project structured for zero-config building on **Codemagic** via **XcodeGen** (`project.yml` + `codemagic.yaml`).

## Structure

- `codemagic.yaml` — Ready-to-run Codemagic workflows (`ios-simulator` unsigned build & `ios-release` signed App Store/TestFlight `.ipa`).
- `project.yml` — XcodeGen spec generating `NeonStriker.xcodeproj` (`com.xincgrak.neonstriker`, iOS 17.0+, Swift 5.10).
- `NeonStriker/` — All SwiftUI sources, `Info.plist`, and `Assets.xcassets`.

## Building on Codemagic

1. Connect this Git repository to **Codemagic**.
2. Codemagic will automatically detect `codemagic.yaml`.
3. Pick a workflow:
   - **`Neon Striker iOS (Unsigned IPA)` (`ios-unsigned-ipa`)** — Compiles for real iPhone/iPad hardware with **no Apple Developer account required** and outputs `NeonStriker-unsigned.ipa` (ready to sideload/re-sign with Sideloadly, AltStore, etc.).
   - **`Neon Striker iOS (Simulator ZIP)` (`ios-simulator`)** — Compiles for the iOS Simulator and outputs `NeonStriker-Simulator.app.zip`.
   - **`Neon Striker iOS (Signed IPA / TestFlight)` (`ios-release`)** — Connect your Apple Developer account in Codemagic (*Team settings → Integrations → Developer Portal*) to produce a signed `.ipa` for TestFlight / App Store Connect.

## Before Publishing to the App Store

- Drop a 1024×1024 PNG app icon into `NeonStriker/Assets.xcassets/AppIcon.appiconset/` and reference its filename in `Contents.json`.
- Create the 16 one-time In-App Purchase product IDs listed in `NeonStriker/Models/GameModels.swift` (`ShopCatalog.storeProductIds`) inside App Store Connect.
- Optional: Add the Google Mobile Ads iOS SDK via Swift Package Manager and hook `GADRewardedAd` inside `GameStore.watchRewardedAd(_:)`.
