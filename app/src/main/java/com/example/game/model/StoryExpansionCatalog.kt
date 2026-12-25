package com.example.game.model

import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StaminaSky
import com.example.ui.theme.WarningAmber

internal object StoryExpansionCatalog {
    private fun simpleDialog(
        stageId: Int,
        title: String,
        subtitle: String,
        tag: String,
        speaker: DialogSpeaker,
        headline: String,
        body: String,
        accent: androidx.compose.ui.graphics.Color,
        fx: FilmFxStyle = FilmFxStyle.SCAN_GRID
    ) = CutsceneFilmSpec(
        id = "dialog_sec_$stageId",
        title = "Stage $stageId: $title",
        subtitle = subtitle,
        tag = tag,
        unlockStageId = stageId,
        linkedStageId = stageId,
        accentColor = accent,
        scenes = listOf(
            CutsceneScene(
                sceneCode = "BRIEFING",
                speakerEnum = speaker,
                speaker = speaker.codeName,
                title = headline,
                dialogue = body,
                accentColor = accent,
                fxStyle = fx
            )
        )
    )

    val films: List<CutsceneFilmSpec> = listOf(
        simpleDialog(
            17, "Basalt Fracture", "Act V • Deep Crust", "STORY 17",
            DialogSpeaker.CORE_TELEMETRY, "A HIDDEN LAYER OPENS",
            "When the Singularity Throne collapsed, cracks opened deep underground. Old power lines are still running below the city.",
            WarningAmber, FilmFxStyle.PLASMA_SPARKS
        ),
        simpleDialog(
            18, "Pyroclast Forge", "Act V • Deep Forge", "STORY 18",
            DialogSpeaker.DIRECTOR_VEX, "STRONGER ARMOR",
            "This underground forge builds tough armored guards. Keep your weapon upgrades high before charging inside.",
            WarningAmber, FilmFxStyle.PLASMA_SPARKS
        ),
        simpleDialog(
            19, "Sulfur Crossway", "Act V • Open Lanes", "STORY 19",
            DialogSpeaker.ORBITAL_RELAY, "RANGED AMBUSH",
            "Ranged drones cover every walkway here. Move sideways and use the barriers to stay safe.",
            CoinGold, FilmFxStyle.LASER_HEIST
        ),
        simpleDialog(
            20, "Magma Caldera", "Act V • Secret Gate", "STORY 20",
            DialogSpeaker.BROKER_NYX, "A PORTAL TO SPACE",
            "A hidden teleporter sits at the bottom of the cavern. Clear the five waves guarding it to reach the enemy shipyard.",
            DangerCrimson, FilmFxStyle.SINGULARITY_PULSE
        ),
        simpleDialog(
            21, "Drydock Keel", "Act VI • Astral Shipyard", "STORY 21",
            DialogSpeaker.ORBITAL_RELAY, "ABOARD THE SHIPYARD",
            "The portal dropped you inside a massive orbital dock where new warships are being built. Stop the machines here.",
            StaminaSky
        ),
        simpleDialog(
            22, "Gantry Catwalks", "Act VI • Tight Walkways", "STORY 22",
            DialogSpeaker.ARMORY_CORE, "CLOSE QUARTERS",
            "Eight steel columns crowd this deck. Rapid-fire and bouncing weapons work well around tight turns.",
            NeonCyan, FilmFxStyle.LASER_HEIST
        ),
        simpleDialog(
            23, "Starlight Fuel Docks", "Act VI • Fuel Storage", "STORY 23",
            DialogSpeaker.CORE_TELEMETRY, "HIGH RISK",
            "Exploding drones are everywhere around the fuel tanks. Destroy them from a safe distance.",
            GemEmerald, FilmFxStyle.PLASMA_SPARKS
        ),
        simpleDialog(
            24, "Dreadnought Bridge", "Act VI • Flagship", "STORY 24",
            DialogSpeaker.DIRECTOR_VEX, "FLAGSHIP TAKEOVER",
            "Defeat the flagship's guards to recover the coordinates leading to Chronos Spire.",
            PlasmaViolet, FilmFxStyle.SINGULARITY_PULSE
        ),
        simpleDialog(
            25, "Archive Atrium", "Act VII • Chronos Spire", "STORY 25",
            DialogSpeaker.BROKER_NYX, "FASTER OPPONENTS",
            "Chronos Spire runs the enemy computer network. Drones here react quickly and move faster than ever.",
            GemEmerald
        ),
        simpleDialog(
            26, "Pendulum Hall", "Act VII • Main Floor", "STORY 26",
            DialogSpeaker.ORBITAL_RELAY, "LITTLE COVER",
            "Only two small blocks stand in this huge hall. Keep circling the arena and save Boost for tight spots.",
            NeonCyan, FilmFxStyle.RAIN_STREAKS
        ),
        simpleDialog(
            27, "Clone Foundry", "Act VII • Drone Vats", "STORY 27",
            DialogSpeaker.CORE_TELEMETRY, "NONSTOP WAVES",
            "This room keeps copying new drones. Clear the waves steadily so you do not get surrounded.",
            PlasmaViolet, FilmFxStyle.PLASMA_SPARKS
        ),
        simpleDialog(
            28, "Paradox Apex", "Act VII • Summit", "STORY 28",
            DialogSpeaker.DIRECTOR_VEX, "THE MOON CODE",
            "Beat the guards at the top of the spire to unlock the route to Eclipse Bastion on the moon.",
            DangerCrimson, FilmFxStyle.SINGULARITY_PULSE
        ),
        simpleDialog(
            29, "Lunar Crater", "Act VIII • Eclipse Bastion", "STORY 29",
            DialogSpeaker.ORBITAL_RELAY, "ON THE MOON",
            "You reached the dark side of the moon. Armored guards defend the outer craters.",
            StaminaSky
        ),
        simpleDialog(
            30, "Umbral Trench", "Act VIII • Long Walls", "STORY 30",
            DialogSpeaker.ARMORY_CORE, "PIERCING SHOTS HELPFUL",
            "Long trench walls funnel enemies straight down the middle lane. Piercing weapons clear them cleanly.",
            PlasmaViolet, FilmFxStyle.LASER_HEIST
        ),
        simpleDialog(
            31, "Eclipse Bulwark", "Act VIII • Inner Wall", "STORY 31",
            DialogSpeaker.BROKER_NYX, "ONE STEP LEFT",
            "Only one wall separates you from the moon fortress throne room. Fight smart around the six pillars.",
            PlasmaViolet
        ),
        simpleDialog(
            32, "Darkside Throne", "Act VIII • Lunar Boss", "STORY 32",
            DialogSpeaker.DIRECTOR_VEX, "BREAK THE FORTRESS",
            "Twelve Apex Wardens hold this throne room. Win here to open the gate to Genesis Omega.",
            DangerCrimson, FilmFxStyle.SINGULARITY_PULSE
        ),
        simpleDialog(
            33, "Prime Threshold", "Act IX • Genesis Omega", "STORY 33",
            DialogSpeaker.CORE_TELEMETRY, "NEAR THE END",
            "You stepped inside Genesis Omega, the main hub that started every attack since Stage 1.",
            CoinGold, FilmFxStyle.SINGULARITY_PULSE
        ),
        simpleDialog(
            34, "Aether Gauntlet", "Act IX • Lattice Hall", "STORY 34",
            DialogSpeaker.ARMORY_CORE, "STAY FOCUSED",
            "Eight crystal nodes divide the room while tough guards crossfire from every side.",
            GemEmerald, FilmFxStyle.LASER_HEIST
        ),
        simpleDialog(
            35, "Omega Catalyst", "Act IX • Outer Ring", "STORY 35",
            DialogSpeaker.DIRECTOR_VEX, "FINAL PREPARATION",
            "Clear these five intense waves to reach the Genesis Omega core chamber.",
            StaminaSky, FilmFxStyle.SINGULARITY_PULSE
        ),
        simpleDialog(
            36, "Genesis Omega Heart", "Act IX • Penultimate Battle", "STORY 36",
            DialogSpeaker.DIRECTOR_VEX, "ALMOST DONE",
            "Sixteen Apex Wardens protect the core. Yet our sensors show one final threat waiting beyond this room: the Black Hole.",
            DangerCrimson, FilmFxStyle.SINGULARITY_PULSE
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_37",
            title = "Stage 37: Black Hole",
            subtitle = "Act X • Final Stage",
            tag = "FINAL STAGE",
            unlockStageId = 37,
            linkedStageId = 37,
            accentColor = StaminaSky,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "FINAL 1 / 2",
                    speakerEnum = DialogSpeaker.CORE_TELEMETRY,
                    speaker = "ALERT SYSTEM",
                    title = "THE BLACK HOLE",
                    dialogue = "This is the final and hardest battle. Every enemy moves five times faster and takes more than double the damage of Stage 36. Both Apex Wardens and White Holes await you.",
                    accentColor = DangerCrimson,
                    fxStyle = FilmFxStyle.SINGULARITY_PULSE
                ),
                CutsceneScene(
                    sceneCode = "FINAL 2 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "ONE LAST FIGHT",
                    dialogue = "Everything we fought for comes down to this moment. I am going in to end it for good.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        )
    )
}
