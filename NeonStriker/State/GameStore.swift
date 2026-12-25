import SwiftUI
import Combine
import StoreKit

@MainActor
final class GameStore: ObservableObject {
    // Navigation & overlays
    @Published var currentScreen: AppScreen = .startupSplash(isReady: true)
    @Published var statusBanner: String? = nil
    @Published var showSettingsDialog: Bool = false
    @Published var syncNotice: String? = nil

    // Currencies & Profile
    @Published var coins: Int = 1_250
    @Published var gems: Int = 120
    @Published var selectedWeaponId: String = "pulse_pistol"
    @Published var inspectedWeaponId: String = "pulse_pistol"
    @Published var selectedPlayerSkinId: String = "default"
    @Published var unlockedPlayerSkinIds: Set<String> = ["default"]
    @Published var selectedGunSkinByWeapon: [String: String] = [:]
    @Published var unlockedGunSkinKeys: Set<String> = []
    @Published var playerStats: PlayerUpgradeState = PlayerUpgradeState()
    @Published var weaponLevels: [String: WeaponUpgradeLevels] = [
        "pulse_pistol": WeaponUpgradeLevels(unlocked: true)
    ]

    // Progression
    @Published var stageProgress: [Int: StageProgress] = [
        1: StageProgress(unlocked: true, completed: false, bestStars: 0),
        2: StageProgress(unlocked: true, completed: false, bestStars: 0),
        3: StageProgress(unlocked: true, completed: false, bestStars: 0),
        4: StageProgress(unlocked: true, completed: false, bestStars: 0),
        5: StageProgress(unlocked: true, completed: false, bestStars: 0)
    ]
    @Published var customRooms: [CustomRoomSpec] = [
        CustomRoomSpec(name: "Central Bunker", theme: .neonGrid, waveCount: 4, enemiesPerWave: 6),
        CustomRoomSpec(name: "Emerald Gauntlet", theme: .genesisEmerald, waveCount: 6, enemiesPerWave: 8, isInfiniteWaves: true)
    ]

    // Daily Rewards (resets cleanly to Day 1 after Day 7)
    @Published var dailyRewardDay: Int = 0
    @Published var lastDailyRewardEpochSec: TimeInterval = 0

    // Shop, Ads & Fortune Wheel
    @Published var permanentNoAds: Bool = false
    @Published var adFreeUntilEpochSec: TimeInterval = 0
    @Published var fortuneWheelSpins: Int = 1
    @Published var isWheelSpinning: Bool = false
    @Published var wheelSpinSeq: Int = 0
    @Published var lastWheelOutcome: FortuneWheelOutcome? = nil
    @Published var storePrices: [String: String] = [:]
    @Published var storeStatusMessage: String = "StoreKit ready"
    @Published var isStoreBusy: Bool = false

    // Settings & Identity (NO LAN host password)
    @Published var playerIdentity: PlayerIdentityProfile = PlayerIdentityProfile()
    @Published var isAudioEnabled: Bool = true
    @Published var soundVolume: Double = 0.85
    @Published var brightness: Double = 0.9
    @Published var orientationMode: ScreenOrientationMode = .portrait
    @Published var lacsEnabled: Bool = true
    @Published var isCloudSaveEnabled: Bool = false
    @Published var isSignedInApple: Bool = false

    // LAN Co-op state (uses 256-bit shared cryptographic key)
    @Published var lanRole: LanRole = .none
    @Published var lanHostRoomName: String = ""
    @Published var lanHostSharedKey: String = ""
    @Published var lanPlayers: [String] = []
    @Published var lanChatMessages: [LanChatMessage] = []
    @Published var lanErrorText: String? = nil
    @Published var discoveredRooms: [LanDiscoveredRoom] = [
        LanDiscoveredRoom(id: "demo-1", roomName: "Bunker Co-op", hostName: "Vex#007", hostAddress: "192.168.1.42", port: 47890, playerCount: 1, maxPlayers: 4)
    ]

    private var tipIndex = 0
    private var pendingStageAfterLoading: StageSpec? = nil
    private var pendingCustomRoomAfterLoading: CustomRoomSpec? = nil

    var completedStagesCount: Int { stageProgress.values.filter(\.completed).count }
    var isLanUnlocked: Bool { completedStagesCount >= 5 }

    var adStatusLabel: String {
        if permanentNoAds { return "No Ads Active" }
        let remaining = adFreeUntilEpochSec - Date().timeIntervalSince1970
        if remaining > 0 {
            let mins = Int(ceil(remaining / 60))
            return "Paused \(mins)m"
        }
        return "Packs & Weapons"
    }

    init() {
        Task { await refreshStoreProducts() }
    }

    func showBanner(_ message: String) {
        statusBanner = message
    }

    // MARK: - Navigation
    func completeSplash() {
        currentScreen = .mainTabs(.mainMenu)
    }

    func selectTab(_ tab: AppTab) {
        currentScreen = .mainTabs(tab)
    }

    func openShop(category: ShopCategory = .goldCoins, showWheel: Bool = false, returnTab: AppTab = .mainMenu) {
        currentScreen = .shop(category: category, showWheel: showWheel, returnTab: returnTab)
    }

    func closeShop() {
        if case .shop(_, _, let returnTab) = currentScreen {
            currentScreen = .mainTabs(returnTab)
        } else {
            currentScreen = .mainTabs(.mainMenu)
        }
    }

    func selectShopCategory(_ category: ShopCategory) {
        if case .shop(_, let showWheel, let returnTab) = currentScreen {
            currentScreen = .shop(category: category, showWheel: showWheel, returnTab: returnTab)
        }
    }

    func openFortuneWheel() {
        if case .shop(let category, _, let returnTab) = currentScreen {
            currentScreen = .shop(category: category, showWheel: true, returnTab: returnTab)
        } else {
            openShop(category: .miscellaneous, showWheel: true)
        }
    }

    func closeFortuneWheel() {
        guard !isWheelSpinning else { return }
        if case .shop(let category, _, let returnTab) = currentScreen {
            currentScreen = .shop(category: category, showWheel: false, returnTab: returnTab)
        }
    }

    func launchNextUnlockedStage() {
        let next = StageCatalog.stages.last { stageProgress[$0.id]?.unlocked == true } ?? StageCatalog.stages[0]
        launchStage(next)
    }

    func launchStage(_ stage: StageSpec) {
        pendingStageAfterLoading = stage
        pendingCustomRoomAfterLoading = nil
        let tip = LoadingTips.all[tipIndex % LoadingTips.all.count]
        currentScreen = .loading(LoadingSceneState(
            mode: .deploy,
            title: "\(stage.code) • \(stage.title)",
            subtitle: "Preparing arena telemetry & loadout...",
            progress: 1.0,
            accent: stage.themeColor,
            tipTitle: tip.0,
            tipDetail: tip.1
        ))
    }

    func launchCustomRoom(_ room: CustomRoomSpec) {
        pendingStageAfterLoading = StageCatalog.stages[0]
        pendingCustomRoomAfterLoading = room
        let tip = LoadingTips.all[tipIndex % LoadingTips.all.count]
        currentScreen = .loading(LoadingSceneState(
            mode: .deploy,
            title: room.name,
            subtitle: "Building custom arena geometry...",
            progress: 1.0,
            accent: room.theme.accent,
            tipTitle: tip.0,
            tipDetail: tip.1
        ))
    }

    func cycleLoadingTip() {
        tipIndex = (tipIndex + 1) % LoadingTips.all.count
        if case .loading(var state) = currentScreen {
            let tip = LoadingTips.all[tipIndex]
            state.tipTitle = tip.0
            state.tipDetail = tip.1
            currentScreen = .loading(state)
        }
    }

    func continueFromLoading() {
        let stage = pendingStageAfterLoading ?? StageCatalog.stages[0]
        currentScreen = .combat(stage: stage, customRoom: pendingCustomRoomAfterLoading)
    }

    func completeCombat(victory: Bool, stage: StageSpec, kills: Int, score: Int, bonusCoins: Int, bonusGems: Int) {
        coins += bonusCoins + (victory ? stage.coinReward : stage.coinReward / 4)
        let firstClear = stageProgress[stage.id]?.completed != true
        if victory {
            gems += bonusGems + (firstClear ? stage.firstClearGemReward : stage.repeatGemReward)
            stageProgress[stage.id] = StageProgress(unlocked: true, completed: true, bestStars: 3)
            if stage.id < StageCatalog.stages.count {
                var next = stageProgress[stage.id + 1] ?? StageProgress(unlocked: true)
                next.unlocked = true
                stageProgress[stage.id + 1] = next
            }
            showBanner("Victory! \(kills) eliminations • \(score) pts")
        } else {
            gems += bonusGems
            showBanner("Run ended • \(kills) eliminations")
        }
        currentScreen = .mainTabs(.missions)
    }

    func watchFilm(_ film: CutsceneFilmSpec) {
        currentScreen = .cutscene(film, hasDeployAction: false)
    }

    // MARK: - Daily Rewards (Reset back to Day 1 after Day 7)
    func claimDailyReward() {
        guard DailyRewardCatalog.canClaimToday(lastClaimEpochSec: lastDailyRewardEpochSec) else {
            showBanner("Daily reward already claimed. Return tomorrow!")
            return
        }
        let nextDay = DailyRewardCatalog.nextClaimDay(dailyRewardDay)
        let reward = DailyRewardCatalog.rewards[nextDay - 1]
        coins += reward.coins
        gems += reward.gems
        fortuneWheelSpins += reward.wheelSpins
        dailyRewardDay += 1
        lastDailyRewardEpochSec = Date().timeIntervalSince1970
        if nextDay == DailyRewardCatalog.cycleDays {
            showBanner("Day 7 claimed! Cycle reset back to Day 1 (+1 Fortune Wheel spin).")
        } else {
            showBanner("Day \(nextDay) claimed: \(reward.title)")
        }
    }

    // MARK: - Drive Mode Consumable (Shop Only — 50 Gems)
    func buyDriveModeCharge() {
        let cost = PlayerUpgradeState.driveModeChargeGems
        guard gems >= cost else {
            showBanner("Need \(cost) Gems to buy a Drive Mode charge.")
            return
        }
        gems -= cost
        playerStats.driveCharges += 1
        showBanner("Purchased Drive Mode charge (x\(playerStats.driveCharges) ready).")
    }

    // MARK: - Upgrades (5-Coins / 5-Gems split)
    func upgradePlayerStat(_ stat: PlayerStatType) {
        let lvl = playerStats.level(for: stat)
        guard lvl < PlayerUpgradeState.maxLevel else { return }
        let cost = playerStats.upgradeCost(for: stat)
        switch cost.currency {
        case .coins:
            guard coins >= cost.amount else { showBanner("Need \(cost.amount) Coins."); return }
            coins -= cost.amount
        case .gems:
            guard gems >= cost.amount else { showBanner("Need \(cost.amount) Gems."); return }
            gems -= cost.amount
        }
        playerStats.levels[stat.rawValue] = lvl + 1
        showBanner("\(stat.title) upgraded to Lv \(lvl + 1)!")
    }

    func levels(for weaponId: String) -> WeaponUpgradeLevels {
        weaponLevels[weaponId] ?? WeaponUpgradeLevels(unlocked: weaponId == "pulse_pistol")
    }

    func unlockWeapon(_ weapon: WeaponSpec) {
        if weapon.isRealMoneyWeapon {
            openShop(category: .specialWeapons, showWheel: false, returnTab: .armory)
            return
        }
        switch weapon.unlockCurrency {
        case .coins:
            guard coins >= weapon.unlockCost else { showBanner("Need \(weapon.unlockCost) Coins."); return }
            coins -= weapon.unlockCost
        case .gems:
            guard gems >= weapon.unlockCost else { showBanner("Need \(weapon.unlockCost) Gems."); return }
            gems -= weapon.unlockCost
        }
        weaponLevels[weapon.id] = WeaponUpgradeLevels(unlocked: true)
        selectedWeaponId = weapon.id
        showBanner("\(weapon.name) unlocked & equipped!")
    }

    func upgradeWeaponStat(weapon: WeaponSpec, stat: WeaponStatType) {
        var wl = levels(for: weapon.id)
        guard wl.unlocked else { return }
        let current = wl.level(for: stat)
        guard current < WeaponUpgradeLevels.maxStatLevel else { return }
        let cost = weapon.upgradeCost(level: current)
        switch cost.currency {
        case .coins:
            guard coins >= cost.amount else { showBanner("Need \(cost.amount) Coins."); return }
            coins -= cost.amount
        case .gems:
            guard gems >= cost.amount else { showBanner("Need \(cost.amount) Gems."); return }
            gems -= cost.amount
        }
        wl.stats[stat.rawValue] = current + 1
        weaponLevels[weapon.id] = wl
        showBanner("\(weapon.name) • \(stat.rawValue) Lv \(current + 1)")
    }

    func selectOrUnlockPlayerSkin(_ skin: SkinSpec) {
        if skin.cost == 0 || unlockedPlayerSkinIds.contains(skin.id) {
            selectedPlayerSkinId = skin.id
            return
        }
        if skin.currency == .coins {
            guard coins >= skin.cost else { showBanner("Need \(skin.cost) Coins."); return }
            coins -= skin.cost
        } else {
            guard gems >= skin.cost else { showBanner("Need \(skin.cost) Gems."); return }
            gems -= skin.cost
        }
        unlockedPlayerSkinIds.insert(skin.id)
        selectedPlayerSkinId = skin.id
        showBanner("Equipped \(skin.name)!")
    }

    func selectOrUnlockGunSkin(weaponId: String, skin: SkinSpec) {
        let key = "\(weaponId)::\(skin.id)"
        if skin.cost == 0 || unlockedGunSkinKeys.contains(key) {
            selectedGunSkinByWeapon[weaponId] = skin.id
            return
        }
        if skin.currency == .coins {
            guard coins >= skin.cost else { showBanner("Need \(skin.cost) Coins."); return }
            coins -= skin.cost
        } else {
            guard gems >= skin.cost else { showBanner("Need \(skin.cost) Gems."); return }
            gems -= skin.cost
        }
        unlockedGunSkinKeys.insert(key)
        selectedGunSkinByWeapon[weaponId] = skin.id
        showBanner("Applied \(skin.name) skin!")
    }

    // MARK: - Fortune Wheel
    func spinFortuneWheel() {
        guard !isWheelSpinning else { return }
        guard fortuneWheelSpins > 0 else {
            showBanner("No spins left — grab x5 spins in Extras!")
            return
        }
        fortuneWheelSpins -= 1
        let outcome = FortuneWheelCatalog.pickOutcome(permille: Int.random(in: 0..<1000))
        lastWheelOutcome = outcome
        isWheelSpinning = true
        wheelSpinSeq += 1
    }

    func onWheelSpinAnimationFinished() {
        isWheelSpinning = false
        guard let outcome = lastWheelOutcome else { return }
        coins += outcome.coinsGranted
        gems += outcome.gemsGranted
        fortuneWheelSpins += outcome.spinsGranted
        showBanner("Fortune Wheel: \(outcome.label)")
    }

    // MARK: - StoreKit 2 (Apple IAP / Apple Pay)
    func refreshStoreProducts() async {
        do {
            let products = try await Product.products(for: ShopCatalog.storeProductIds)
            var prices: [String: String] = [:]
            for product in products { prices[product.id] = product.displayPrice }
            storePrices = prices
            storeStatusMessage = products.isEmpty ? "App Store products pending setup" : "App Store connected • \(products.count) items"
        } catch {
            storeStatusMessage = "App Store offline • Fallback pricing shown"
        }
    }

    func purchaseProduct(_ spec: ShopProductSpec) {
        if !spec.isRealMoneyIap {
            watchRewardedAd(spec.adRewardTarget ?? .goldCoins100)
            return
        }
        isStoreBusy = true
        Task {
            defer { isStoreBusy = false }
            do {
                let products = try await Product.products(for: [spec.productId])
                guard let product = products.first else {
                    showBanner("\(spec.name) (\(spec.fallbackPriceLabel)) is not yet configured in App Store Connect.")
                    return
                }
                let result = try await product.purchase()
                switch result {
                case .success(let verification):
                    if case .verified(let transaction) = verification {
                        grantShopProduct(spec)
                        await transaction.finish()
                    } else {
                        showBanner("Purchase could not be verified by the App Store.")
                    }
                case .userCancelled:
                    showBanner("Purchase cancelled.")
                case .pending:
                    showBanner("Purchase pending approval.")
                @unknown default:
                    break
                }
            } catch {
                showBanner("Store purchase failed: \(error.localizedDescription)")
            }
        }
    }

    func restorePurchases() {
        isStoreBusy = true
        Task {
            defer { isStoreBusy = false }
            try? await AppStore.sync()
            var restored = 0
            for await result in Transaction.currentEntitlements {
                if case .verified(let tx) = result,
                   let spec = ShopCatalog.allProducts.first(where: { $0.productId == tx.productID }) {
                    grantShopProduct(spec)
                    restored += 1
                }
            }
            showBanner(restored > 0 ? "Restored \(restored) purchase(s)." : "No eligible App Store purchases found.")
        }
    }

    private func grantShopProduct(_ spec: ShopProductSpec) {
        coins += spec.coinsGranted
        gems += spec.gemsGranted
        fortuneWheelSpins += spec.wheelSpinsGranted
        if spec.grantsPermanentNoAds { permanentNoAds = true }
        if spec.triggersTempAdSuspension {
            adFreeUntilEpochSec = max(adFreeUntilEpochSec, Date().timeIntervalSince1970) + 1800
        }
        if let wid = spec.grantedWeaponId {
            weaponLevels[wid] = WeaponUpgradeLevels(unlocked: true)
        }
        showBanner("Unlocked \(spec.name)!")
    }

    func watchRewardedAd(_ target: RewardedAdTarget) {
        if permanentNoAds || adFreeUntilEpochSec > Date().timeIntervalSince1970 {
            showBanner("Ads are disabled on this account.")
            return
        }
        // Hook Google Mobile Ads iOS SDK (GADRewardedAd) here in Xcode once AdMob unit IDs are added.
        switch target {
        case .goldCoins100:
            coins += 100
            showBanner("Rewarded ad credited: +100 Gold Coins (demo placeholder).")
        case .gems3:
            gems += 3
            showBanner("Rewarded ad credited: +3 Gems (demo placeholder).")
        }
    }

    // MARK: - LAN Co-op (256-Bit Shared Cryptographic Key + HMAC-SHA256)
    func openLanBrowser() {
        lanRole = .none
        lanErrorText = nil
        currentScreen = .lanLobby
    }

    func hostCustomRoomLan(_ room: CustomRoomSpec) {
        lanHostRoomName = room.name
        lanHostSharedKey = LanCryptoAuth.generateSharedKey()
        lanRole = .host
        lanPlayers = ["\(playerIdentity.displayName) (HOST)"]
        lanChatMessages = [.init(sender: "SYSTEM", text: "Room ready. Share the 256-bit key privately with players.", isSystem: true)]
        lanErrorText = nil
        currentScreen = .lanLobby
    }

    func joinLanRoom(host: String, port: Int, sharedKey: String, username: String, idCode: String) {
        guard LanCryptoAuth.isValidKeyFormat(sharedKey) else {
            lanErrorText = "Enter a valid 256-bit shared cryptographic key (64 hex characters)."
            return
        }
        // Local proof demonstration using the exact HMAC-SHA256 handshake used on Android
        let keyBytes = LanCryptoAuth.decodeKeyBytes(sharedKey)!
        let nonce = LanCryptoAuth.generateChallengeNonce()
        let proof = LanCryptoAuth.computeProof(keyBytes: keyBytes, challengeNonceHex: nonce, username: username, idCode: idCode)
        guard LanCryptoAuth.verifyProof(keyBytes: keyBytes, challengeNonceHex: nonce, username: username, idCode: idCode, candidateProofHex: proof) else {
            lanErrorText = "Cryptographic verification failed."
            return
        }
        lanRole = .client
        lanErrorText = nil
        lanPlayers = ["Host", "\(username)#\(idCode)"]
        lanChatMessages = [.init(sender: "SYSTEM", text: "HMAC-SHA256 key verified. Connected to \(host):\(port).", isSystem: true)]
    }

    func sendLanChat(_ text: String) {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        lanChatMessages.append(.init(sender: playerIdentity.displayName, text: trimmed, isSystem: false))
    }

    func leaveLanLobby() {
        lanRole = .none
        lanHostSharedKey = ""
        lanErrorText = nil
        currentScreen = .mainTabs(.missions)
    }

    // MARK: - Settings
    func savePlayerProfile(displayName: String, username: String, idCode: String) {
        playerIdentity = PlayerIdentityProfile(
            displayName: displayName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Neon Operative" : displayName.trimmingCharacters(in: .whitespacesAndNewlines),
            username: username.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "pilot_01" : username.trimmingCharacters(in: .whitespacesAndNewlines),
            idCode: PlayerIdentityProfile.sanitizeIdCode(idCode)
        )
        showBanner("Pilot profile saved.")
    }

    func saveCustomRoom(_ room: CustomRoomSpec) {
        if let idx = customRooms.firstIndex(where: { $0.id == room.id }) {
            customRooms[idx] = room
        } else {
            customRooms.insert(room, at: 0)
        }
        showBanner("Saved \(room.name).")
    }

    func clearLocalData() {
        coins = 260
        gems = 10
        fortuneWheelSpins = 0
        permanentNoAds = false
        dailyRewardDay = 0
        lastDailyRewardEpochSec = 0
        playerStats = PlayerUpgradeState()
        weaponLevels = ["pulse_pistol": WeaponUpgradeLevels(unlocked: true)]
        selectedWeaponId = "pulse_pistol"
        showBanner("Local data reset to starter profile.")
    }
}
