package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StaminaSky
import com.example.ui.theme.WarningAmber

enum class DialogSpeaker(
    val codeName: String,
    val roleLabel: String,
    val color: Color
) {
    DIRECTOR_VEX("COMMANDER VEX", "MISSION CONTROL", NeonCyan),
    OPERATIVE_K7("OPERATIVE K-7", "FIELD PILOT", GemEmerald),
    ARMORY_CORE("ARMORY TECH", "WEAPON SUPPORT", CoinGold),
    BROKER_NYX("NYX", "SCOUT & INTEL", PlasmaViolet),
    ORBITAL_RELAY("RELAY STATION", "RADAR", StaminaSky),
    CORE_TELEMETRY("ALERT SYSTEM", "WARNING", DangerCrimson)
}

enum class FilmFxStyle {
    SCAN_GRID,
    RAIN_STREAKS,
    PLASMA_SPARKS,
    LASER_HEIST,
    SINGULARITY_PULSE
}

data class CutsceneScene(
    val sceneCode: String,
    val speakerEnum: DialogSpeaker,
    val speaker: String,
    val title: String,
    val dialogue: String,
    val accentColor: Color,
    val fxStyle: FilmFxStyle = FilmFxStyle.SCAN_GRID
)

data class CutsceneFilmSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val unlockStageId: Int,
    val linkedStageId: Int? = null,
    val accentColor: Color,
    val scenes: List<CutsceneScene>
)

data class LiveEventSpec(
    val id: String,
    val code: String,
    val title: String,
    val subtitle: String,
    val scheduleBadge: String,
    val filmId: String,
    val accentColor: Color,
    val enemyHpMultiplier: Float,
    val enemySpeedMultiplier: Float,
    val waveCount: Int,
    val mutators: Set<ChallengeMutator>,
    val coinReward: Int,
    val gemReward: Int
)

object StoryFilmCatalog {
    val films: List<CutsceneFilmSpec> = listOf(
        CutsceneFilmSpec(
            id = "dialog_sec_01",
            title = "Stage 01: The City Under Attack",
            subtitle = "Act I • Neon Courtyard",
            tag = "STORY 01",
            unlockStageId = 1,
            linkedStageId = 1,
            accentColor = NeonCyan,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 3",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "THE DRONES TURNED AGAINST US",
                    dialogue = "Earlier tonight, a strange signal took control of every security robot in the city. People are safe inside the shelters, but the streets are blocked by rogue drones.",
                    accentColor = NeonCyan,
                    fxStyle = FilmFxStyle.RAIN_STREAKS
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 3",
                    speakerEnum = DialogSpeaker.ARMORY_CORE,
                    speaker = "ARMORY TECH",
                    title = "READY FOR ACTION",
                    dialogue = "Use your left thumb to move and your right thumb to aim and fire. Pick up coins and gems dropped by enemies to buy stronger weapons and upgrade your pilot.",
                    accentColor = CoinGold,
                    fxStyle = FilmFxStyle.SCAN_GRID
                ),
                CutsceneScene(
                    sceneCode = "PART 3 / 3",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "FIRST MISSION",
                    dialogue = "Understood. I will clear the courtyard first and track down where that signal is coming from.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_02",
            title = "Stage 02: Inside the Factory",
            subtitle = "Act I • Foundry Core",
            tag = "STORY 02",
            unlockStageId = 2,
            linkedStageId = 2,
            accentColor = WarningAmber,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.ORBITAL_RELAY,
                    speaker = "RELAY STATION",
                    title = "SIGNAL FOUND",
                    dialogue = "Good work in the courtyard. We traced the robot signal directly to the old metal factory. The machines inside are building new drones nonstop.",
                    accentColor = StaminaSky,
                    fxStyle = FilmFxStyle.SCAN_GRID
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "STOPPING THE ASSEMBLY LINE",
                    dialogue = "I will use the pillars for cover, take out the shielded guards, and shut the factory down.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_03",
            title = "Stage 03: Cold Tunnels",
            subtitle = "Act I • Cryo Conduit",
            tag = "STORY 03",
            unlockStageId = 3,
            linkedStageId = 3,
            accentColor = StaminaSky,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.CORE_TELEMETRY,
                    speaker = "ALERT SYSTEM",
                    title = "EXPLODING DRONES AHEAD",
                    dialogue = "The factory is offline, so the enemy rerouted power through the freezing cooling tunnels. Watch out for fast drones that explode when they get close.",
                    accentColor = DangerCrimson,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "KEEP MOVING",
                    dialogue = "Use your Boost button whenever a group rushes toward you. It pushes nearby enemies back and keeps you safe.",
                    accentColor = StaminaSky,
                    fxStyle = FilmFxStyle.SCAN_GRID
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_04",
            title = "Stage 04: The First Warden",
            subtitle = "Act I • Reactor Vault",
            tag = "STORY 04",
            unlockStageId = 4,
            linkedStageId = 4,
            accentColor = PlasmaViolet,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "POWER VAULT AHEAD",
                    dialogue = "You reached the city's main power vault. A giant armored boss called the Apex Warden is guarding the room.",
                    accentColor = PlasmaViolet,
                    fxStyle = FilmFxStyle.LASER_HEIST
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "TIME TO FINISH ACT I",
                    dialogue = "I will dodge its wide shots around the pillars and recover the vault records once it falls.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_05",
            title = "Stage 05: Below the City",
            subtitle = "Act II • Obsidian Spire",
            tag = "STORY 05",
            unlockStageId = 5,
            linkedStageId = 5,
            accentColor = GemEmerald,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.BROKER_NYX,
                    speaker = "NYX",
                    title = "HIDDEN BASE DISCOVERED",
                    dialogue = "The power vault records show the real robot factory is buried deep underground in a place called the Shadow Grid.",
                    accentColor = PlasmaViolet,
                    fxStyle = FilmFxStyle.LASER_HEIST
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "HEADING DOWN",
                    dialogue = "Enemies down here have stronger armor. I will stay sharp and fight through them.",
                    accentColor = NeonCyan,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_06",
            title = "Stage 06: Two Wardens",
            subtitle = "Act II • Apex Citadel",
            tag = "STORY 06",
            unlockStageId = 6,
            linkedStageId = 6,
            accentColor = DangerCrimson,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.CORE_TELEMETRY,
                    speaker = "ALERT SYSTEM",
                    title = "LOCKDOWN ACTIVE",
                    dialogue = "Two Apex Wardens are defending the underground fortress at the same time. Separate them by moving around the four corner blocks.",
                    accentColor = DangerCrimson,
                    fxStyle = FilmFxStyle.SINGULARITY_PULSE
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "READY FOR THEM",
                    dialogue = "One at a time. Let's clear the Citadel.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_07",
            title = "Stage 07: The Fuel Lines",
            subtitle = "Act II • Laser Refinery",
            tag = "STORY 07",
            unlockStageId = 7,
            linkedStageId = 7,
            accentColor = WarningAmber,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "CUT THEIR POWER",
                    dialogue = "This refinery fuels every enemy machine underground. Many ranged drones guard the narrow hallways, so dodge sideways when they fire.",
                    accentColor = WarningAmber,
                    fxStyle = FilmFxStyle.LASER_HEIST
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_08",
            title = "Stage 08: The Underground Train",
            subtitle = "Act II • Mag-Rail Subway",
            tag = "STORY 08",
            unlockStageId = 8,
            linkedStageId = 8,
            accentColor = StaminaSky,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.BROKER_NYX,
                    speaker = "NYX",
                    title = "ORDERS FROM THE SKY",
                    dialogue = "The refinery is out! We just caught a message from above—the enemy army is taking orders from a station in orbit.",
                    accentColor = PlasmaViolet,
                    fxStyle = FilmFxStyle.RAIN_STREAKS
                ),
                CutsceneScene(
                    sceneCode = "PART 2 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "BOARDING THE TRAIN",
                    dialogue = "I will clear the train platform and take the line straight to the space elevator.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_09",
            title = "Stage 09: Riding to Orbit",
            subtitle = "Act III • Skyline Elevator",
            tag = "STORY 09",
            unlockStageId = 9,
            linkedStageId = 9,
            accentColor = PlasmaViolet,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.ORBITAL_RELAY,
                    speaker = "RELAY STATION",
                    title = "ASCENDING FAST",
                    dialogue = "The cargo lift is rising toward the enemy space station. There is very little cover on this platform, so keep moving.",
                    accentColor = PlasmaViolet,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_10",
            title = "Stage 10: Jamming Towers",
            subtitle = "Act III • Ion Array Deck",
            tag = "STORY 10",
            unlockStageId = 10,
            linkedStageId = 10,
            accentColor = GemEmerald,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "OPENING THE HANGAR",
                    dialogue = "You made it aboard the station. Knock out the defenders on this deck so we can reach the main command bridge.",
                    accentColor = GemEmerald,
                    fxStyle = FilmFxStyle.SCAN_GRID
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_11",
            title = "Stage 11: Broken Hangar",
            subtitle = "Act III • Shattered Hangar",
            tag = "STORY 11",
            unlockStageId = 11,
            linkedStageId = 11,
            accentColor = DangerCrimson,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.OPERATIVE_K7,
                    speaker = "OPERATIVE K-7",
                    title = "NEARLY AT COMMAND",
                    dialogue = "The hangar doors burst open and fast exploding drones are pouring out. Clear them quickly to reach the final bridge door.",
                    accentColor = DangerCrimson,
                    fxStyle = FilmFxStyle.PLASMA_SPARKS
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_12",
            title = "Stage 12: Station Bridge",
            subtitle = "Act III • Orbital Command",
            tag = "STORY 12",
            unlockStageId = 12,
            linkedStageId = 12,
            accentColor = CoinGold,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "CAPTURING THE SIGNAL",
                    dialogue = "You are on the command bridge. Defeat its guards so we can see who is behind the entire invasion.",
                    accentColor = CoinGold,
                    fxStyle = FilmFxStyle.LASER_HEIST
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_13",
            title = "Stage 13: The True Source",
            subtitle = "Act IV • Event Horizon",
            tag = "STORY 13",
            unlockStageId = 13,
            linkedStageId = 13,
            accentColor = PlasmaViolet,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.CORE_TELEMETRY,
                    speaker = "ALERT SYSTEM",
                    title = "A DEEPER ENEMY",
                    dialogue = "The space station was only passing along orders from a huge energy core called the Singularity Core. It is time to shut it down.",
                    accentColor = DangerCrimson,
                    fxStyle = FilmFxStyle.SINGULARITY_PULSE
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_14",
            title = "Stage 14: Pillar Maze",
            subtitle = "Act IV • Quantum Labyrinth",
            tag = "STORY 14",
            unlockStageId = 14,
            linkedStageId = 14,
            accentColor = GemEmerald,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.ARMORY_CORE,
                    speaker = "ARMORY TECH",
                    title = "WATCH THE ANGLES",
                    dialogue = "Eight tall pillars fill this room. Use them to block incoming fire and bounce shots around corners.",
                    accentColor = CoinGold,
                    fxStyle = FilmFxStyle.LASER_HEIST
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_15",
            title = "Stage 15: Outside the Throne",
            subtitle = "Act IV • Antimatter Gate",
            tag = "STORY 15",
            unlockStageId = 15,
            linkedStageId = 15,
            accentColor = StaminaSky,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "FIVE HARD WAVES",
                    dialogue = "This gate is the last barrier before the Singularity Throne. Take your time, upgrade your gear with gems, and push through.",
                    accentColor = StaminaSky,
                    fxStyle = FilmFxStyle.SINGULARITY_PULSE
                )
            )
        ),
        CutsceneFilmSpec(
            id = "dialog_sec_16",
            title = "Stage 16: Singularity Throne",
            subtitle = "Act IV • Sector 16",
            tag = "STORY 16",
            unlockStageId = 16,
            linkedStageId = 16,
            accentColor = DangerCrimson,
            scenes = listOf(
                CutsceneScene(
                    sceneCode = "PART 1 / 2",
                    speakerEnum = DialogSpeaker.DIRECTOR_VEX,
                    speaker = "COMMANDER VEX",
                    title = "HOLDING THE LINE",
                    dialogue = "Six Apex Wardens stand inside the throne room. Defeat them to break open the final chapters of this war.",
                    accentColor = DangerCrimson,
                    fxStyle = FilmFxStyle.SINGULARITY_PULSE
                )
            )
        )
    ) + StoryExpansionCatalog.films

    // Live Events removed from Missions (#21)
    val liveEvents: List<LiveEventSpec> = emptyList()

    fun filmById(id: String): CutsceneFilmSpec? = films.firstOrNull { it.id == id }
    fun dialogForStage(stageId: Int): CutsceneFilmSpec? = films.firstOrNull { it.linkedStageId == stageId }
}
