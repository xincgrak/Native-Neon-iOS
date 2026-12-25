package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import kotlin.random.Random

enum class TipCategory(
    val label: String,
    val accentColor: Color
) {
    COMBAT("COMBAT TACTICS", NeonCyan),
    ARMORY("ARMORY BALLISTICS", CoinGold),
    PILOT("PILOT CYBERNETICS", HealthGreen),
    MISSIONS("SECTOR INTEL", PlasmaViolet),
    ECONOMY("CREDITS & MEDALS", GemEmerald)
}

data class TacticalTip(
    val id: String,
    val category: TipCategory,
    val headline: String,
    val detail: String
)

enum class LoadingMode {
    BOOT,
    DEPLOY
}

data class LoadingSceneState(
    val mode: LoadingMode,
    val badgeText: String,
    val headline: String,
    val subtitle: String,
    val accentColor: Color,
    val equippedWeaponName: String,
    val tip: TacticalTip,
    val progress: Float = 0f,
    val statusLine: String = "INITIALIZING NEON CORE...",
    val isReady: Boolean = false,
    val loadDurationMs: Long? = null,
    val errorMessage: String? = null
)

object LoadingTipCatalog {
    val tips: List<TacticalTip> = listOf(
        TacticalTip(
            id = "tip_per_weapon_upgrades",
            category = TipCategory.ARMORY,
            headline = "Independent Weapon Tuning",
            detail = "Every firearm maintains its own 6-stat upgrade profile—investing in your favorite SMG won't dilute upgrades on other guns."
        ),
        TacticalTip(
            id = "tip_fire_rate_interval",
            category = TipCategory.ARMORY,
            headline = "Seconds-Per-Shot Precision",
            detail = "Upgrading Fire Rate reduces the seconds between each fired bullet, turning burst rifles and heavy MGs into relentless streams."
        ),
        TacticalTip(
            id = "tip_overdrive_core",
            category = TipCategory.PILOT,
            headline = "Drive Mode Tactical Charge",
            detail = "Buy Drive Mode charges for 50 Gems. Each charge lasts 5s with unlimited magazine and rapid fire, does not recharge, and has a 2.5s wait after use."
        ),
        TacticalTip(
            id = "tip_boost_dash",
            category = TipCategory.COMBAT,
            headline = "Kinetic Boost Evasion",
            detail = "Use Boost Dash to cut through enemy crossfire—upgrading Kinetic Boost extends dash burst and lowers stamina cost."
        ),
        TacticalTip(
            id = "tip_nano_repair",
            category = TipCategory.PILOT,
            headline = "Passive Nano-Repair",
            detail = "Unlocking Nano-Repair Core slowly regenerates hull HP mid-wave, letting aggressive operatives recover between swarms."
        ),
        TacticalTip(
            id = "tip_optic_crit",
            category = TipCategory.PILOT,
            headline = "Optic Critical Locks",
            detail = "Optic Crit Modules boost both critical hit chance and multiplier—pair high crit with fast-cycling SMGs for spike DPS."
        ),
        TacticalTip(
            id = "tip_field_magnet",
            category = TipCategory.ECONOMY,
            headline = "Magnetize Salvage Drops",
            detail = "Field Magnet Radius pulls Coins, Gems, and Medkits toward your chassis from afar so you never stall in the open."
        ),
        TacticalTip(
            id = "tip_manual_reload",
            category = TipCategory.COMBAT,
            headline = "Reload Between Waves",
            detail = "Tap Reload while repositioning after clearing stragglers so you enter the next enemy wave with a full magazine."
        ),
        TacticalTip(
            id = "tip_pistol_mobility",
            category = TipCategory.ARMORY,
            headline = "Sidearm Snappy Reloads",
            detail = "Pistols feature tight recoil and rapid reloads—ideal when kiting shielded chargers around arena cover."
        ),
        TacticalTip(
            id = "tip_smg_pressure",
            category = TipCategory.ARMORY,
            headline = "SMG Close-Quarters Shred",
            detail = "Submachine guns fire high round-per-second bursts. Invest in Recoil Control and Mag Size to hold sustained pressure."
        ),
        TacticalTip(
            id = "tip_mg_suppression",
            category = TipCategory.ARMORY,
            headline = "Heavy MG Lane Control",
            detail = "Machine guns pack deep drum magazines that chew through Act V–IX armored columns without frequent reloads."
        ),
        TacticalTip(
            id = "tip_recoil_spread",
            category = TipCategory.ARMORY,
            headline = "Tighten Bullet Spread",
            detail = "If your shots drift wide at range, level Recoil Control and Bullet Velocity so projectiles land on target faster."
        ),
        TacticalTip(
            id = "tip_arena_cover",
            category = TipCategory.COMBAT,
            headline = "Break Line of Sight",
            detail = "Solid tactical pillars block enemy projectiles—weave around cover whenever your shield and stamina are recovering."
        ),
        TacticalTip(
            id = "tip_medkit_timing",
            category = TipCategory.COMBAT,
            headline = "Save Arena Medkits",
            detail = "Green Medkits remain on the floor until picked up. Leave them when near full health and grab them after taking heavy hits."
        ),
        TacticalTip(
            id = "tip_star_rating",
            category = TipCategory.MISSIONS,
            headline = "Three-Star Extraction",
            detail = "Finish stages with high remaining HP to secure 3-Star mastery on every sector."
        ),
        TacticalTip(
            id = "tip_live_events",
            category = TipCategory.MISSIONS,
            headline = "Orbital Live Operations",
            detail = "Live Events run specialized wave mutators with hefty Coin and Gem payouts—test your upgraded loadout against them."
        ),
        TacticalTip(
            id = "tip_custom_ops",
            category = TipCategory.MISSIONS,
            headline = "Custom Arena Contracts",
            detail = "Tune enemy HP, speed, wave count, and tactical mutators in Custom Operations to farm extra currency on your terms."
        ),
        TacticalTip(
            id = "tip_stamina_flow",
            category = TipCategory.PILOT,
            headline = "Stamina Recovery Loop",
            detail = "Stamina Recovery levels refill your dash gauge much faster, unlocking aggressive hit-and-run flanks."
        ),
        TacticalTip(
            id = "tip_cutscene_intel",
            category = TipCategory.MISSIONS,
            headline = "Replay Story Transmissions",
            detail = "Every sector dialog links directly to the mission radar schematic and can be rewatched anytime from the Missions briefing archive."
        ),
        TacticalTip(
            id = "tip_gem_arsenal",
            category = TipCategory.ECONOMY,
            headline = "Save Gems for Signature Tech",
            detail = "Experimental laser, plasma, and rail hardware unlocks with Gems earned from first-time stage clears and Medal claims."
        ),
        TacticalTip(
            id = "tip_twin_stick_aim",
            category = TipCategory.COMBAT,
            headline = "Hold Aim Stick to Lock Fire",
            detail = "Pushing the right tactical stick beyond its deadzone both aims and fires continuously while you strafe with the left stick."
        )
    )

    fun randomTip(excludingId: String? = null, random: Random = Random): TacticalTip {
        val candidates = if (excludingId != null && tips.size > 1) {
            tips.filter { it.id != excludingId }
        } else {
            tips
        }
        return candidates[random.nextInt(candidates.size)]
    }
}
