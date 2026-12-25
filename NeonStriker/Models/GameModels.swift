import SwiftUI

enum AppTab: String, CaseIterable, Identifiable {
    case mainMenu = "MAIN_MENU"
    case armory = "ARMORY"
    case pilot = "PILOT"
    case missions = "MISSIONS"

    var id: String { rawValue }

    var label: String {
        switch self {
        case .mainMenu: return "Main Menu"
        case .armory: return "Armory"
        case .pilot: return "Pilot"
        case .missions: return "Missions"
        }
    }

    var selectedIcon: String {
        switch self {
        case .mainMenu: return "house.fill"
        case .armory: return "wrench.and.screwdriver.fill"
        case .pilot: return "person.fill"
        case .missions: return "flag.fill"
        }
    }

    var unselectedIcon: String {
        switch self {
        case .mainMenu: return "house"
        case .armory: return "wrench.and.screwdriver"
        case .pilot: return "person"
        case .missions: return "flag"
        }
    }
}

enum AppScreen: Equatable {
    case startupSplash(isReady: Bool)
    case loading(LoadingSceneState)
    case cutscene(CutsceneFilmSpec, hasDeployAction: Bool)
    case roomEditor(CustomRoomSpec)
    case shop(category: ShopCategory, showWheel: Bool, returnTab: AppTab)
    case lanLobby
    case combat(stage: StageSpec, customRoom: CustomRoomSpec?)
    case mainTabs(AppTab)
}

enum CurrencyType: String, CaseIterable {
    case coins = "COINS"
    case gems = "GEMS"
}

enum ScreenOrientationMode: String, CaseIterable, Identifiable {
    case portrait = "Portrait"
    case landscape = "Landscape"
    case reverseLandscape = "Reverse Landscape"
    case reversePortrait = "Reverse Portrait"

    var id: String { rawValue }
}

// MARK: - Player Identity (No LAN host password — uses 256-bit shared key per room)
struct PlayerIdentityProfile: Codable, Equatable {
    var displayName: String = "Neon Operative"
    var username: String = "pilot_01"
    var idCode: String = "001"

    var fullTag: String { "@\(username)#\(idCode)" }

    static func sanitizeIdCode(_ raw: String) -> String {
        let digits = raw.filter(\.isNumber)
        if digits.isEmpty { return "100" }
        let trimmed = String(digits.prefix(3))
        return String(repeating: "0", count: max(0, 3 - trimmed.count)) + trimmed
    }
}

// MARK: - Daily Rewards (7-Day cycle resets back to Day 1 after Day 7)
struct DailyRewardSpec: Identifiable, Equatable {
    let day: Int
    let coins: Int
    let gems: Int
    let wheelSpins: Int

    var id: Int { day }

    var title: String {
        if wheelSpins > 0 { return "+\(coins) C • +\(gems) G • 1 Spin" }
        if gems > 0 { return "+\(coins) C • +\(gems) G" }
        return "+\(coins) Coins"
    }
}

enum DailyRewardCatalog {
    static let cycleDays = 7
    static let claimCooldownMs: TimeInterval = 24 * 60 * 60

    static let rewards: [DailyRewardSpec] = [
        .init(day: 1, coins: 200, gems: 0, wheelSpins: 0),
        .init(day: 2, coins: 400, gems: 0, wheelSpins: 0),
        .init(day: 3, coins: 1_000, gems: 0, wheelSpins: 0),
        .init(day: 4, coins: 2_000, gems: 0, wheelSpins: 0),
        .init(day: 5, coins: 2_000, gems: 10, wheelSpins: 0),
        .init(day: 6, coins: 4_000, gems: 20, wheelSpins: 0),
        .init(day: 7, coins: 10_000, gems: 10, wheelSpins: 1)
    ]

    static func completedInCurrentCycle(_ streakDay: Int) -> Int {
        guard streakDay > 0 else { return 0 }
        return streakDay % cycleDays
    }

    static func lastClaimedDayInCycle(_ streakDay: Int) -> Int {
        guard streakDay > 0 else { return 0 }
        let mod = streakDay % cycleDays
        return mod == 0 ? cycleDays : mod
    }

    static func nextClaimDay(_ streakDay: Int) -> Int {
        completedInCurrentCycle(streakDay) + 1
    }

    static func canClaimToday(lastClaimEpochSec: TimeInterval, now: TimeInterval = Date().timeIntervalSince1970) -> Bool {
        if lastClaimEpochSec <= 0 { return true }
        return now - lastClaimEpochSec >= claimCooldownMs
    }
}

// MARK: - Shop Catalog (Matches Android ShopModels.kt 1:1 — 16 IAP SKUs + 2 Rewarded Ads)
enum ShopCategory: String, CaseIterable, Identifiable {
    case goldCoins = "GOLD_COINS"
    case gems = "GEMS"
    case specialWeapons = "SPECIAL_WEAPONS"
    case miscellaneous = "MISCELLANEOUS"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .goldCoins: return "Gold Coins"
        case .gems: return "Gems"
        case .specialWeapons: return "Special Weapons"
        case .miscellaneous: return "Extras"
        }
    }

    var subtitle: String {
        switch self {
        case .goldCoins: return "Coin packs & quick refills"
        case .gems: return "Upgrades & special tech"
        case .specialWeapons: return "Mythic gravity & wave cannons"
        case .miscellaneous: return "No-Ads pass & Fortune Wheel"
        }
    }
}

enum PurchaseKind {
    case consumable
    case nonConsumable
    case rewardedAd
}

enum RewardedAdTarget: String {
    case goldCoins100 = "GOLD_COINS_100"
    case gems3 = "GEMS_3"
}

struct ShopProductSpec: Identifiable, Equatable {
    let productId: String
    let category: ShopCategory
    let name: String
    let benefitSummary: String
    let fallbackPriceLabel: String
    let usdPriceCents: Int
    let kind: PurchaseKind
    var adRewardTarget: RewardedAdTarget? = nil
    var coinsGranted: Int = 0
    var gemsGranted: Int = 0
    var wheelSpinsGranted: Int = 0
    var grantsPermanentNoAds: Bool = false
    var grantedWeaponId: String? = nil

    var id: String { productId }
    var isRealMoneyIap: Bool { kind != .rewardedAd }
    var triggersTempAdSuspension: Bool { isRealMoneyIap && !grantsPermanentNoAds && usdPriceCents > 0 && usdPriceCents < 299 }
}

enum ShopCatalog {
    static let goldCoinProducts: [ShopProductSpec] = [
        .init(productId: "ad_reward_coins_100", category: .goldCoins, name: "100 Gold Coins", benefitSummary: "Watch a short video for +100 Gold Coins", fallbackPriceLabel: "Watch Ad", usdPriceCents: 0, kind: .rewardedAd, adRewardTarget: .goldCoins100, coinsGranted: 100),
        .init(productId: "neon_coins_500", category: .goldCoins, name: "500 Gold Coins", benefitSummary: "+500 Gold Coins + 30 min Ad Pause", fallbackPriceLabel: "$0.99", usdPriceCents: 99, kind: .consumable, coinsGranted: 500),
        .init(productId: "neon_coins_2000", category: .goldCoins, name: "2,000 Gold Coins", benefitSummary: "+2,000 Gold Coins + 30 min Ad Pause", fallbackPriceLabel: "$1.99", usdPriceCents: 199, kind: .consumable, coinsGranted: 2_000),
        .init(productId: "neon_coins_10000", category: .goldCoins, name: "10,000 Gold Coins", benefitSummary: "+10,000 Gold Coins", fallbackPriceLabel: "$5.99", usdPriceCents: 599, kind: .consumable, coinsGranted: 10_000),
        .init(productId: "neon_coins_20000", category: .goldCoins, name: "20,000 Gold Coins", benefitSummary: "+20,000 Gold Coins", fallbackPriceLabel: "$10.99", usdPriceCents: 1099, kind: .consumable, coinsGranted: 20_000),
        .init(productId: "neon_coins_50000", category: .goldCoins, name: "50,000 Gold Coins", benefitSummary: "+50,000 Gold Coins • Reserve Pack", fallbackPriceLabel: "$20.00", usdPriceCents: 2000, kind: .consumable, coinsGranted: 50_000)
    ]

    static let gemProducts: [ShopProductSpec] = [
        .init(productId: "ad_reward_gems_3", category: .gems, name: "3 Gems", benefitSummary: "Watch a short video for +3 Gems", fallbackPriceLabel: "Watch Ad", usdPriceCents: 0, kind: .rewardedAd, adRewardTarget: .gems3, gemsGranted: 3),
        .init(productId: "neon_gems_10", category: .gems, name: "10 Gems", benefitSummary: "+10 Gems + 30 min Ad Pause", fallbackPriceLabel: "$0.99", usdPriceCents: 99, kind: .consumable, gemsGranted: 10),
        .init(productId: "neon_gems_20", category: .gems, name: "20 Gems", benefitSummary: "+20 Gems + 30 min Ad Pause", fallbackPriceLabel: "$1.99", usdPriceCents: 199, kind: .consumable, gemsGranted: 20),
        .init(productId: "neon_gems_500", category: .gems, name: "500 Gems", benefitSummary: "+500 Gems", fallbackPriceLabel: "$5.99", usdPriceCents: 599, kind: .consumable, gemsGranted: 500),
        .init(productId: "neon_gems_1000", category: .gems, name: "1,000 Gems", benefitSummary: "+1,000 Gems", fallbackPriceLabel: "$10.00", usdPriceCents: 1000, kind: .consumable, gemsGranted: 1_000),
        .init(productId: "neon_gems_2500", category: .gems, name: "2,500 Gems", benefitSummary: "+2,500 Gems • Tech Core Bundle", fallbackPriceLabel: "$25.00", usdPriceCents: 2500, kind: .consumable, gemsGranted: 2_500)
    ]

    static let specialWeaponProducts: [ShopProductSpec] = [
        .init(productId: "neon_weapon_black_hole", category: .specialWeapons, name: "Black Hole", benefitSummary: "Pushes enemies away and drains their HP continuously", fallbackPriceLabel: "$5.99", usdPriceCents: 599, kind: .nonConsumable, grantedWeaponId: "black_hole"),
        .init(productId: "neon_weapon_wormhole", category: .specialWeapons, name: "Wormhole", benefitSummary: "Pulls & swallows enemies by weight, then launches them back out", fallbackPriceLabel: "$7.99", usdPriceCents: 799, kind: .nonConsumable, grantedWeaponId: "wormhole"),
        .init(productId: "neon_weapon_vortex_engine", category: .specialWeapons, name: "Vortex Engine", benefitSummary: "Ultimate vortex cannon surpassing every standard & stage gun", fallbackPriceLabel: "$4.99", usdPriceCents: 499, kind: .nonConsumable, grantedWeaponId: "vortex_engine"),
        .init(productId: "neon_weapon_ranged_shooter", category: .specialWeapons, name: "Ranged Shooter", benefitSummary: "Fires invisible bullets & angled electronic wave arcs", fallbackPriceLabel: "$5.00", usdPriceCents: 500, kind: .nonConsumable, grantedWeaponId: "ranged_shooter")
    ]

    static let miscProducts: [ShopProductSpec] = [
        .init(productId: "neon_permanent_no_ads", category: .miscellaneous, name: "Permanent No Ads", benefitSummary: "Permanently disables advertisements forever", fallbackPriceLabel: "$2.99", usdPriceCents: 299, kind: .nonConsumable, grantsPermanentNoAds: true),
        .init(productId: "neon_fortune_wheel_x5", category: .miscellaneous, name: "x5 Fortune Wheel", benefitSummary: "Grants exactly 5 individual Fortune Wheel spins", fallbackPriceLabel: "$5.99", usdPriceCents: 599, kind: .consumable, wheelSpinsGranted: 5)
    ]

    static var allProducts: [ShopProductSpec] {
        goldCoinProducts + gemProducts + specialWeaponProducts + miscProducts
    }

    static var storeProductIds: [String] {
        allProducts.filter(\.isRealMoneyIap).map(\.productId)
    }

    static func products(for category: ShopCategory) -> [ShopProductSpec] {
        switch category {
        case .goldCoins: return goldCoinProducts
        case .gems: return gemProducts
        case .specialWeapons: return specialWeaponProducts
        case .miscellaneous: return miscProducts
        }
    }
}

// MARK: - Fortune Wheel Catalog (8 weighted slices summing to 1000 permille)
struct FortuneWheelOutcome: Identifiable, Equatable {
    let number: Int
    let label: String
    let shortValueLabel: String
    let weightPermille: Int
    let coinsGranted: Int
    let gemsGranted: Int
    let spinsGranted: Int
    let color: Color
    var isJackpot: Bool = false
    var isNothing: Bool = false

    var id: Int { number }
}

enum FortuneWheelCatalog {
    static let outcomes: [FortuneWheelOutcome] = [
        .init(number: 1, label: "Jackpot: +2 Spins & +10 Gems", shortValueLabel: "2S+10G", weightPermille: 55, coinsGranted: 0, gemsGranted: 10, spinsGranted: 2, color: .coinGold, isJackpot: true),
        .init(number: 2, label: "+1,500 Gold Coins", shortValueLabel: "1.5K C", weightPermille: 72, coinsGranted: 1_500, gemsGranted: 0, spinsGranted: 0, color: .neonCyan),
        .init(number: 3, label: "+15 Gems", shortValueLabel: "15 G", weightPermille: 91, coinsGranted: 0, gemsGranted: 15, spinsGranted: 0, color: .gemEmerald),
        .init(number: 4, label: "+1 Free Spin", shortValueLabel: "+1 SPIN", weightPermille: 105, coinsGranted: 0, gemsGranted: 0, spinsGranted: 1, color: .plasmaViolet),
        .init(number: 5, label: "+600 Gold Coins", shortValueLabel: "600 C", weightPermille: 127, coinsGranted: 600, gemsGranted: 0, spinsGranted: 0, color: .staminaSky),
        .init(number: 6, label: "+5 Gems", shortValueLabel: "5 G", weightPermille: 150, coinsGranted: 0, gemsGranted: 5, spinsGranted: 0, color: .healthGreen),
        .init(number: 7, label: "+250 Gold Coins", shortValueLabel: "250 C", weightPermille: 180, coinsGranted: 250, gemsGranted: 0, spinsGranted: 0, color: .warningAmber),
        .init(number: 8, label: "No Prize", shortValueLabel: "EMPTY", weightPermille: 220, coinsGranted: 0, gemsGranted: 0, spinsGranted: 0, color: .slateBorder, isNothing: true)
    ]

    static func pickOutcome(permille: Int) -> FortuneWheelOutcome {
        var acc = 0
        for item in outcomes {
            acc += item.weightPermille
            if permille < acc { return item }
        }
        return outcomes.last!
    }
}

// MARK: - Player Upgrades (12 slots — Drive Mode removed and moved to Shop as 50-Gem consumable)
enum PlayerStatType: String, CaseIterable, Identifiable {
    case maxHealth, moveSpeed, staminaRecovery, boost, fieldMagnet, nanoRegen
    case critModule, armorPlating, kineticSurge, phaseEvasion, salvageScanner, cooldownMatrix

    var id: String { rawValue }

    var title: String {
        switch self {
        case .maxHealth: return "Hull Plating"
        case .moveSpeed: return "Servo Speed"
        case .staminaRecovery: return "Stamina Recovery"
        case .boost: return "Thruster Boost"
        case .fieldMagnet: return "Field Magnet"
        case .nanoRegen: return "Nano-Repair Regen"
        case .critModule: return "Optic Crit Module"
        case .armorPlating: return "Reactive Armor"
        case .kineticSurge: return "Kinetic Surge"
        case .phaseEvasion: return "Phase Evasion"
        case .salvageScanner: return "Salvage Scanner"
        case .cooldownMatrix: return "Cooldown Matrix"
        }
    }

    var description: String {
        switch self {
        case .maxHealth: return "Increases max HP (capped at 5,000; overflow becomes armor)."
        case .moveSpeed: return "Raises base movement velocity in combat arenas."
        case .staminaRecovery: return "Speeds up stamina regeneration between boosts."
        case .boost: return "Boosts dash velocity, duration, and cuts stamina cost."
        case .fieldMagnet: return "Expands pickup attraction radius for coins and gems."
        case .nanoRegen: return "Continuously restores HP during combat."
        case .critModule: return "Raises critical hit chance and multiplier."
        case .armorPlating: return "Reduces incoming damage by percentage."
        case .kineticSurge: return "Multiplies weapon damage across all equipped guns."
        case .phaseEvasion: return "Chance to completely dodge incoming hits."
        case .salvageScanner: return "Increases coin and gem loot multipliers."
        case .cooldownMatrix: return "Cuts weapon and tactical cooldowns."
        }
    }

    var icon: String {
        switch self {
        case .maxHealth: return "heart.fill"
        case .moveSpeed: return "speedometer"
        case .staminaRecovery: return "bolt.fill"
        case .boost: return "flame.fill"
        case .fieldMagnet: return "scope"
        case .nanoRegen: return "cross.case.fill"
        case .critModule: return "sparkles"
        case .armorPlating: return "shield.fill"
        case .kineticSurge: return "burst.fill"
        case .phaseEvasion: return "eye.slash.fill"
        case .salvageScanner: return "shippingbox.fill"
        case .cooldownMatrix: return "timer"
        }
    }

    var accent: Color {
        switch self {
        case .maxHealth: return .healthGreen
        case .moveSpeed, .fieldMagnet, .armorPlating: return .neonCyan
        case .staminaRecovery, .boost, .cooldownMatrix: return .staminaSky
        case .nanoRegen: return .gemEmerald
        case .critModule, .salvageScanner: return .coinGold
        case .kineticSurge: return .warningAmber
        case .phaseEvasion: return .plasmaViolet
        }
    }
}

struct UpgradeCostSpec: Equatable {
    let currency: CurrencyType
    let amount: Int
}

struct PlayerUpgradeState: Codable, Equatable {
    static let maxLevel = 11
    static let driveModeChargeGems = 50
    static let driveModeDurationSec: Double = 5.0
    static let driveModePostUseCooldownSec: Double = 2.5
    static let maxHealthCap: Double = 5000

    var levels: [String: Int] = Dictionary(uniqueKeysWithValues: PlayerStatType.allCases.map { ($0.rawValue, 1) })
    var driveCharges: Int = 0

    func level(for stat: PlayerStatType) -> Int {
        min(max(levels[stat.rawValue] ?? 1, 1), Self.maxLevel)
    }

    // 5-Coins (Lv 1->6) / 5-Gems (Lv 6->11) split
    func upgradeCost(for stat: PlayerStatType) -> UpgradeCostSpec {
        let lvl = level(for: stat)
        if lvl >= Self.maxLevel { return .init(currency: .gems, amount: 0) }
        if lvl <= 5 {
            return .init(currency: .coins, amount: 180 + (lvl - 1) * 140)
        } else {
            return .init(currency: .gems, amount: 3 + (lvl - 6) * 2)
        }
    }

    var maxHealth: Double { min(Self.maxHealthCap, 120 + Double(level(for: .maxHealth) - 1) * 480) }
    var moveSpeed: Double { 260 + Double(level(for: .moveSpeed) - 1) * 18 }
    var staminaRecoveryPerSec: Double { 24 + Double(level(for: .staminaRecovery) - 1) * 4.5 }
    var boostStaminaCost: Double { max(14, 34 - Double(level(for: .boost) - 1) * 2.0) }
    var hpRegenPerSec: Double { Double(level(for: .nanoRegen) - 1) * 2.2 }
    var critChance: Double { 0.08 + Double(level(for: .critModule) - 1) * 0.032 }
    var armorReduction: Double { min(0.55, Double(level(for: .armorPlating) - 1) * 0.045) }
    var globalDamageMultiplier: Double { 1.0 + Double(level(for: .kineticSurge) - 1) * 0.08 }
    var evasionChance: Double { min(0.35, Double(level(for: .phaseEvasion) - 1) * 0.03) }
    var lootBonusMultiplier: Double { 1.0 + Double(level(for: .salvageScanner) - 1) * 0.07 }
    var cooldownReduction: Double { min(0.45, Double(level(for: .cooldownMatrix) - 1) * 0.04) }
}

// MARK: - Weapons & Skins
enum WeaponCategory: String, CaseIterable, Identifiable {
    case pistol = "Pistol"
    case smg = "SMG"
    case mg = "MG"
    case shotgun = "Shotgun"
    case rifle = "Rifle"
    case sniper = "Rail"
    var id: String { rawValue }
}

enum WeaponTier: String {
    case standard = "Standard"
    case special = "Special"
    case superSpecial = "Apex"

    var color: Color {
        switch self {
        case .standard: return .neonCyan
        case .special: return .gemEmerald
        case .superSpecial: return .plasmaViolet
        }
    }
}

enum WeaponStatType: String, CaseIterable, Identifiable {
    case fireRate = "Fire Rate"
    case magSize = "Mag Size"
    case damage = "Damage"
    case reloadSpeed = "Reload Speed"
    case recoilControl = "Recoil Control"
    case bulletVelocity = "Bullet Velocity"
    case armorShred = "Armor Shred"
    case critAmplifier = "Crit Amplifier"
    case elementalCharge = "Elemental Charge"
    case targetLock = "Target Lock"
    case specialSkill = "Special Skill"

    var id: String { rawValue }
}

struct WeaponSpec: Identifiable, Equatable {
    let id: String
    let name: String
    let category: WeaponCategory
    let tier: WeaponTier
    let physicsName: String
    let recoilPatternName: String
    let unlockCurrency: CurrencyType
    let unlockCost: Int
    let baseDamage: Double
    let baseFireInterval: Double
    let baseMagSize: Int
    let baseReloadSec: Double
    let accent: Color
    var isRealMoneyWeapon: Bool = false
    var baseUpgradeCoinCost: Int = 165

    func damage(level: Int) -> Double { baseDamage * (1 + Double(level - 1) * 0.14) }
    func fireInterval(level: Int) -> Double { max(0.045, baseFireInterval * pow(0.95, Double(level - 1))) }
    func magSize(level: Int) -> Int { baseMagSize + (level - 1) * max(1, baseMagSize / 8) }
    func reloadSec(level: Int) -> Double { max(0.4, baseReloadSec * pow(0.94, Double(level - 1))) }

    // 5-Coins (Lv 1->6) / 5-Gems (Lv 6->11) split
    func upgradeCost(level: Int) -> UpgradeCostSpec {
        if level >= 11 { return .init(currency: .gems, amount: 0) }
        if level <= 5 {
            return .init(currency: .coins, amount: baseUpgradeCoinCost + (level - 1) * 125)
        } else {
            return .init(currency: .gems, amount: 3 + (level - 6) * 2)
        }
    }
}

struct WeaponUpgradeLevels: Codable, Equatable {
    static let maxStatLevel = 11
    static let statCount = WeaponStatType.allCases.count
    static let maxTotalLevel = maxStatLevel * statCount

    var unlocked: Bool
    var stats: [String: Int] = Dictionary(uniqueKeysWithValues: WeaponStatType.allCases.map { ($0.rawValue, 1) })

    func level(for stat: WeaponStatType) -> Int {
        min(max(stats[stat.rawValue] ?? 1, 1), Self.maxStatLevel)
    }

    var totalLevel: Int { WeaponStatType.allCases.reduce(0) { $0 + level(for: $1) } }
    var isFullyUpgraded: Bool { totalLevel >= Self.maxTotalLevel }
}

enum WeaponCatalog {
    static let weapons: [WeaponSpec] = [
        .init(id: "pulse_pistol", name: "Pulse Pistol", category: .pistol, tier: .standard, physicsName: "Kinetic", recoilPatternName: "Vertical Tight", unlockCurrency: .coins, unlockCost: 0, baseDamage: 24, baseFireInterval: 0.24, baseMagSize: 16, baseReloadSec: 1.1, accent: .neonCyan),
        .init(id: "vector_sidearm", name: "Vector Sidearm", category: .pistol, tier: .standard, physicsName: "Burst", recoilPatternName: "Micro Climb", unlockCurrency: .coins, unlockCost: 410, baseDamage: 29, baseFireInterval: 0.19, baseMagSize: 18, baseReloadSec: 1.0, accent: .staminaSky),
        .init(id: "volt_smg", name: "Volt SMG", category: .smg, tier: .standard, physicsName: "Arc Rapid", recoilPatternName: "Zig-Zag", unlockCurrency: .coins, unlockCost: 580, baseDamage: 18, baseFireInterval: 0.095, baseMagSize: 34, baseReloadSec: 1.35, accent: .neonCyan),
        .init(id: "viper_smg", name: "Viper SMG", category: .smg, tier: .standard, physicsName: "Plasma Needle", recoilPatternName: "Sweeping S", unlockCurrency: .coins, unlockCost: 650, baseDamage: 21, baseFireInterval: 0.085, baseMagSize: 40, baseReloadSec: 1.25, accent: .gemEmerald),
        .init(id: "breacher_shotgun", name: "Breacher Shotgun", category: .shotgun, tier: .standard, physicsName: "Spread Pellets", recoilPatternName: "Heavy Kick", unlockCurrency: .coins, unlockCost: 780, baseDamage: 68, baseFireInterval: 0.65, baseMagSize: 8, baseReloadSec: 1.8, accent: .warningAmber),
        .init(id: "tempest_mg", name: "Tempest MG", category: .mg, tier: .standard, physicsName: "Suppressive", recoilPatternName: "Wide Arc", unlockCurrency: .coins, unlockCost: 1120, baseDamage: 28, baseFireInterval: 0.09, baseMagSize: 80, baseReloadSec: 2.3, accent: .coinGold),
        .init(id: "aegis_rifle", name: "Aegis Rifle", category: .rifle, tier: .standard, physicsName: "Precision Pulse", recoilPatternName: "Controlled T", unlockCurrency: .coins, unlockCost: 1450, baseDamage: 42, baseFireInterval: 0.15, baseMagSize: 28, baseReloadSec: 1.45, accent: .neonCyan),
        .init(id: "rail_lance", name: "Rail Lance", category: .sniper, tier: .special, physicsName: "Piercing Rail", recoilPatternName: "Zero Drift", unlockCurrency: .gems, unlockCost: 120, baseDamage: 135, baseFireInterval: 0.85, baseMagSize: 6, baseReloadSec: 1.9, accent: .gemEmerald),
        .init(id: "omega_singularity", name: "Omega Singularity", category: .rifle, tier: .special, physicsName: "Void Core", recoilPatternName: "Stabilized", unlockCurrency: .gems, unlockCost: 260, baseDamage: 88, baseFireInterval: 0.22, baseMagSize: 24, baseReloadSec: 1.6, accent: .plasmaViolet),
        .init(id: "black_hole", name: "Black Hole", category: .sniper, tier: .superSpecial, physicsName: "Repulsor Drain", recoilPatternName: "Gravity Lock", unlockCurrency: .gems, unlockCost: 0, baseDamage: 185, baseFireInterval: 0.55, baseMagSize: 12, baseReloadSec: 1.7, accent: .plasmaViolet, isRealMoneyWeapon: true),
        .init(id: "wormhole", name: "Wormhole", category: .shotgun, tier: .superSpecial, physicsName: "Vortex Swallow", recoilPatternName: "Singularity", unlockCurrency: .gems, unlockCost: 0, baseDamage: 210, baseFireInterval: 0.62, baseMagSize: 10, baseReloadSec: 1.85, accent: .gemEmerald, isRealMoneyWeapon: true),
        .init(id: "vortex_engine", name: "Vortex Engine", category: .mg, tier: .superSpecial, physicsName: "Cyclone Beam", recoilPatternName: "Apex Core", unlockCurrency: .gems, unlockCost: 0, baseDamage: 145, baseFireInterval: 0.11, baseMagSize: 90, baseReloadSec: 1.5, accent: .coinGold, isRealMoneyWeapon: true),
        .init(id: "ranged_shooter", name: "Ranged Shooter", category: .rifle, tier: .superSpecial, physicsName: "Arc Wave", recoilPatternName: "Phase Zero", unlockCurrency: .gems, unlockCost: 0, baseDamage: 160, baseFireInterval: 0.19, baseMagSize: 32, baseReloadSec: 1.2, accent: .neonCyan, isRealMoneyWeapon: true)
    ]

    static func byId(_ id: String) -> WeaponSpec {
        weapons.first { $0.id == id } ?? weapons[0]
    }
}

struct SkinSpec: Identifiable, Equatable {
    let id: String
    let name: String
    let styleLabel: String
    let primaryColor: Color
    let secondaryColor: Color
    let cost: Int
    let currency: CurrencyType
}

enum SkinCatalog {
    static let playerSkins: [SkinSpec] = [
        .init(id: "default", name: "Neon Striker", styleLabel: "Hex Core", primaryColor: .neonCyan, secondaryColor: .gunmetalDark, cost: 0, currency: .coins),
        .init(id: "phantom_hex", name: "Phantom Hex", styleLabel: "Diamond", primaryColor: .plasmaViolet, secondaryColor: .voidBlack, cost: 450, currency: .coins),
        .init(id: "solar_aegis", name: "Solar Aegis", styleLabel: "Chevron", primaryColor: .coinGold, secondaryColor: .coinGoldDark, cost: 900, currency: .coins),
        .init(id: "emerald_vanguard", name: "Emerald Core", styleLabel: "Prism", primaryColor: .gemEmerald, secondaryColor: .gemEmeraldDark, cost: 35, currency: .gems),
        .init(id: "crimson_apex", name: "Crimson Apex", styleLabel: "Blade", primaryColor: .dangerCrimson, secondaryColor: .gunmetalDark, cost: 65, currency: .gems)
    ]

    static let gunSkins: [SkinSpec] = [
        .init(id: "default", name: "Factory Steel", styleLabel: "Matte", primaryColor: .slateBorder, secondaryColor: .neonCyan, cost: 0, currency: .coins),
        .init(id: "cyber_mint", name: "Cyber Mint", styleLabel: "Pulse", primaryColor: .gemEmerald, secondaryColor: .gunmetalDark, cost: 350, currency: .coins),
        .init(id: "solar_gilded", name: "Solar Gilded", styleLabel: "Chrome", primaryColor: .coinGold, secondaryColor: .warningAmber, cost: 750, currency: .coins),
        .init(id: "void_prism", name: "Void Prism", styleLabel: "Holo", primaryColor: .plasmaViolet, secondaryColor: .neonCyan, cost: 25, currency: .gems)
    ]
}

// MARK: - Story Stages, Cutscenes & Custom Rooms
struct StageSpec: Identifiable, Equatable {
    let id: Int
    let code: String
    let chapter: String
    let title: String
    let loreBriefing: String
    let coinReward: Int
    let firstClearGemReward: Int
    let repeatGemReward: Int
    let themeColor: Color
    let introFilm: CutsceneFilmSpec?
}

struct CutsceneScene: Identifiable, Equatable {
    let id = UUID()
    let sceneCode: String
    let speaker: String
    let title: String
    let dialogue: String
    let accent: Color
}

struct CutsceneFilmSpec: Identifiable, Equatable {
    let id: String
    let title: String
    let subtitle: String
    let accent: Color
    let scenes: [CutsceneScene]
}

enum StageCatalog {
    static let stages: [StageSpec] = {
        let acts: [(String, Color, [(String, String)])] = [
            ("Act I — Outer Breach", .neonCyan, [
                ("Docking Ring", "Breach the silent orbital gate and restore telemetry."),
                ("Relay Trench", "Clear drone interceptors blocking the uplink."),
                ("Cryo Conduit", "Push through frost vents toward the reactor shaft."),
                ("Cargo Spire", "Neutralize heavy turrets guarding the lift."),
                ("Perimeter Core", "Secure the breach point to unlock LAN Co-op.")
            ]),
            ("Act II — Neon Foundry", .gemEmerald, [
                ("Smelter Deck", "Navigate molten conduits swarming with raiders."),
                ("Assembly Line", "Disrupt autonomous chassis fabrication."),
                ("Arc Foundry", "Disable twin power relays before overload."),
                ("Prism Vault", "Hold the crystal chamber against wave surges."),
                ("Foundry Warden", "Defeat the industrial sentinel defending Sector 10.")
            ]),
            ("Act III — Void Horizon", .plasmaViolet, [
                ("Null Corridor", "Gravity anomalies twist incoming projectiles."),
                ("Echo Spire", "Track phase-shifting rangers through static fog."),
                ("Event Rim", "Clear the perimeter around the singularity dish."),
                ("Dark Array", "Overload the shield emitters under fire."),
                ("Rift Gate", "Hold the bridge as the horizon destabilizes."),
                ("Singularity Throne", "Confront the mid-campaign anomaly guardian.")
            ]),
            ("Act IV — Apex Endgame", .dangerCrimson, [
                ("Obsidian Citadel", "Breach the inner fortress walls."),
                ("Hyper Core", "Survive amplified plasma bursts in the vault."),
                ("Starlight Nexus", "Push past elite hunter formations."),
                ("Black Hole", "Final confrontation at the edge of spacetime.")
            ])
        ]
        var list: [StageSpec] = []
        var idx = 1
        for (chapter, color, entries) in acts {
            for (title, lore) in entries {
                let code = String(format: "SEC-%02d", idx)
                let film = CutsceneFilmSpec(
                    id: "film_\(idx)",
                    title: "\(code): \(title)",
                    subtitle: chapter,
                    accent: color,
                    scenes: [
                        .init(sceneCode: "S1", speaker: "DIRECTOR VEX", title: title, dialogue: lore, accent: color),
                        .init(sceneCode: "S2", speaker: "CORE TELEMETRY", title: "Threat Advisory", dialogue: "Hostile signatures rising across \(code). Weapons free, operative.", accent: .warningAmber)
                    ]
                )
                list.append(StageSpec(
                    id: idx,
                    code: code,
                    chapter: chapter,
                    title: title,
                    loreBriefing: lore,
                    coinReward: 150 + idx * 45,
                    firstClearGemReward: 5 + idx / 2,
                    repeatGemReward: 2,
                    themeColor: color,
                    introFilm: film
                ))
                idx += 1
            }
        }
        return list
    }()
}

struct StageProgress: Codable, Equatable {
    var unlocked: Bool
    var completed: Bool = false
    var bestStars: Int = 0
}

enum RoomThemePreset: String, CaseIterable, Identifiable, Codable {
    case neonGrid = "Neon Grid"
    case genesisEmerald = "Emerald Core"
    case plasmaVoid = "Plasma Void"
    case crimsonForge = "Crimson Forge"
    var id: String { rawValue }

    var accent: Color {
        switch self {
        case .neonGrid: return .neonCyan
        case .genesisEmerald: return .gemEmerald
        case .plasmaVoid: return .plasmaViolet
        case .crimsonForge: return .dangerCrimson
        }
    }
}

struct GridPoint: Hashable, Codable {
    var col: Int
    var row: Int
}

struct CustomRoomSpec: Identifiable, Equatable, Codable {
    var id: String = UUID().uuidString
    var name: String = "Tactical Arena"
    var theme: RoomThemePreset = .neonGrid
    var waveCount: Int = 4
    var enemiesPerWave: Int = 6
    var isInfiniteWaves: Bool = false
    var playerSpawn: GridPoint = .init(col: 2, row: 5)
    var blocks: Set<GridPoint> = [.init(col: 6, row: 3), .init(col: 6, row: 4), .init(col: 10, row: 6), .init(col: 10, row: 7)]
    var portals: Set<GridPoint> = [.init(col: 13, row: 2), .init(col: 13, row: 8)]
}

// MARK: - Loading Scene State
enum LoadingMode: Equatable {
    case boot
    case deploy
}

struct LoadingSceneState: Equatable {
    var mode: LoadingMode
    var title: String
    var subtitle: String
    var progress: Double
    var accent: Color
    var tipTitle: String
    var tipDetail: String
}

enum LoadingTips {
    static let all: [(String, String)] = [
        ("Shop Drive Mode", "Drive Mode charges cost 50 Gems in the Shop. Each burst lasts 5 seconds with a 2.5s post-use cooldown."),
        ("5-Coins / 5-Gems Split", "Every weapon and pilot stat upgrades with Coins from Lv 1→6, then Gems from Lv 6→11."),
        ("256-Bit LAN Keys", "Hosted LAN rooms generate a unique 256-bit shared key verified via HMAC-SHA256—never broadcast over Wi-Fi."),
        ("7-Day Reset", "Claiming Day 7 awards a Fortune Wheel spin and resets your Daily Rewards cycle cleanly back to Day 1.")
    ]
}

// MARK: - LAN Lobby Models
enum LanRole: Equatable {
    case none
    case host
    case client
}

struct LanDiscoveredRoom: Identifiable, Equatable {
    let id: String
    let roomName: String
    let hostName: String
    let hostAddress: String
    let port: Int
    let playerCount: Int
    let maxPlayers: Int
}

struct LanChatMessage: Identifiable, Equatable {
    let id = UUID()
    let sender: String
    let text: String
    let isSystem: Bool
}
