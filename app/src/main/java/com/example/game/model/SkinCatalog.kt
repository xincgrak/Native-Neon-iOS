package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StaminaSky
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarningAmber

enum class PlayerShapeStyle(val label: String) {
    VANGUARD_RING("Vanguard Core"),
    DELTA_INTERCEPTOR("Delta Jet"),
    HEX_AEGIS("Hex Bastion"),
    TITAN_ARMOR("Titan Quad"),
    GENESIS_PRISM("Genesis Star")
}

data class PlayerSkinSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val primaryColor: Color,
    val auraColor: Color,
    val coreColor: Color,
    val shapeStyle: PlayerShapeStyle,
    val currency: CurrencyType,
    val cost: Int
)

data class GunSkinSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val bodyColor: Color,
    val trimColor: Color,
    val accentOverride: Color?,
    val currency: CurrencyType,
    val cost: Int,
    val weaponId: String? = null
) {
    fun effectiveAccent(weapon: WeaponSpec): Color = accentOverride ?: weapon.accentColor
}

object SkinCatalog {
    const val DEFAULT_PLAYER_SKIN_ID = "default_cyan"
    const val DEFAULT_GUN_SKIN_ID = "factory_steel"

    fun weaponSkinUnlockKey(weaponId: String, skinId: String): String = "$weaponId::$skinId"

    val playerSkins: List<PlayerSkinSpec> = listOf(
        PlayerSkinSpec(
            id = "default_cyan",
            name = "Vanguard Cyan",
            subtitle = "Standard issue reactive cyan operative chassis.",
            primaryColor = NeonCyan,
            auraColor = NeonCyan,
            coreColor = VoidBlack,
            shapeStyle = PlayerShapeStyle.VANGUARD_RING,
            currency = CurrencyType.COINS,
            cost = 0
        ),
        PlayerSkinSpec(
            id = "cobalt_delta",
            name = "Cobalt Interceptor",
            subtitle = "Swept stealth delta hull with high-contrast sky thrusters.",
            primaryColor = Color(0xFF3B82F6),
            auraColor = StaminaSky,
            coreColor = Color(0xFF0F172A),
            shapeStyle = PlayerShapeStyle.DELTA_INTERCEPTOR,
            currency = CurrencyType.COINS,
            cost = 420
        ),
        PlayerSkinSpec(
            id = "crimson_reaper",
            name = "Crimson Reaper",
            subtitle = "Razor-angled crimson pursuit frame with amber vents.",
            primaryColor = DangerCrimson,
            auraColor = WarningAmber,
            coreColor = VoidBlack,
            shapeStyle = PlayerShapeStyle.DELTA_INTERCEPTOR,
            currency = CurrencyType.COINS,
            cost = 780
        ),
        PlayerSkinSpec(
            id = "auric_titan",
            name = "Auric Titan",
            subtitle = "Heavy octagonal gold-plated marshal frame.",
            primaryColor = CoinGold,
            auraColor = WarningAmber,
            coreColor = Color(0xFF451A03),
            shapeStyle = PlayerShapeStyle.TITAN_ARMOR,
            currency = CurrencyType.COINS,
            cost = 1350
        ),
        PlayerSkinSpec(
            id = "phantom_hex",
            name = "Phantom Hex",
            subtitle = "Hexagonal stealth plating steeped in plasma violet energy.",
            primaryColor = PlasmaViolet,
            auraColor = NeonCyan,
            coreColor = Color(0xFF2E1065),
            shapeStyle = PlayerShapeStyle.HEX_AEGIS,
            currency = CurrencyType.GEMS,
            cost = 18
        ),
        PlayerSkinSpec(
            id = "genesis_prism",
            name = "Genesis Prism",
            subtitle = "Prototype emerald star chassis forged in the Singularity Core.",
            primaryColor = GemEmerald,
            auraColor = Color(0xFFA7F3D0),
            coreColor = Color(0xFF022C22),
            shapeStyle = PlayerShapeStyle.GENESIS_PRISM,
            currency = CurrencyType.GEMS,
            cost = 32
        )
    )

    private fun wSkin(
        weaponId: String,
        slug: String,
        name: String,
        subtitle: String,
        body: Long,
        trim: Long,
        accent: Long,
        currency: CurrencyType,
        cost: Int
    ): GunSkinSpec = GunSkinSpec(
        id = "${weaponId}__${slug}",
        name = name,
        subtitle = subtitle,
        bodyColor = Color(body),
        trimColor = Color(trim),
        accentOverride = Color(accent),
        currency = currency,
        cost = cost,
        weaponId = weaponId
    )

    val perWeaponExclusiveSkins: Map<String, List<GunSkinSpec>> = mapOf(
        // === PISTOLS ===
        "pulse_pistol" to listOf(
            wSkin("pulse_pistol", "cobalt_service", "Cobalt Service", "Anodized police blue slide with crisp sky bolts.", 0xFF1E3A5F, 0xFF60A5FA, 0xFF38BDF8, CurrencyType.COINS, 240),
            wSkin("pulse_pistol", "dune_operator", "Dune Operator", "Sand-matte polymer pistol firing warm amber pulses.", 0xFF443728, 0xFFD6B98C, 0xFFF59E0B, CurrencyType.COINS, 420),
            wSkin("pulse_pistol", "azure_capacitor", "Azure Capacitor", "Silver-rimmed arc pistol with high-voltage cyan beams.", 0xFF172554, 0xFFE2E8F0, 0xFF22D3EE, CurrencyType.GEMS, 8),
            wSkin("pulse_pistol", "overclock_mkx", "Overclock MK-X", "Prototype neon-mint experimental sidearm finish.", 0xFF064E3B, 0xFF34D399, 0xFFA7F3D0, CurrencyType.GEMS, 15)
        ),
        "vector_sidearm" to listOf(
            wSkin("vector_sidearm", "slate_enforcer", "Slate Enforcer", "Brushed graphite .45 frame with ice-white rounds.", 0xFF1E293B, 0xFF94A3B8, 0xFFF1F5F9, CurrencyType.COINS, 310),
            wSkin("vector_sidearm", "bronze_striker", "Bronze Striker", "Machined copper-bronze slide with heavy gold tracers.", 0xFF432818, 0xFFD97706, 0xFFFBBF24, CurrencyType.COINS, 540),
            wSkin("vector_sidearm", "tungsten_core", "Tungsten Core", "Deep cobalt heavy pistol with piercing electric bolts.", 0xFF0F172A, 0xFF3B82F6, 0xFF93C5FD, CurrencyType.GEMS, 10),
            wSkin("vector_sidearm", "magma_45", "Magma .45", "Foundry-black receiver venting searing crimson slugs.", 0xFF3B0A0A, 0xFFEF4444, 0xFFFB7185, CurrencyType.GEMS, 17)
        ),
        "burst_beretta" to listOf(
            wSkin("burst_beretta", "sand_mirage", "Sand Mirage", "Desert-camo burst frame with sunlit ivory bolts.", 0xFF3F3526, 0xFFE7D3B0, 0xFFFDE68A, CurrencyType.COINS, 360),
            wSkin("burst_beretta", "night_orchid", "Night Orchid", "Plum-black covert pistol firing violet burst trios.", 0xFF2E1065, 0xFFC084FC, 0xFFE879F9, CurrencyType.COINS, 620),
            wSkin("burst_beretta", "tri_prism_mint", "Tri-Prism Mint", "Teal-anodized slide tuned for mint tri-round bursts.", 0xFF134E4A, 0xFF5EEAD4, 0xFF2DD4BF, CurrencyType.GEMS, 11),
            wSkin("burst_beretta", "helios_burst", "Helios Burst", "Radiant white-gold ceremonial Mirage frame.", 0xFF451A03, 0xFFFDE047, 0xFFFACC15, CurrencyType.GEMS, 18)
        ),
        "executioner_revolver" to listOf(
            wSkin("executioner_revolver", "frontier_silver", "Frontier Silver", "Mirror-chrome cylinder & engraved steel barrel.", 0xFF334155, 0xFFF8FAFC, 0xFFBAE6FD, CurrencyType.COINS, 450),
            wSkin("executioner_revolver", "outlaw_brass", "Outlaw Brass", "Burnished brass magnum with walnut grip & amber flash.", 0xFF451A03, 0xFFF59E0B, 0xFFFDE047, CurrencyType.COINS, 760),
            wSkin("executioner_revolver", "deadeye_noir", "Deadeye Noir", "Matte obsidian revolver with cold sapphire rounds.", 0xFF090D16, 0xFF475569, 0xFF38BDF8, CurrencyType.GEMS, 13),
            wSkin("executioner_revolver", "brimstone_500", "Brimstone .500", "Charred ember cylinder firing white-hot scarlet slugs.", 0xFF450A0A, 0xFFF97316, 0xFFEF4444, CurrencyType.GEMS, 21)
        ),
        "arc_deagle" to listOf(
            wSkin("arc_deagle", "static_ivory", "Static Ivory", "Clean white-ceramic chassis channeling blue arcs.", 0xFF334155, 0xFFF1F5F9, 0xFF60A5FA, CurrencyType.COINS, 480),
            wSkin("arc_deagle", "storm_graphite", "Storm Graphite", "Storm-grey ion frame with high-contrast lime orbs.", 0xFF1F2937, 0xFF6B7280, 0xFF4ADE80, CurrencyType.COINS, 820),
            wSkin("arc_deagle", "jade_arc", "Jade Arc", "Faceted emerald chassis firing bouncing jade sparks.", 0xFF064E3B, 0xFF10B981, 0xFF6EE7B7, CurrencyType.GEMS, 14),
            wSkin("arc_deagle", "tesla_sovereign", "Tesla Sovereign", "Gold-conduit Deagle overclocking radiant violet orbs.", 0xFF311042, 0xFFFACC15, 0xFFD946EF, CurrencyType.GEMS, 23)
        ),

        // === SMGs ===
        "viper_smg" to listOf(
            wSkin("viper_smg", "venom_olive", "Venom Olive", "Tactical olive-drab Viper with toxic lime tracers.", 0xFF1F3322, 0xFF65A30D, 0xFFA3E635, CurrencyType.COINS, 340),
            wSkin("viper_smg", "fang_hazard", "Fang Hazard", "Industrial yellow-stripe SMG with crisp amber darts.", 0xFF27272A, 0xFFEAB308, 0xFFFDE047, CurrencyType.COINS, 590),
            wSkin("viper_smg", "acid_fang", "Acid Fang", "Bio-lab emerald receiver spraying glowing neon venom.", 0xFF052E16, 0xFF22C55E, 0xFF86EFAC, CurrencyType.GEMS, 10),
            wSkin("viper_smg", "neon_adder", "Neon Adder", "Midnight magenta-trimmed Viper with blinding cyan fire.", 0xFF1E1B4B, 0xFFEC4899, 0xFF22D3EE, CurrencyType.GEMS, 18)
        ),
        "specter_pdw" to listOf(
            wSkin("specter_pdw", "ghost_polymer", "Ghost Polymer", "Featherweight ash-grey PDW with glacier blue rails.", 0xFF27303F, 0xFFCBD5E1, 0xFF7DD3FC, CurrencyType.COINS, 440),
            wSkin("specter_pdw", "tundra_pdw", "Tundra PDW", "Frostbite blue receiver tuned for winter recon.", 0xFF164E63, 0xFFBAE6FD, 0xFF38BDF8, CurrencyType.COINS, 740),
            wSkin("specter_pdw", "deep_indigo", "Deep Indigo", "Stealth navy PDW launching luminous violet rounds.", 0xFF1E1B4B, 0xFF6366F1, 0xFFA78BFA, CurrencyType.GEMS, 12),
            wSkin("specter_pdw", "wraith_spec", "Wraith Spec", "Phantom black-chrome finish with emerald AP bolts.", 0xFF0F172A, 0xFF10B981, 0xFF34D399, CurrencyType.GEMS, 20)
        ),
        "cobra_micro" to listOf(
            wSkin("cobra_micro", "street_hood", "Street Hood", "Matte black & crimson-stripe micro-SMG frame.", 0xFF27181D, 0xFFE11D48, 0xFFFB7185, CurrencyType.COINS, 510),
            wSkin("cobra_micro", "citrus_rush", "Citrus Rush", "High-vis tangerine chassis built for speed rushes.", 0xFF431407, 0xFFFB923C, 0xFFFDBA74, CurrencyType.COINS, 850),
            wSkin("cobra_micro", "ruby_blitz", "Ruby Blitz", "Anodized ruby frame vomiting blistering coral streams.", 0xFF4C0519, 0xFFF43F5E, 0xFFFDA4AF, CurrencyType.GEMS, 13),
            wSkin("cobra_micro", "fuchsia_sting", "Fuchsia Sting", "Cyber-club neon magenta micro-SMG.", 0xFF4A044E, 0xFFE879F9, 0xFFF0ABFC, CurrencyType.GEMS, 22)
        ),
        "lynx_vector_smg" to listOf(
            wSkin("lynx_vector_smg", "alpine_lynx", "Alpine Lynx", "Ceramic snow finish with precision cyan iron sights.", 0xFF334155, 0xFFF8FAFC, 0xFF22D3EE, CurrencyType.COINS, 620),
            wSkin("lynx_vector_smg", "teal_carbon", "Teal Carbon", "Woven carbon Vector-90 with seafoam energy strip.", 0xFF134E4A, 0xFF5EEAD4, 0xFF99F6E4, CurrencyType.COINS, 980),
            wSkin("lynx_vector_smg", "mint_circuit", "Mint Circuit", "PCB-etched emerald chassis with crisp mint fire.", 0xFF064E3B, 0xFF34D399, 0xFF6EE7B7, CurrencyType.GEMS, 15),
            wSkin("lynx_vector_smg", "apex_vector", "Apex Vector", "Competition gold-and-obsidian counter-weight Vector.", 0xFF18181B, 0xFFFACC15, 0xFF2DD4BF, CurrencyType.GEMS, 24)
        ),
        "tempest_dual" to listOf(
            wSkin("tempest_dual", "monsoon_pair", "Monsoon Pair", "Storm-blue twin receivers firing crisp silver bolts.", 0xFF1E3A8A, 0xFF93C5FD, 0xFFE0F2FE, CurrencyType.COINS, 740),
            wSkin("tempest_dual", "gale_amber", "Gale Amber", "Bronze-anodized akimbo pair with fiery amber streams.", 0xFF451A03, 0xFFF59E0B, 0xFFFCD34D, CurrencyType.COINS, 1180),
            wSkin("tempest_dual", "cyclone_twin", "Cyclone Twin", "Electric sky-blue vortex twin-SMGs.", 0xFF0C4A6E, 0xFF38BDF8, 0xFF7DD3FC, CurrencyType.GEMS, 17),
            wSkin("tempest_dual", "typhoon_aura", "Typhoon Aura", "Prismatic violet-cyan twin-barrel storm finish.", 0xFF3B0764, 0xFF22D3EE, 0xFFC084FC, CurrencyType.GEMS, 27)
        ),
        "quantum_smg" to listOf(
            wSkin("quantum_smg", "quark_pearl", "Quark Pearl", "Pearlescent grey-plum Quantum casing.", 0xFF2E2240, 0xFFD8B4FE, 0xFFF3E8FF, CurrencyType.COINS, 690),
            wSkin("quantum_smg", "photon_plum", "Photon Plum", "Deep royal purple body with radiant gold helixes.", 0xFF3B0764, 0xFFFBBF24, 0xFFE879F9, CurrencyType.COINS, 1120),
            wSkin("quantum_smg", "tachyon_beam", "Tachyon Beam", "Neon magenta-cyan particle accelerator finish.", 0xFF500724, 0xFFEC4899, 0xFF22D3EE, CurrencyType.GEMS, 18),
            wSkin("quantum_smg", "quantum_flux", "Quantum Flux", "Singularity jade & ultraviolet dual-phase finish.", 0xFF042F2E, 0xFFA855F7, 0xFF2DD4BF, CurrencyType.GEMS, 28)
        ),

        // === MGs ===
        "vulcan_saw" to listOf(
            wSkin("vulcan_saw", "foundry_forge", "Foundry Forge", "Weathered steel squad MG with furnace-orange ammo belt.", 0xFF292524, 0xFFEA580C, 0xFFFB923C, CurrencyType.COINS, 580),
            wSkin("vulcan_saw", "badlands_belt", "Badlands Belt", "Tan desert camo Vulcan built for dusty sieges.", 0xFF422006, 0xFFD97706, 0xFFFBBF24, CurrencyType.COINS, 960),
            wSkin("vulcan_saw", "cinder_core", "Cinder Core", "Charcoal MG with glowing ember-red cooling vents.", 0xFF1C1917, 0xFFEF4444, 0xFFFCA5A5, CurrencyType.GEMS, 14),
            wSkin("vulcan_saw", "lava_vulcan", "Lava Vulcan", "Magma-forged heavy casing pouring molten tracers.", 0xFF450A0A, 0xFFFACC15, 0xFFF97316, CurrencyType.GEMS, 23)
        ),
        "maelstrom_lmg" to listOf(
            wSkin("maelstrom_lmg", "naval_drum", "Naval Drum", "Battleship-blue M-240 LMG with crisp sea-sky tracers.", 0xFF1E3A5F, 0xFF94A3B8, 0xFF38BDF8, CurrencyType.COINS, 640),
            wSkin("maelstrom_lmg", "hazard_feed", "Hazard Feed", "Safety-orange drum shroud for frontline shock troops.", 0xFF431407, 0xFFF97316, 0xFFFED7AA, CurrencyType.COINS, 1040),
            wSkin("maelstrom_lmg", "ember_drum", "Ember Drum", "Crimson-plated drum magazine with blazing red tracers.", 0xFF450A0A, 0xFFFB7185, 0xFFF43F5E, CurrencyType.GEMS, 15),
            wSkin("maelstrom_lmg", "hellfire_m240", "Hellfire M-240", "Gilded volcanic armor with blinding solar-amber fire.", 0xFF271308, 0xFFFACC15, 0xFFFB923C, CurrencyType.GEMS, 25)
        ),
        "behemoth_hmg" to listOf(
            wSkin("behemoth_hmg", "ironclad_armor", "Ironclad Armor", "Heavy olive-iron plating with steel barrel shrouds.", 0xFF273026, 0xFF9CA3AF, 0xFFFDE047, CurrencyType.COINS, 720),
            wSkin("behemoth_hmg", "imperial_gold", "Imperial Gold", "Commanding gilded bronze receiver firing gold slugs.", 0xFF3F2305, 0xFFEAB308, 0xFFFEF08A, CurrencyType.COINS, 1200),
            wSkin("behemoth_hmg", "molten_anvil", "Molten Anvil", "Superheated dark titanium with white-orange rails.", 0xFF18181B, 0xFFFB923C, 0xFFFDBA74, CurrencyType.GEMS, 16),
            wSkin("behemoth_hmg", "colossus_prime", "Colossus Prime", "Royal emerald-and-gold heavy tripod finish.", 0xFF064E3B, 0xFFFACC15, 0xFF34D399, CurrencyType.GEMS, 26)
        ),
        "hydracore_minigun" to listOf(
            wSkin("hydracore_minigun", "six_spin_steel", "Six-Spin Steel", "Polished chrome rotary barrels with crisp lime feed.", 0xFF1F2937, 0xFFE5E7EB, 0xFFA3E635, CurrencyType.COINS, 860),
            wSkin("hydracore_minigun", "hornet_rotary", "Hornet Rotary", "Black-and-yellow striped rotary cannon.", 0xFF18181B, 0xFFFACC15, 0xFFFDE047, CurrencyType.COINS, 1380),
            wSkin("hydracore_minigun", "reactor_glow", "Reactor Glow", "Uranium-emerald cooling jacket with neon green streams.", 0xFF052E16, 0xFF4ADE80, 0xFFBBF7D0, CurrencyType.GEMS, 19),
            wSkin("hydracore_minigun", "hydra_crown", "Hydra Crown", "Six-barrel crimson-gold prestige rotary chassis.", 0xFF450A0A, 0xFFFACC15, 0xFFFB7185, CurrencyType.GEMS, 30)
        ),
        "valkyrie_plasma_mg" to listOf(
            wSkin("valkyrie_plasma_mg", "valhalla_frost", "Valhalla Frost", "Glacial silver-blue Ion Gatling spraying frost plasma.", 0xFF1E3A5F, 0xFFE0F2FE, 0xFF38BDF8, CurrencyType.COINS, 900),
            wSkin("valkyrie_plasma_mg", "crimson_wing", "Crimson Wing", "Winged scarlet alloy firing rose-plasma bursts.", 0xFF4C0519, 0xFFFDA4AF, 0xFFFB7185, CurrencyType.COINS, 1420),
            wSkin("valkyrie_plasma_mg", "asgard_gold", "Asgard Gold", "Celestial bronze-and-ivory plasma belt finish.", 0xFF422006, 0xFFFEF3C7, 0xFFFBBF24, CurrencyType.GEMS, 20),
            wSkin("valkyrie_plasma_mg", "seraph_ion", "Seraph Ion", "Radiant amethyst-emerald plasma Gatling.", 0xFF2E1065, 0xFF34D399, 0xFFE879F9, CurrencyType.GEMS, 32)
        ),

        // === SHOTGUNS ===
        "breacher_shotgun" to listOf(
            wSkin("breacher_shotgun", "riot_charcoal", "Riot Charcoal", "Matte tactical door-breacher with cool steel pump.", 0xFF18181B, 0xFF71717A, 0xFF93C5FD, CurrencyType.COINS, 380),
            wSkin("breacher_shotgun", "caution_entry", "Caution Entry", "Amber-stripe breacher frame with fiery pellet cones.", 0xFF292524, 0xFFF59E0B, 0xFFFCD34D, CurrencyType.COINS, 680),
            wSkin("breacher_shotgun", "crimson_shell", "Crimson Shell", "Red-oxide receiver loaded with blazing ruby buckshot.", 0xFF450A0A, 0xFFEF4444, 0xFFF87171, CurrencyType.GEMS, 11),
            wSkin("breacher_shotgun", "breach_marshal", "Breach Marshal", "Obsidian-and-gold commander SG-12 edition.", 0xFF1C1917, 0xFFFACC15, 0xFFFDE047, CurrencyType.GEMS, 19)
        ),
        "jackhammer_auto" to listOf(
            wSkin("jackhammer_auto", "urban_drum", "Urban Drum", "Concrete-grey AA-12 drum with electric blue flechettes.", 0xFF334155, 0xFF94A3B8, 0xFF60A5FA, CurrencyType.COINS, 680),
            wSkin("jackhammer_auto", "saffron_drum", "Saffron Drum", "Golden-ochre automatic drum shotgun.", 0xFF422006, 0xFFEAB308, 0xFFFACC15, CurrencyType.COINS, 1120),
            wSkin("jackhammer_auto", "scarlet_aa12", "Scarlet AA-12", "Blood-red drum barrel spraying crimson buckshot.", 0xFF4C0519, 0xFFF43F5E, 0xFFFB7185, CurrencyType.GEMS, 16),
            wSkin("jackhammer_auto", "thunder_drum", "Thunder Drum", "Volt-violet AA-12 firing ionized shock pellets.", 0xFF2E1065, 0xFF38BDF8, 0xFFC084FC, CurrencyType.GEMS, 26)
        ),

        // === RIFLES ===
        "aegis_rifle" to listOf(
            wSkin("aegis_rifle", "ranger_moss", "Ranger Moss", "Woodland green-slate AR-47 with lime tracer rounds.", 0xFF14532D, 0xFF84CC16, 0xFFA3E635, CurrencyType.COINS, 460),
            wSkin("aegis_rifle", "royal_brass", "Royal Brass", "Gold-accented honor guard rifle finish.", 0xFF3F2305, 0xFFFBBF24, 0xFFFDE047, CurrencyType.COINS, 820),
            wSkin("aegis_rifle", "paladin_ivory", "Paladin Ivory", "White ceramic Aegis receiver with pure cyan tracers.", 0xFF334155, 0xFFF8FAFC, 0xFF22D3EE, CurrencyType.GEMS, 13),
            wSkin("aegis_rifle", "aegis_sovereign", "Aegis Sovereign", "Royal crimson-gold flagship assault rifle.", 0xFF450A0A, 0xFFFACC15, 0xFFFB7185, CurrencyType.GEMS, 22)
        ),
        "kestrel_carbine" to listOf(
            wSkin("kestrel_carbine", "cloudwing_sky", "Cloudwing Sky", "Aero-blue carbine firing sky-streak twin rounds.", 0xFF1E3A8A, 0xFF7DD3FC, 0xFF38BDF8, CurrencyType.COINS, 590),
            wSkin("kestrel_carbine", "nightwing_blue", "Nightwing Blue", "Midnight stealth carbine with neon indigo muzzle.", 0xFF0F172A, 0xFF6366F1, 0xFF818CF8, CurrencyType.COINS, 980),
            wSkin("kestrel_carbine", "cobalt_talon", "Cobalt Talon", "High-gloss electric cobalt twin-carbine.", 0xFF172554, 0xFF22D3EE, 0xFF67E8F9, CurrencyType.GEMS, 15),
            wSkin("kestrel_carbine", "stratosphere", "Stratosphere", "High-altitude pearl & emerald precision finish.", 0xFF064E3B, 0xFFF1F5F9, 0xFF34D399, CurrencyType.GEMS, 24)
        ),
        "spectre_dmr" to listOf(
            wSkin("spectre_dmr", "ghillie_moss", "Ghillie Moss", "Matte forest DMR built for concealed overwatch.", 0xFF1A2E1A, 0xFF4ADE80, 0xFF86EFAC, CurrencyType.COINS, 780),
            wSkin("spectre_dmr", "jade_scope", "Jade Scope", "Jade-rimmed marksman rifle with crisp teal optics.", 0xFF0F3D3E, 0xFF2DD4BF, 0xFF5EEAD4, CurrencyType.COINS, 1260),
            wSkin("spectre_dmr", "veridian_match", "Veridian Match", "Match-grade emerald DMR firing piercing laser APs.", 0xFF022C22, 0xFF10B981, 0xFFA7F3D0, CurrencyType.GEMS, 17),
            wSkin("spectre_dmr", "silent_emerald", "Silent Emerald", "Phantom-black & luminous mint sniper-DMR.", 0xFF090D16, 0xFF34D399, 0xFF6EE7B7, CurrencyType.GEMS, 28)
        ),

        // === RAILS ===
        "titan_sniper" to listOf(
            wSkin("titan_sniper", "longbow_grey", "Longbow Grey", "Cold battleship steel railgun with silver-blue beams.", 0xFF1E293B, 0xFFCBD5E1, 0xFF7DD3FC, CurrencyType.COINS, 640),
            wSkin("titan_sniper", "crimson_coil", "Crimson Coil", "Dark titanium rail chassis with crimson accelerator coils.", 0xFF31101C, 0xFFF43F5E, 0xFFFB7185, CurrencyType.COINS, 1080),
            wSkin("titan_sniper", "ruby_accelerator", "Ruby Accelerator", "Supercharged ruby barrel piercing multiple armored foes.", 0xFF450A0A, 0xFFFCA5A5, 0xFFEF4444, CurrencyType.GEMS, 16),
            wSkin("titan_sniper", "hyperion_x", "Hyperion X", "Gold-and-violet experimental railgun finish.", 0xFF2E1065, 0xFFFACC15, 0xFFC084FC, CurrencyType.GEMS, 26)
        ),
        "solar_beam" to listOf(
            wSkin("solar_beam", "corona_bronze", "Corona Bronze", "Sun-bronze optical barrel focusing molten beams.", 0xFF451A03, 0xFFD97706, 0xFFFBBF24, CurrencyType.COINS, 820),
            wSkin("solar_beam", "dawn_lance", "Dawn Lance", "Ivory-and-gold lance firing dazzling sunlight bolts.", 0xFF3B2806, 0xFFFEF3C7, 0xFFFDE047, CurrencyType.COINS, 1340),
            wSkin("solar_beam", "sunspot_flare", "Sunspot Flare", "Solar-flare orange & crimson magnetic lance.", 0xFF431407, 0xFFFB7185, 0xFFF97316, CurrencyType.GEMS, 19),
            wSkin("solar_beam", "supernova_halo", "Supernova Halo", "Blinding white-gold stellar prism beam finish.", 0xFF311042, 0xFFFDE047, 0xFF67E8F9, CurrencyType.GEMS, 30)
        ),

        // === GEM-TECH SPECIALS ===
        "ricochet_ion" to listOf(
            wSkin("ricochet_ion", "mint_mirror", "Mint Mirror", "Reflective seafoam orb-caster firing mint spheres.", 0xFF0F3D3E, 0xFF99F6E4, 0xFF2DD4BF, CurrencyType.COINS, 520),
            wSkin("ricochet_ion", "aqua_crystal", "Aqua Crystal", "Faceted aqua crystal core with sky ricochet orbs.", 0xFF0C4A6E, 0xFF7DD3FC, 0xFF22D3EE, CurrencyType.COINS, 890),
            wSkin("ricochet_ion", "emerald_vector", "Emerald Vector", "High-purity emerald prism with bright green bounces.", 0xFF022C22, 0xFF34D399, 0xFF10B981, CurrencyType.GEMS, 14),
            wSkin("ricochet_ion", "refractor_prime", "Refractor Prime", "Prismatic pearl & magenta-cyan mirror orbs.", 0xFF2E1065, 0xFFF8FAFC, 0xFFE879F9, CurrencyType.GEMS, 23)
        ),
        "plasma_launcher" to listOf(
            wSkin("plasma_launcher", "amethyst_shell", "Amethyst Shell", "Violet-quartz plasma cannon firing deep purple orbs.", 0xFF2E1065, 0xFFC084FC, 0xFFA855F7, CurrencyType.COINS, 620),
            wSkin("plasma_launcher", "nebula_dusk", "Nebula Dusk", "Twilight indigo barrel launching warm magenta blasts.", 0xFF1E1B4B, 0xFFF472B6, 0xFFE879F9, CurrencyType.COINS, 1040),
            wSkin("plasma_launcher", "ultraviolet_core", "Ultraviolet Core", "Dark obsidian cannon with blinding UV shockwaves.", 0xFF170B2B, 0xFFD946EF, 0xFF38BDF8, CurrencyType.GEMS, 16),
            wSkin("plasma_launcher", "nova_detonator", "Nova Detonator", "Solar-magenta AOE cannon firing gold-cored plasma.", 0xFF4C0519, 0xFFFACC15, 0xFFFB7185, CurrencyType.GEMS, 26)
        ),
        "void_prism" to listOf(
            wSkin("void_prism", "abyssal_slate", "Abyssal Slate", "Deep space slate-grey casing with orchid helixes.", 0xFF1E1B2E, 0xFFA78BFA, 0xFFE879F9, CurrencyType.COINS, 700),
            wSkin("void_prism", "orchid_coil", "Orchid Coil", "Translucent orchid-plum frame with neon rose waves.", 0xFF3B0764, 0xFFF472B6, 0xFFF0ABFC, CurrencyType.COINS, 1160),
            wSkin("void_prism", "astral_helix", "Astral Helix", "Starlight indigo & cyan oscillating stream finish.", 0xFF172554, 0xFF818CF8, 0xFF22D3EE, CurrencyType.GEMS, 18),
            wSkin("void_prism", "cosmic_rift", "Cosmic Rift", "Dimensional void-black & emerald helix cannon.", 0xFF022C22, 0xFFE879F9, 0xFF34D399, CurrencyType.GEMS, 28)
        ),
        "cryo_shard" to listOf(
            wSkin("cryo_shard", "permafrost", "Permafrost", "Frosted titanium Cryo Caster with glacier shards.", 0xFF164E63, 0xFFE0F2FE, 0xFF67E8F9, CurrencyType.COINS, 760),
            wSkin("cryo_shard", "glacier_chrome", "Glacier Chrome", "Mirror-ice barrel spraying crystal sky shards.", 0xFF1E3A5F, 0xFFF8FAFC, 0xFF38BDF8, CurrencyType.COINS, 1240),
            wSkin("cryo_shard", "aurora_hail", "Aurora Hail", "Boreal teal-and-emerald shard caster.", 0xFF042F2E, 0xFF5EEAD4, 0xFF34D399, CurrencyType.GEMS, 18),
            wSkin("cryo_shard", "absolute_zero", "Absolute Zero", "Sub-zero sapphire-violet diamond frost spread.", 0xFF1E1B4B, 0xFF93C5FD, 0xFFA5F3FC, CurrencyType.GEMS, 29)
        ),
        "aether_vortex" to listOf(
            wSkin("aether_vortex", "twilight_frame", "Twilight Frame", "Dusk-ceramic rifle firing glowing lilac cores.", 0xFF2E1065, 0xFFC4B5FD, 0xFFC084FC, CurrencyType.COINS, 820),
            wSkin("aether_vortex", "lavender_pulse", "Lavender Pulse", "Soft pearl-lavender casing with rose-violet splash.", 0xFF3B0764, 0xFFF5D0FE, 0xFFF472B6, CurrencyType.COINS, 1320),
            wSkin("aether_vortex", "celestial_iris", "Celestial Iris", "Star-gold & deep indigo bouncing plasma rifle.", 0xFF1E1B4B, 0xFFFACC15, 0xFFA855F7, CurrencyType.GEMS, 19),
            wSkin("aether_vortex", "aether_crown", "Aether Crown", "Iridescent cyan-and-orchid royal Vortex finish.", 0xFF0F172A, 0xFF22D3EE, 0xFFE879F9, CurrencyType.GEMS, 31)
        ),
        "chrono_saw" to listOf(
            wSkin("chrono_saw", "clockwork_brass", "Clockwork Brass", "Steampunk bronze disc-launcher firing golden saws.", 0xFF422006, 0xFFF59E0B, 0xFFFDE047, CurrencyType.COINS, 880),
            wSkin("chrono_saw", "temporal_teal", "Temporal Teal", "Seafoam-steel Chrono chassis with cyan discs.", 0xFF134E4A, 0xFF5EEAD4, 0xFF2DD4BF, CurrencyType.COINS, 1420),
            wSkin("chrono_saw", "paradox_blade", "Paradox Blade", "Time-warp jade & chrome high-spin disc ripper.", 0xFF064E3B, 0xFFF1F5F9, 0xFF34D399, CurrencyType.GEMS, 20),
            wSkin("chrono_saw", "eternity_edge", "Eternity Edge", "Ultraviolet-gold infinity ripper finish.", 0xFF2E1065, 0xFFFACC15, 0xFF22D3EE, CurrencyType.GEMS, 32)
        ),
        "omega_singularity" to listOf(
            wSkin("omega_singularity", "event_horizon", "Event Horizon", "Black-hole obsidian frame with blazing rose warheads.", 0xFF090D16, 0xFFFB7185, 0xFFF43F5E, CurrencyType.COINS, 960),
            wSkin("omega_singularity", "crimson_eclipse", "Crimson Eclipse", "Eclipse-red Singularity cannon with solar rings.", 0xFF450A0A, 0xFFFBBF24, 0xFFEF4444, CurrencyType.COINS, 1540),
            wSkin("omega_singularity", "void_collapse", "Void Collapse", "Imploding ultraviolet-cyan singularity warheads.", 0xFF2E1065, 0xFF22D3EE, 0xFFD946EF, CurrencyType.GEMS, 22),
            wSkin("omega_singularity", "omega_genesis", "Omega Genesis", "Mythic emerald-and-gold Singularity Core edition.", 0xFF022C22, 0xFFFACC15, 0xFF34D399, CurrencyType.GEMS, 36)
        )
    )

    // Legacy shared palette kept for backward compatibility with older saves & tests
    val gunSkins: List<GunSkinSpec> = listOf(
        GunSkinSpec(
            id = "factory_steel",
            name = "Factory Alloy",
            subtitle = "Original gunmetal frame preserving signature weapon energy.",
            bodyColor = Color(0xFF28354D),
            trimColor = Color(0xFF475569),
            accentOverride = null,
            currency = CurrencyType.COINS,
            cost = 0
        ),
        GunSkinSpec(
            id = "obsidian_carbon",
            name = "Obsidian Carbon",
            subtitle = "Stealth carbon-weave receiver with crisp ice-white tracers.",
            bodyColor = Color(0xFF1E293B),
            trimColor = Color(0xFF64748B),
            accentOverride = Color(0xFFE2E8F0),
            currency = CurrencyType.COINS,
            cost = 320
        ),
        GunSkinSpec(
            id = "arctic_cryo",
            name = "Arctic Cryo",
            subtitle = "Sub-zero glacier finish with freezing sky-blue energy.",
            bodyColor = Color(0xFF1E3A5F),
            trimColor = Color(0xFF7DD3FC),
            accentOverride = Color(0xFF38BDF8),
            currency = CurrencyType.COINS,
            cost = 580
        ),
        GunSkinSpec(
            id = "solar_gilded",
            name = "Solar Gilded",
            subtitle = "Ceremonial gold-trimmed barrel and radiant amber bolts.",
            bodyColor = Color(0xFF422006),
            trimColor = CoinGold,
            accentOverride = CoinGold,
            currency = CurrencyType.COINS,
            cost = 980
        ),
        GunSkinSpec(
            id = "crimson_forge",
            name = "Crimson Forge",
            subtitle = "Superheated foundry alloy firing searing scarlet rounds.",
            bodyColor = Color(0xFF450A0A),
            trimColor = Color(0xFFFCA5A5),
            accentOverride = Color(0xFFFB7185),
            currency = CurrencyType.GEMS,
            cost = 14
        ),
        GunSkinSpec(
            id = "hypernova_prism",
            name = "Hypernova Prism",
            subtitle = "Experimental emerald-violet finish with prismatic bolts.",
            bodyColor = Color(0xFF2E1065),
            trimColor = GemEmerald,
            accentOverride = GemEmerald,
            currency = CurrencyType.GEMS,
            cost = 26
        )
    )

    val defaultPlayerSkin: PlayerSkinSpec = playerSkins.first()
    val defaultGunSkin: GunSkinSpec = gunSkins.first()

    private val allGunSkinsById: Map<String, GunSkinSpec> = buildMap {
        gunSkins.forEach { put(it.id, it) }
        perWeaponExclusiveSkins.values.flatten().forEach { put(it.id, it) }
    }

    fun gunSkinsForWeapon(weapon: WeaponSpec): List<GunSkinSpec> =
        gunSkinsForWeapon(weapon.id)

    fun gunSkinsForWeapon(weaponId: String): List<GunSkinSpec> {
        val weapon = WeaponCatalog.byId(weaponId)
        val factoryStarter = defaultGunSkin.copy(
            subtitle = "Original ${weapon.name} factory chassis & energy signature.",
            weaponId = weapon.id
        )
        val exclusives = perWeaponExclusiveSkins[weapon.id] ?: gunSkins.drop(1)
        return listOf(factoryStarter) + exclusives
    }

    fun gunSkinForWeapon(weaponId: String, skinId: String): GunSkinSpec? {
        if (skinId == DEFAULT_GUN_SKIN_ID) {
            return gunSkinsForWeapon(weaponId).first()
        }
        return perWeaponExclusiveSkins[weaponId]?.firstOrNull { it.id == skinId }
            ?: gunSkins.firstOrNull { it.id == skinId }
    }

    fun playerSkinById(id: String): PlayerSkinSpec =
        playerSkins.firstOrNull { it.id == id } ?: defaultPlayerSkin

    fun gunSkinById(id: String): GunSkinSpec =
        allGunSkinsById[id] ?: defaultGunSkin
}
