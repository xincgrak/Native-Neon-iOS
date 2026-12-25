package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class EnemyKind(
    val displayName: String,
    val baseHp: Float,
    val speed: Float,
    val radius: Float,
    val contactDamage: Float,
    val coinDrop: Int,
    val gemChance: Float,
    val color: Color,
    val shootsProjectiles: Boolean = false
) {
    SWARMER(
        displayName = "Nano-Swarmer",
        baseHp = 32f,
        speed = 165f,
        radius = 15f,
        contactDamage = 10f,
        coinDrop = 10,
        gemChance = 0.03f,
        color = Color(0xFFFB7185)
    ),
    GRUNT(
        displayName = "Striker Drone",
        baseHp = 65f,
        speed = 112f,
        radius = 20f,
        contactDamage = 14f,
        coinDrop = 18,
        gemChance = 0.06f,
        color = Color(0xFFF97316)
    ),
    RANGER(
        displayName = "Plasma Ranger",
        baseHp = 58f,
        speed = 92f,
        radius = 19f,
        contactDamage = 12f,
        coinDrop = 24,
        gemChance = 0.10f,
        color = Color(0xFFA855F7),
        shootsProjectiles = true
    ),
    SHIELD_BRUTE(
        displayName = "Aegis Brute",
        baseHp = 165f,
        speed = 76f,
        radius = 27f,
        contactDamage = 22f,
        coinDrop = 36,
        gemChance = 0.16f,
        color = Color(0xFF38BDF8)
    ),
    BOMBER(
        displayName = "Volatile Core",
        baseHp = 48f,
        speed = 150f,
        radius = 18f,
        contactDamage = 30f,
        coinDrop = 22,
        gemChance = 0.12f,
        color = Color(0xFFFACC15)
    ),
    APEX_BOSS(
        displayName = "Apex Warden",
        baseHp = 780f,
        speed = 82f,
        radius = 40f,
        contactDamage = 28f,
        coinDrop = 160,
        gemChance = 1.0f,
        color = Color(0xFFEF4444),
        shootsProjectiles = true
    ),
    WHITE_HOLE(
        displayName = "White Hole",
        baseHp = 1120f,
        speed = 95f,
        radius = 44f,
        contactDamage = 34f,
        coinDrop = 240,
        gemChance = 1.0f,
        color = Color(0xFFE0F2FE),
        shootsProjectiles = true
    )
}

data class ArenaObstacle(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class WaveConfig(
    val waveNumber: Int,
    val spawns: Map<EnemyKind, Int>,
    val spawnIntervalSec: Float = 0.85f
)

data class StageSpec(
    val id: Int,
    val code: String,
    val chapter: String,
    val title: String,
    val subtitle: String,
    val loreBriefing: String = "",
    val themeColor: Color,
    val recommendedPower: Int,
    val coinReward: Int,
    val firstClearGemReward: Int,
    val repeatGemReward: Int,
    val enemyHpMultiplier: Float = 1.0f,
    val enemySpeedMultiplier: Float = 1.0f,
    val introCutsceneId: String? = null,
    val obstacles: List<ArenaObstacle>,
    val waves: List<WaveConfig>,
    val isInfiniteWaves: Boolean = false
)

enum class ChallengeMutator(
    val id: String,
    val label: String,
    val description: String,
    val bonusMultiplier: Float
) {
    NO_MEDKIT_DROPS(
        id = "no_medkits",
        label = "No Medkits",
        description = "Enemies never drop health packs.",
        bonusMultiplier = 0.30f
    ),
    TINY_MAGS(
        id = "tiny_mags",
        label = "Compact Mags",
        description = "Magazine capacity reduced by 35%.",
        bonusMultiplier = 0.25f
    ),
    HYPER_FIRE(
        id = "hyper_fire",
        label = "Overclocked Fire",
        description = "+45% weapon fire rate, +25% enemy speed.",
        bonusMultiplier = 0.20f
    ),
    SWARM_SURGE(
        id = "swarm_surge",
        label = "Swarm Surge",
        description = "+40% more enemies per wave.",
        bonusMultiplier = 0.35f
    ),
    VOLATILE_FOES(
        id = "volatile_foes",
        label = "Volatile Foes",
        description = "Defeated enemies detonate in a small blast.",
        bonusMultiplier = 0.30f
    )
}

data class PresetChallengeSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val enemyHpMultiplier: Float,
    val enemySpeedMultiplier: Float,
    val waveCount: Int,
    val mutators: Set<ChallengeMutator>,
    val coinBounty: Int,
    val gemBounty: Int,
    val accentColor: Color
)

data class CustomChallengeConfig(
    val enemyHpScale: Float = 1.25f,
    val enemySpeedScale: Float = 1.2f,
    val waveCount: Int = 4,
    val mutators: Set<ChallengeMutator> = emptySet()
) {
    val rewardMultiplier: Float
        get() {
            val hpBonus = (enemyHpScale - 1f).coerceAtLeast(0f) * 0.6f
            val speedBonus = (enemySpeedScale - 1f).coerceAtLeast(0f) * 0.7f
            val waveBonus = (waveCount - 3).coerceAtLeast(0) * 0.18f
            val mutatorBonus = mutators.sumOf { it.bonusMultiplier.toDouble() }.toFloat()
            return 1f + hpBonus + speedBonus + waveBonus + mutatorBonus
        }

    val estimatedCoins: Int
        get() = (180 * rewardMultiplier * (waveCount / 3f)).toInt()

    val estimatedGems: Int
        get() = (2 + (rewardMultiplier * 2.2f).toInt() + (waveCount / 3)).coerceAtLeast(2)
}

object StageCatalog {
    const val ARENA_WIDTH = 1200f
    const val ARENA_HEIGHT = 1600f

    val stages: List<StageSpec> = listOf(
        // === CHAPTER I: NEON OUTSKIRTS (SEC-01 .. SEC-04) ===
        StageSpec(
            id = 1,
            code = "SEC-01",
            chapter = "Act I: Neon Outskirts",
            title = "Neon Courtyard",
            subtitle = "Clear perimeter scout drones in open cover.",
            loreBriefing = "The city's rain-slicked outer plaza fell silent ten minutes ago. Break the forward swarm spearhead to trace where the rogue signal originated.",
            themeColor = Color(0xFF22D3EE),
            recommendedPower = 1,
            coinReward = 150,
            firstClearGemReward = 5,
            repeatGemReward = 1,
            introCutsceneId = "dialog_sec_01",
            obstacles = listOf(
                ArenaObstacle(280f, 440f, 140f, 90f),
                ArenaObstacle(780f, 440f, 140f, 90f),
                ArenaObstacle(510f, 1020f, 180f, 90f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 5, EnemyKind.GRUNT to 2), 0.9f),
                WaveConfig(2, mapOf(EnemyKind.SWARMER to 6, EnemyKind.GRUNT to 4), 0.8f),
                WaveConfig(3, mapOf(EnemyKind.GRUNT to 5, EnemyKind.RANGER to 2), 0.75f)
            )
        ),
        StageSpec(
            id = 2,
            code = "SEC-02",
            chapter = "Act I: Neon Outskirts",
            title = "Foundry Core",
            subtitle = "Rangers & Brutes defend central smelter pillars.",
            loreBriefing = "Courtyard telemetry pointed straight to this automated forge. Shut down the drone assembly smelters guarded by heavy Shield Brutes.",
            themeColor = Color(0xFFF59E0B),
            recommendedPower = 2,
            coinReward = 230,
            firstClearGemReward = 7,
            repeatGemReward = 2,
            introCutsceneId = "dialog_sec_02",
            obstacles = listOf(
                ArenaObstacle(260f, 380f, 130f, 160f),
                ArenaObstacle(810f, 380f, 130f, 160f),
                ArenaObstacle(260f, 1060f, 130f, 160f),
                ArenaObstacle(810f, 1060f, 130f, 160f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 5, EnemyKind.RANGER to 3), 0.8f),
                WaveConfig(2, mapOf(EnemyKind.SWARMER to 8, EnemyKind.SHIELD_BRUTE to 2), 0.75f),
                WaveConfig(3, mapOf(EnemyKind.GRUNT to 6, EnemyKind.RANGER to 4, EnemyKind.SHIELD_BRUTE to 2), 0.7f)
            )
        ),
        StageSpec(
            id = 3,
            code = "SEC-03",
            chapter = "Act I: Neon Outskirts",
            title = "Cryo Conduit",
            subtitle = "Fast Volatile Cores rush through narrow corridors.",
            loreBriefing = "With the Foundry dark, thermal relays routed emergency power into the coolant tunnels. Volatile Cores are detonating locks to stall your pursuit.",
            themeColor = Color(0xFF38BDF8),
            recommendedPower = 3,
            coinReward = 320,
            firstClearGemReward = 9,
            repeatGemReward = 2,
            introCutsceneId = "dialog_sec_03",
            obstacles = listOf(
                ArenaObstacle(500f, 320f, 200f, 110f),
                ArenaObstacle(220f, 740f, 200f, 110f),
                ArenaObstacle(780f, 740f, 200f, 110f),
                ArenaObstacle(500f, 1160f, 200f, 110f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 8, EnemyKind.BOMBER to 3), 0.75f),
                WaveConfig(2, mapOf(EnemyKind.RANGER to 5, EnemyKind.BOMBER to 4, EnemyKind.SHIELD_BRUTE to 2), 0.7f),
                WaveConfig(3, mapOf(EnemyKind.SWARMER to 10, EnemyKind.RANGER to 5, EnemyKind.SHIELD_BRUTE to 3), 0.65f),
                WaveConfig(4, mapOf(EnemyKind.BOMBER to 6, EnemyKind.SHIELD_BRUTE to 4, EnemyKind.RANGER to 4), 0.65f)
            )
        ),
        StageSpec(
            id = 4,
            code = "SEC-04",
            chapter = "Act I: Neon Outskirts",
            title = "Reactor Vault",
            subtitle = "Heavy armored squads & Warden guard the vault.",
            loreBriefing = "The conduit terminates inside the city's primary Gem-Reactor Vault. Defeat the first Apex Warden to unlock deep-grid coordinates.",
            themeColor = Color(0xFFA855F7),
            recommendedPower = 4,
            coinReward = 450,
            firstClearGemReward = 12,
            repeatGemReward = 3,
            introCutsceneId = "dialog_sec_04",
            obstacles = listOf(
                ArenaObstacle(340f, 460f, 110f, 220f),
                ArenaObstacle(750f, 460f, 110f, 220f),
                ArenaObstacle(340f, 920f, 110f, 220f),
                ArenaObstacle(750f, 920f, 110f, 220f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 7, EnemyKind.RANGER to 5, EnemyKind.BOMBER to 3), 0.7f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 4, EnemyKind.RANGER to 6), 0.65f),
                WaveConfig(3, mapOf(EnemyKind.SWARMER to 12, EnemyKind.BOMBER to 5, EnemyKind.SHIELD_BRUTE to 4), 0.6f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 1, EnemyKind.GRUNT to 4, EnemyKind.RANGER to 4), 0.7f)
            )
        ),

        // === CHAPTER II: UNDERGROUND NETWORK (SEC-05 .. SEC-08) ===
        StageSpec(
            id = 5,
            code = "SEC-05",
            chapter = "Act II: Shadow Grid",
            title = "Obsidian Spire",
            subtitle = "Relentless elite waves. Master Boost & Stamina recovery.",
            loreBriefing = "Broker Nyx traced the Reactor Vault uplink beneath the crust to the Shadow Grid. Armored squads here are reinforced and guarded by dual Wardens.",
            themeColor = Color(0xFF10F4B2),
            recommendedPower = 5,
            coinReward = 620,
            firstClearGemReward = 15,
            repeatGemReward = 4,
            enemyHpMultiplier = 1.15f,
            introCutsceneId = "dialog_sec_05",
            obstacles = listOf(
                ArenaObstacle(220f, 350f, 150f, 120f),
                ArenaObstacle(830f, 350f, 150f, 120f),
                ArenaObstacle(530f, 740f, 140f, 140f),
                ArenaObstacle(220f, 1130f, 150f, 120f),
                ArenaObstacle(830f, 1130f, 150f, 120f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 12, EnemyKind.RANGER to 6, EnemyKind.BOMBER to 4), 0.6f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 5, EnemyKind.RANGER to 6, EnemyKind.BOMBER to 4), 0.6f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 1, EnemyKind.SHIELD_BRUTE to 3, EnemyKind.SWARMER to 8), 0.65f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 1, EnemyKind.RANGER to 7, EnemyKind.BOMBER to 5), 0.6f)
            )
        ),
        StageSpec(
            id = 6,
            code = "SEC-06",
            chapter = "Act II: Shadow Grid",
            title = "Apex Citadel",
            subtitle = "Twin Apex Wardens & elite escorts.",
            loreBriefing = "Your breach of Obsidian Spire triggered Citadel Lockdown. Two Apex Wardens deploy simultaneously to crush infiltrators.",
            themeColor = Color(0xFFEF4444),
            recommendedPower = 6,
            coinReward = 820,
            firstClearGemReward = 18,
            repeatGemReward = 5,
            enemyHpMultiplier = 1.25f,
            introCutsceneId = "dialog_sec_06",
            obstacles = listOf(
                ArenaObstacle(300f, 400f, 120f, 120f),
                ArenaObstacle(780f, 400f, 120f, 120f),
                ArenaObstacle(300f, 1080f, 120f, 120f),
                ArenaObstacle(780f, 1080f, 120f, 120f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 10, EnemyKind.RANGER to 6, EnemyKind.BOMBER to 5), 0.55f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 6, EnemyKind.RANGER to 8, EnemyKind.SWARMER to 12), 0.55f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 1, EnemyKind.SHIELD_BRUTE to 4, EnemyKind.BOMBER to 6), 0.6f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.RANGER to 6, EnemyKind.SWARMER to 10), 0.6f)
            )
        ),
        StageSpec(
            id = 7,
            code = "SEC-07",
            chapter = "Act II: Shadow Grid",
            title = "Laser Refinery",
            subtitle = "High-speed Ranger crossfire across narrow lanes.",
            loreBriefing = "Every drone in the Shadow Grid draws plasma cells from this subterranean refinery. Cut their fuel supply behind the barrier lanes.",
            themeColor = Color(0xFFF97316),
            recommendedPower = 7,
            coinReward = 960,
            firstClearGemReward = 20,
            repeatGemReward = 5,
            enemyHpMultiplier = 1.35f,
            enemySpeedMultiplier = 1.08f,
            introCutsceneId = "dialog_sec_07",
            obstacles = listOf(
                ArenaObstacle(240f, 520f, 260f, 70f),
                ArenaObstacle(700f, 520f, 260f, 70f),
                ArenaObstacle(240f, 1010f, 260f, 70f),
                ArenaObstacle(700f, 1010f, 260f, 70f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.RANGER to 9, EnemyKind.SWARMER to 12), 0.58f),
                WaveConfig(2, mapOf(EnemyKind.BOMBER to 8, EnemyKind.SHIELD_BRUTE to 5, EnemyKind.RANGER to 6), 0.56f),
                WaveConfig(3, mapOf(EnemyKind.GRUNT to 12, EnemyKind.RANGER to 9, EnemyKind.SHIELD_BRUTE to 4), 0.55f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 1, EnemyKind.RANGER to 10, EnemyKind.BOMBER to 6), 0.55f)
            )
        ),
        StageSpec(
            id = 8,
            code = "SEC-08",
            chapter = "Act II: Shadow Grid",
            title = "Mag-Rail Subway",
            subtitle = "Subterranean convoy tunnel swarming with Brutes.",
            loreBriefing = "With the Refinery blown open, the only route upward to the Orbital Elevator runs down this high-speed Mag-Rail cargo line.",
            themeColor = Color(0xFF60A5FA),
            recommendedPower = 8,
            coinReward = 1120,
            firstClearGemReward = 22,
            repeatGemReward = 6,
            enemyHpMultiplier = 1.45f,
            enemySpeedMultiplier = 1.10f,
            introCutsceneId = "dialog_sec_08",
            obstacles = listOf(
                ArenaObstacle(460f, 260f, 280f, 95f),
                ArenaObstacle(460f, 740f, 280f, 120f),
                ArenaObstacle(460f, 1245f, 280f, 95f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SHIELD_BRUTE to 6, EnemyKind.SWARMER to 14), 0.56f),
                WaveConfig(2, mapOf(EnemyKind.BOMBER to 8, EnemyKind.GRUNT to 12, EnemyKind.RANGER to 8), 0.54f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.SHIELD_BRUTE to 5), 0.6f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.BOMBER to 8, EnemyKind.RANGER to 8), 0.54f)
            )
        ),

        // === CHAPTER III: ORBITAL CITADEL (SEC-09 .. SEC-12) ===
        StageSpec(
            id = 9,
            code = "SEC-09",
            chapter = "Act III: Orbital Citadel",
            title = "Skyline Elevator",
            subtitle = "Zero-cover sprint up the orbital ascent shaft.",
            loreBriefing = "Boarding the Mag-Rail launched you onto the Orbital Elevator platform. Minimal cover awaits as aerial swarms dive from above.",
            themeColor = Color(0xFFC084FC),
            recommendedPower = 9,
            coinReward = 1320,
            firstClearGemReward = 25,
            repeatGemReward = 6,
            enemyHpMultiplier = 1.60f,
            enemySpeedMultiplier = 1.14f,
            introCutsceneId = "dialog_sec_09",
            obstacles = listOf(
                ArenaObstacle(200f, 750f, 140f, 140f),
                ArenaObstacle(860f, 750f, 140f, 140f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 16, EnemyKind.RANGER to 9), 0.52f),
                WaveConfig(2, mapOf(EnemyKind.BOMBER to 10, EnemyKind.SHIELD_BRUTE to 6), 0.52f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.GRUNT to 12, EnemyKind.RANGER to 8), 0.54f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.SHIELD_BRUTE to 6, EnemyKind.BOMBER to 8), 0.52f)
            )
        ),
        StageSpec(
            id = 10,
            code = "SEC-10",
            chapter = "Act III: Orbital Citadel",
            title = "Ion Array Deck",
            subtitle = "Plasma grids amplify armored Warden squads.",
            loreBriefing = "Docking at the Orbital Citadel puts you inside the Ion Array relay bridge. Disable their plasma amplifiers while evading three Wardens.",
            themeColor = Color(0xFF2DD4BF),
            recommendedPower = 10,
            coinReward = 1520,
            firstClearGemReward = 28,
            repeatGemReward = 7,
            enemyHpMultiplier = 1.75f,
            enemySpeedMultiplier = 1.16f,
            introCutsceneId = "dialog_sec_10",
            obstacles = listOf(
                ArenaObstacle(260f, 340f, 110f, 180f),
                ArenaObstacle(830f, 340f, 110f, 180f),
                ArenaObstacle(545f, 730f, 110f, 140f),
                ArenaObstacle(260f, 1080f, 110f, 180f),
                ArenaObstacle(830f, 1080f, 110f, 180f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.RANGER to 11, EnemyKind.SHIELD_BRUTE to 6), 0.50f),
                WaveConfig(2, mapOf(EnemyKind.SWARMER to 18, EnemyKind.BOMBER to 9), 0.50f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.RANGER to 10, EnemyKind.SHIELD_BRUTE to 6), 0.52f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.BOMBER to 8), 0.55f)
            )
        ),
        StageSpec(
            id = 11,
            code = "SEC-11",
            chapter = "Act III: Orbital Citadel",
            title = "Shattered Hangar",
            subtitle = "Breached docking bay flooded with Volatile Cores.",
            loreBriefing = "Shattering the Ion Array blew the docking airlocks wide open. Cargo bays are spilling Volatile Cores straight toward Orbital Command.",
            themeColor = Color(0xFFF43F5E),
            recommendedPower = 11,
            coinReward = 1750,
            firstClearGemReward = 32,
            repeatGemReward = 8,
            enemyHpMultiplier = 1.90f,
            enemySpeedMultiplier = 1.18f,
            introCutsceneId = "dialog_sec_11",
            obstacles = listOf(
                ArenaObstacle(180f, 400f, 190f, 100f),
                ArenaObstacle(830f, 400f, 190f, 100f),
                ArenaObstacle(500f, 760f, 200f, 100f),
                ArenaObstacle(180f, 1120f, 190f, 100f),
                ArenaObstacle(830f, 1120f, 190f, 100f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.BOMBER to 12, EnemyKind.SWARMER to 16), 0.48f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 8, EnemyKind.RANGER to 12), 0.48f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.BOMBER to 10, EnemyKind.GRUNT to 14), 0.50f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.RANGER to 10, EnemyKind.SHIELD_BRUTE to 6), 0.50f)
            )
        ),
        StageSpec(
            id = 12,
            code = "SEC-12",
            chapter = "Act III: Orbital Citadel",
            title = "Orbital Command",
            subtitle = "Break the Orbital Overlord defense ring.",
            loreBriefing = "The Citadel's nerve center sits behind four reinforced Command pillars. Seize its mainframe to uncover the true Singularity source.",
            themeColor = Color(0xFFFBBF24),
            recommendedPower = 12,
            coinReward = 2000,
            firstClearGemReward = 36,
            repeatGemReward = 9,
            enemyHpMultiplier = 2.05f,
            enemySpeedMultiplier = 1.20f,
            introCutsceneId = "dialog_sec_12",
            obstacles = listOf(
                ArenaObstacle(320f, 420f, 140f, 140f),
                ArenaObstacle(740f, 420f, 140f, 140f),
                ArenaObstacle(320f, 1040f, 140f, 140f),
                ArenaObstacle(740f, 1040f, 140f, 140f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 16, EnemyKind.RANGER to 12, EnemyKind.SHIELD_BRUTE to 6), 0.48f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.BOMBER to 10, EnemyKind.SWARMER to 16), 0.50f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.RANGER to 12, EnemyKind.SHIELD_BRUTE to 7), 0.50f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.BOMBER to 12, EnemyKind.RANGER to 10), 0.48f)
            )
        ),

        // === CHAPTER IV: SINGULARITY CORE (SEC-13 .. SEC-16) ===
        StageSpec(
            id = 13,
            code = "SEC-13",
            chapter = "Act IV: Singularity Core",
            title = "Event Horizon",
            subtitle = "Deep-core vanguard with dense elite battalions.",
            loreBriefing = "Orbital Command logs revealed a subterranean gravity core powering the Legion's surface grid. Breach the Event Horizon threshold to begin the Act IV Singularity assault.",
            themeColor = Color(0xFFE879F9),
            recommendedPower = 13,
            coinReward = 2300,
            firstClearGemReward = 40,
            repeatGemReward = 10,
            enemyHpMultiplier = 2.25f,
            enemySpeedMultiplier = 1.22f,
            introCutsceneId = "dialog_sec_13",
            obstacles = listOf(
                ArenaObstacle(490f, 350f, 220f, 90f),
                ArenaObstacle(220f, 750f, 150f, 150f),
                ArenaObstacle(830f, 750f, 150f, 150f),
                ArenaObstacle(490f, 1160f, 220f, 90f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 22, EnemyKind.BOMBER to 12), 0.45f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 9, EnemyKind.RANGER to 14), 0.46f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.GRUNT to 14, EnemyKind.BOMBER to 10), 0.48f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.RANGER to 12), 0.48f)
            )
        ),
        StageSpec(
            id = 14,
            code = "SEC-14",
            chapter = "Act IV: Singularity Core",
            title = "Quantum Labyrinth",
            subtitle = "Dense pillars favor ricochet & splash weapons.",
            loreBriefing = "Eight phase-stabilizer pillars shield the Singularity corridor. Use the tight geometry to isolate Wardens and bounce ricochet fire.",
            themeColor = Color(0xFF10F4B2),
            recommendedPower = 14,
            coinReward = 2650,
            firstClearGemReward = 44,
            repeatGemReward = 11,
            enemyHpMultiplier = 2.45f,
            enemySpeedMultiplier = 1.24f,
            introCutsceneId = "dialog_sec_14",
            obstacles = listOf(
                ArenaObstacle(220f, 340f, 120f, 120f),
                ArenaObstacle(540f, 340f, 120f, 120f),
                ArenaObstacle(860f, 340f, 120f, 120f),
                ArenaObstacle(380f, 740f, 120f, 120f),
                ArenaObstacle(700f, 740f, 120f, 120f),
                ArenaObstacle(220f, 1140f, 120f, 120f),
                ArenaObstacle(540f, 1140f, 120f, 120f),
                ArenaObstacle(860f, 1140f, 120f, 120f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.RANGER to 15, EnemyKind.BOMBER to 12, EnemyKind.SHIELD_BRUTE to 8), 0.45f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.SWARMER to 22), 0.46f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.SHIELD_BRUTE to 8, EnemyKind.RANGER to 10), 0.46f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.BOMBER to 14, EnemyKind.RANGER to 12), 0.45f)
            )
        ),
        StageSpec(
            id = 15,
            code = "SEC-15",
            chapter = "Act IV: Singularity Core",
            title = "Antimatter Gate",
            subtitle = "Five-wave siege outside the Act IV Singularity Throne.",
            loreBriefing = "Just outside the Throne chamber, the Legion throws five massive siege waves at full strength to hold the Antimatter Gate.",
            themeColor = Color(0xFF38BDF8),
            recommendedPower = 15,
            coinReward = 3100,
            firstClearGemReward = 50,
            repeatGemReward = 13,
            enemyHpMultiplier = 2.65f,
            enemySpeedMultiplier = 1.26f,
            introCutsceneId = "dialog_sec_15",
            obstacles = listOf(
                ArenaObstacle(300f, 440f, 150f, 110f),
                ArenaObstacle(750f, 440f, 150f, 110f),
                ArenaObstacle(300f, 1050f, 150f, 110f),
                ArenaObstacle(750f, 1050f, 150f, 110f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 24, EnemyKind.GRUNT to 16, EnemyKind.BOMBER to 10), 0.42f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 10, EnemyKind.RANGER to 16), 0.44f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.BOMBER to 14, EnemyKind.RANGER to 12), 0.45f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.SHIELD_BRUTE to 9), 0.46f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 5, EnemyKind.RANGER to 14), 0.45f)
            )
        ),
        StageSpec(
            id = 16,
            code = "SEC-16",
            chapter = "Act IV: Singularity Core",
            title = "Singularity Throne",
            subtitle = "Act IV boss showdown against six core-linked Apex Wardens.",
            loreBriefing = "The Singularity Core chamber lies exposed. Destroy all six Warden guardians to shatter Act IV—yet deeper mantle fractures still pulse beneath the crust.",
            themeColor = Color(0xFFEF4444),
            recommendedPower = 16,
            coinReward = 4000,
            firstClearGemReward = 75,
            repeatGemReward = 18,
            enemyHpMultiplier = 3.0f,
            enemySpeedMultiplier = 1.30f,
            introCutsceneId = "dialog_sec_16",
            obstacles = listOf(
                ArenaObstacle(260f, 380f, 130f, 130f),
                ArenaObstacle(810f, 380f, 130f, 130f),
                ArenaObstacle(535f, 735f, 130f, 130f),
                ArenaObstacle(260f, 1090f, 130f, 130f),
                ArenaObstacle(810f, 1090f, 130f, 130f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 20, EnemyKind.RANGER to 16, EnemyKind.BOMBER to 12), 0.42f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 12, EnemyKind.SWARMER to 26, EnemyKind.RANGER to 14), 0.42f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.BOMBER to 14, EnemyKind.SHIELD_BRUTE to 8), 0.44f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 5, EnemyKind.RANGER to 16, EnemyKind.BOMBER to 14), 0.44f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.SHIELD_BRUTE to 10, EnemyKind.RANGER to 16), 0.45f)
            )
        )
    ) + StageExpansionCatalog.stages

    val presetChallenges: List<PresetChallengeSpec> = listOf(
        PresetChallengeSpec(
            id = "challenge_blitz",
            title = "Hyper-Fire Blitz",
            subtitle = "Overclocked fire rate against fast swarming hordes.",
            enemyHpMultiplier = 1.0f,
            enemySpeedMultiplier = 1.25f,
            waveCount = 4,
            mutators = setOf(ChallengeMutator.HYPER_FIRE, ChallengeMutator.SWARM_SURGE),
            coinBounty = 340,
            gemBounty = 8,
            accentColor = Color(0xFF22D3EE)
        ),
        PresetChallengeSpec(
            id = "challenge_oneclip",
            title = "Compact Mag Trial",
            subtitle = "35% smaller magazines. Reload discipline is everything.",
            enemyHpMultiplier = 1.25f,
            enemySpeedMultiplier = 1.15f,
            waveCount = 4,
            mutators = setOf(ChallengeMutator.TINY_MAGS),
            coinBounty = 380,
            gemBounty = 9,
            accentColor = Color(0xFFFBBF24)
        ),
        PresetChallengeSpec(
            id = "challenge_volatile",
            title = "Volatile Gauntlet",
            subtitle = "No medkit drops and every enemy explodes on defeat.",
            enemyHpMultiplier = 1.35f,
            enemySpeedMultiplier = 1.2f,
            waveCount = 5,
            mutators = setOf(ChallengeMutator.NO_MEDKIT_DROPS, ChallengeMutator.VOLATILE_FOES),
            coinBounty = 520,
            gemBounty = 13,
            accentColor = Color(0xFFEF4444)
        ),
        PresetChallengeSpec(
            id = "challenge_apex",
            title = "Apex Overload",
            subtitle = "Maximum intensity 6-wave endurance for Gem hunters.",
            enemyHpMultiplier = 1.6f,
            enemySpeedMultiplier = 1.35f,
            waveCount = 6,
            mutators = setOf(
                ChallengeMutator.NO_MEDKIT_DROPS,
                ChallengeMutator.SWARM_SURGE,
                ChallengeMutator.VOLATILE_FOES
            ),
            coinBounty = 850,
            gemBounty = 20,
            accentColor = Color(0xFF10F4B2)
        ),
        PresetChallengeSpec(
            id = "challenge_abyss",
            title = "Abyssal Swarm Siege",
            subtitle = "7 relentless rift waves with Overclocked Fire & Swarm Surge.",
            enemyHpMultiplier = 2.4f,
            enemySpeedMultiplier = 1.40f,
            waveCount = 7,
            mutators = setOf(
                ChallengeMutator.HYPER_FIRE,
                ChallengeMutator.SWARM_SURGE,
                ChallengeMutator.TINY_MAGS
            ),
            coinBounty = 2400,
            gemBounty = 42,
            accentColor = Color(0xFFFB923C)
        ),
        PresetChallengeSpec(
            id = "challenge_genesis",
            title = "Genesis Omega Protocol",
            subtitle = "Ultimate endurance gauntlet for fully upgraded 60/60 guns.",
            enemyHpMultiplier = 3.2f,
            enemySpeedMultiplier = 1.48f,
            waveCount = 8,
            mutators = setOf(
                ChallengeMutator.NO_MEDKIT_DROPS,
                ChallengeMutator.SWARM_SURGE,
                ChallengeMutator.VOLATILE_FOES,
                ChallengeMutator.TINY_MAGS
            ),
            coinBounty = 4800,
            gemBounty = 85,
            accentColor = Color(0xFFF43F5E)
        )
    )

    fun buildMissionFromCustom(
        title: String,
        subtitle: String,
        hpMult: Float,
        speedMult: Float,
        waveCount: Int,
        mutators: Set<ChallengeMutator>,
        coinReward: Int,
        gemReward: Int,
        themeColor: Color
    ): StageSpec {
        val surgeScale = if (ChallengeMutator.SWARM_SURGE in mutators) 1.4f else 1.0f
        val waves = (1..waveCount).map { waveIdx ->
            val swarmerCount = ((4 + waveIdx * 2) * surgeScale).toInt()
            val gruntCount = ((2 + waveIdx) * surgeScale).toInt()
            val rangerCount = if (waveIdx >= 2) (1 + waveIdx / 2) else 1
            val bruteCount = if (waveIdx >= 3) (waveIdx - 1) else 0
            val bomberCount = if (waveIdx >= 2) waveIdx else 1
            val bossCount = if (waveIdx == waveCount && waveCount >= 4) 1 else 0
            val map = buildMap<EnemyKind, Int> {
                put(EnemyKind.SWARMER, swarmerCount)
                put(EnemyKind.GRUNT, gruntCount)
                put(EnemyKind.RANGER, rangerCount)
                if (bruteCount > 0) put(EnemyKind.SHIELD_BRUTE, bruteCount)
                put(EnemyKind.BOMBER, bomberCount)
                if (bossCount > 0) put(EnemyKind.APEX_BOSS, bossCount)
            }
            WaveConfig(waveIdx, map, (0.8f - waveIdx * 0.05f).coerceAtLeast(0.45f))
        }
        return StageSpec(
            id = -1,
            code = "CHAL",
            chapter = "Tactical Trial",
            title = title,
            subtitle = subtitle,
            themeColor = themeColor,
            recommendedPower = waveCount,
            coinReward = coinReward,
            firstClearGemReward = gemReward,
            repeatGemReward = gemReward,
            enemyHpMultiplier = hpMult,
            enemySpeedMultiplier = speedMult,
            obstacles = listOf(
                ArenaObstacle(290f, 430f, 130f, 130f),
                ArenaObstacle(780f, 430f, 130f, 130f),
                ArenaObstacle(530f, 760f, 140f, 120f),
                ArenaObstacle(290f, 1080f, 130f, 130f),
                ArenaObstacle(780f, 1080f, 130f, 130f)
            ),
            waves = waves
        )
    }

    fun chapterDescription(chapter: String): String = when (chapter) {
        "Act I: Neon Outskirts" -> "Stop the outer-ring invasion across the Courtyard, Foundry, and Reactor Vault."
        "Act II: Shadow Grid" -> "Descend beneath the crust to dismantle subterranean drone refineries and twin Wardens."
        "Act III: Orbital Citadel" -> "Ride the Skyline Elevator into orbit and shatter the Citadel's Ion Command network."
        "Act IV: Singularity Core" -> "Infiltrate the gravity nexus and defeat the Apex Legion's core Wardens."
        "Act V: Abyssal Rift" -> "Brave molten mantle fractures and smash the secret caldera warp teleporter."
        "Act VI: Astral Shipyard" -> "Board orbital fleet drydocks and wreck the automated Dreadnought armada."
        "Act VII: Chronos Spire" -> "Outpace prediction servers and crush drone cloning vaults in the Spire."
        "Act VIII: Eclipse Bastion" -> "Storm the lunar darkside citadel and shatter its twelve-Warden throne."
        "Act IX: Genesis Omega" -> "Confront the Origin Core inside Genesis Omega."
        "Act X: Black Hole" -> "Final test: survive the relentless gravity storm of Black Hole against Apex Wardens and White Holes."
        else -> "Tactical sector deployment."
    }
}
