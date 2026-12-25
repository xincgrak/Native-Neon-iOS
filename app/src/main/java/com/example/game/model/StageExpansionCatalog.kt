package com.example.game.model

import androidx.compose.ui.graphics.Color

internal object StageExpansionCatalog {
    val stages: List<StageSpec> = listOf(
        // === ACT V: ABYSSAL RIFT (SEC-17 .. SEC-20) ===
        StageSpec(
            id = 17,
            code = "SEC-17",
            chapter = "Act V: Abyssal Rift",
            title = "Basalt Fracture",
            subtitle = "Shattered mantle trenches swarming with Rift Drones.",
            loreBriefing = "Beneath the collapsed Singularity Throne, tectonic fractures expose ancient geothermal relays still pumping corrupted power.",
            themeColor = Color(0xFFFB923C),
            recommendedPower = 17,
            coinReward = 4300,
            firstClearGemReward = 55,
            repeatGemReward = 14,
            enemyHpMultiplier = 3.20f,
            enemySpeedMultiplier = 1.32f,
            introCutsceneId = "dialog_sec_17",
            obstacles = listOf(
                ArenaObstacle(220f, 380f, 180f, 100f),
                ArenaObstacle(800f, 380f, 180f, 100f),
                ArenaObstacle(490f, 750f, 220f, 110f),
                ArenaObstacle(220f, 1120f, 180f, 100f),
                ArenaObstacle(800f, 1120f, 180f, 100f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 26, EnemyKind.GRUNT to 18), 0.42f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 11, EnemyKind.RANGER to 16), 0.43f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.BOMBER to 14), 0.44f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 5, EnemyKind.RANGER to 16, EnemyKind.SHIELD_BRUTE to 8), 0.44f)
            )
        ),
        StageSpec(
            id = 18,
            code = "SEC-18",
            chapter = "Act V: Abyssal Rift",
            title = "Pyroclast Forge",
            subtitle = "Deep-mantle foundry churning Volatile & Brute squads.",
            loreBriefing = "Subterranean smelters forge obsidian-plated drones faster than surface defense grids can track them.",
            themeColor = Color(0xFFF97316),
            recommendedPower = 18,
            coinReward = 4650,
            firstClearGemReward = 60,
            repeatGemReward = 15,
            enemyHpMultiplier = 3.40f,
            enemySpeedMultiplier = 1.33f,
            introCutsceneId = "dialog_sec_18",
            obstacles = listOf(
                ArenaObstacle(310f, 410f, 120f, 200f),
                ArenaObstacle(770f, 410f, 120f, 200f),
                ArenaObstacle(310f, 990f, 120f, 200f),
                ArenaObstacle(770f, 990f, 120f, 200f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.BOMBER to 16, EnemyKind.GRUNT to 20), 0.41f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 12, EnemyKind.RANGER to 18), 0.42f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 5, EnemyKind.BOMBER to 16), 0.43f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.SHIELD_BRUTE to 10), 0.44f)
            )
        ),
        StageSpec(
            id = 19,
            code = "SEC-19",
            chapter = "Act V: Abyssal Rift",
            title = "Sulfur Vent Crossway",
            subtitle = "Rapid sniper lanes across staggered rift shields.",
            loreBriefing = "Plasma Rangers nest atop pressurized thermal vents, turning the crossway into a deadly gauntlet of overlapping beams.",
            themeColor = Color(0xFFFACC15),
            recommendedPower = 19,
            coinReward = 5000,
            firstClearGemReward = 64,
            repeatGemReward = 16,
            enemyHpMultiplier = 3.60f,
            enemySpeedMultiplier = 1.35f,
            introCutsceneId = "dialog_sec_19",
            obstacles = listOf(
                ArenaObstacle(460f, 300f, 280f, 80f),
                ArenaObstacle(200f, 750f, 220f, 90f),
                ArenaObstacle(780f, 750f, 220f, 90f),
                ArenaObstacle(460f, 1220f, 280f, 80f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.RANGER to 20, EnemyKind.SWARMER to 24), 0.40f),
                WaveConfig(2, mapOf(EnemyKind.BOMBER to 16, EnemyKind.SHIELD_BRUTE to 12), 0.42f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 5, EnemyKind.RANGER to 18), 0.43f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.BOMBER to 18, EnemyKind.RANGER to 14), 0.43f)
            )
        ),
        StageSpec(
            id = 20,
            code = "SEC-20",
            chapter = "Act V: Abyssal Rift",
            title = "Magma Caldera",
            subtitle = "Five-wave Rift climax defending the subterranean teleporter.",
            loreBriefing = "At the bottom of the Abyssal Rift sits a high-energy orbital warp ring. Break its Warden cohort to launch straight into the Astral Shipyard.",
            themeColor = Color(0xFFEF4444),
            recommendedPower = 20,
            coinReward = 5400,
            firstClearGemReward = 72,
            repeatGemReward = 18,
            enemyHpMultiplier = 3.85f,
            enemySpeedMultiplier = 1.36f,
            introCutsceneId = "dialog_sec_20",
            obstacles = listOf(
                ArenaObstacle(280f, 400f, 140f, 140f),
                ArenaObstacle(780f, 400f, 140f, 140f),
                ArenaObstacle(530f, 740f, 140f, 140f),
                ArenaObstacle(280f, 1080f, 140f, 140f),
                ArenaObstacle(780f, 1080f, 140f, 140f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 28, EnemyKind.GRUNT to 22), 0.40f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 13, EnemyKind.BOMBER to 18), 0.41f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 5, EnemyKind.RANGER to 18), 0.42f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.SHIELD_BRUTE to 12), 0.42f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.BOMBER to 16, EnemyKind.RANGER to 16), 0.43f)
            )
        ),

        // === ACT VI: ASTRAL SHIPYARD (SEC-21 .. SEC-24) ===
        StageSpec(
            id = 21,
            code = "SEC-21",
            chapter = "Act VI: Astral Shipyard",
            title = "Drydock Keel",
            subtitle = "Hijacked orbital warship hull with long spine cover.",
            loreBriefing = "The Caldera warp ring dropped you aboard an orbital fleet shipyard where automated cradles assemble dreadnought swarms.",
            themeColor = Color(0xFF38BDF8),
            recommendedPower = 21,
            coinReward = 5800,
            firstClearGemReward = 76,
            repeatGemReward = 19,
            enemyHpMultiplier = 4.10f,
            enemySpeedMultiplier = 1.38f,
            introCutsceneId = "dialog_sec_21",
            obstacles = listOf(
                ArenaObstacle(510f, 300f, 180f, 240f),
                ArenaObstacle(510f, 1060f, 180f, 240f),
                ArenaObstacle(200f, 720f, 140f, 160f),
                ArenaObstacle(860f, 720f, 140f, 160f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 24, EnemyKind.RANGER to 20), 0.40f),
                WaveConfig(2, mapOf(EnemyKind.SWARMER to 32, EnemyKind.BOMBER to 18), 0.40f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.SHIELD_BRUTE to 12), 0.42f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.RANGER to 18), 0.42f)
            )
        ),
        StageSpec(
            id = 22,
            code = "SEC-22",
            chapter = "Act VI: Astral Shipyard",
            title = "Gantry Catwalks",
            subtitle = "Dense crane stanchions favor bounce & burst weapons.",
            loreBriefing = "Overhead assembly gantries seal escape corridors while Ranger firing teams sweep the steel catwalks.",
            themeColor = Color(0xFF60A5FA),
            recommendedPower = 22,
            coinReward = 6200,
            firstClearGemReward = 80,
            repeatGemReward = 20,
            enemyHpMultiplier = 4.35f,
            enemySpeedMultiplier = 1.40f,
            introCutsceneId = "dialog_sec_22",
            obstacles = listOf(
                ArenaObstacle(240f, 340f, 110f, 110f),
                ArenaObstacle(850f, 340f, 110f, 110f),
                ArenaObstacle(400f, 640f, 110f, 110f),
                ArenaObstacle(690f, 640f, 110f, 110f),
                ArenaObstacle(400f, 960f, 110f, 110f),
                ArenaObstacle(690f, 960f, 110f, 110f),
                ArenaObstacle(240f, 1240f, 110f, 110f),
                ArenaObstacle(850f, 1240f, 110f, 110f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.RANGER to 22, EnemyKind.BOMBER to 18), 0.39f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 14, EnemyKind.SWARMER to 30), 0.40f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.BOMBER to 18), 0.41f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.SHIELD_BRUTE to 14, EnemyKind.RANGER to 18), 0.42f)
            )
        ),
        StageSpec(
            id = 23,
            code = "SEC-23",
            chapter = "Act VI: Astral Shipyard",
            title = "Starlight Fuel Docks",
            subtitle = "Volatile Cores flood wide open plasma fueling bays.",
            loreBriefing = "Ruptured plasma tanks scatter across the Astral Dock—every Volatile explosion threatens to chain across the deck.",
            themeColor = Color(0xFF2DD4BF),
            recommendedPower = 23,
            coinReward = 6650,
            firstClearGemReward = 85,
            repeatGemReward = 21,
            enemyHpMultiplier = 4.60f,
            enemySpeedMultiplier = 1.42f,
            introCutsceneId = "dialog_sec_23",
            obstacles = listOf(
                ArenaObstacle(260f, 500f, 160f, 120f),
                ArenaObstacle(780f, 500f, 160f, 120f),
                ArenaObstacle(260f, 980f, 160f, 120f),
                ArenaObstacle(780f, 980f, 160f, 120f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.BOMBER to 22, EnemyKind.SWARMER to 32), 0.38f),
                WaveConfig(2, mapOf(EnemyKind.GRUNT to 26, EnemyKind.RANGER to 20, EnemyKind.SHIELD_BRUTE to 12), 0.39f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.BOMBER to 20), 0.41f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.RANGER to 20), 0.41f)
            )
        ),
        StageSpec(
            id = 24,
            code = "SEC-24",
            chapter = "Act VI: Astral Shipyard",
            title = "Dreadnought Bridge",
            subtitle = "Command deck showdown against eight flagship Wardens.",
            loreBriefing = "Storm the flagship Dreadnought Bridge to pull Chronos Spire telemetry and wipe out the shipyard's automated fleet commander.",
            themeColor = Color(0xFFC084FC),
            recommendedPower = 24,
            coinReward = 7200,
            firstClearGemReward = 95,
            repeatGemReward = 24,
            enemyHpMultiplier = 4.90f,
            enemySpeedMultiplier = 1.44f,
            introCutsceneId = "dialog_sec_24",
            obstacles = listOf(
                ArenaObstacle(340f, 440f, 130f, 180f),
                ArenaObstacle(730f, 440f, 130f, 180f),
                ArenaObstacle(340f, 980f, 130f, 180f),
                ArenaObstacle(730f, 980f, 130f, 180f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SHIELD_BRUTE to 16, EnemyKind.RANGER to 22), 0.38f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.SWARMER to 30, EnemyKind.BOMBER to 20), 0.40f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.SHIELD_BRUTE to 14), 0.40f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.RANGER to 22), 0.40f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.BOMBER to 22, EnemyKind.SHIELD_BRUTE to 14), 0.42f)
            )
        ),

        // === ACT VII: CHRONOS SPIRE (SEC-25 .. SEC-28) ===
        StageSpec(
            id = 25,
            code = "SEC-25",
            chapter = "Act VII: Chronos Spire",
            title = "Archive Atrium",
            subtitle = "Hyper-accelerated enemy drones inside the cyber databanks.",
            loreBriefing = "Chronos Spire houses the Legion's neural combat archives. Defenses here predict trajectories and accelerate by +46%.",
            themeColor = Color(0xFF10F4B2),
            recommendedPower = 25,
            coinReward = 7700,
            firstClearGemReward = 100,
            repeatGemReward = 25,
            enemyHpMultiplier = 5.20f,
            enemySpeedMultiplier = 1.46f,
            introCutsceneId = "dialog_sec_25",
            obstacles = listOf(
                ArenaObstacle(500f, 360f, 200f, 100f),
                ArenaObstacle(240f, 750f, 160f, 140f),
                ArenaObstacle(800f, 750f, 160f, 140f),
                ArenaObstacle(500f, 1140f, 200f, 100f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 36, EnemyKind.GRUNT to 28), 0.37f),
                WaveConfig(2, mapOf(EnemyKind.RANGER to 24, EnemyKind.SHIELD_BRUTE to 16), 0.38f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.BOMBER to 22), 0.40f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.SHIELD_BRUTE to 16), 0.40f)
            )
        ),
        StageSpec(
            id = 26,
            code = "SEC-26",
            chapter = "Act VII: Chronos Spire",
            title = "Pendulum Hall",
            subtitle = "Minimal cover arena demanding Overdrive & Boost control.",
            loreBriefing = "Two narrow monoliths split a cavernous server hall where fast Wardens flank from all four perimeter walls.",
            themeColor = Color(0xFF22D3EE),
            recommendedPower = 26,
            coinReward = 8200,
            firstClearGemReward = 106,
            repeatGemReward = 26,
            enemyHpMultiplier = 5.50f,
            enemySpeedMultiplier = 1.48f,
            introCutsceneId = "dialog_sec_26",
            obstacles = listOf(
                ArenaObstacle(260f, 740f, 130f, 130f),
                ArenaObstacle(810f, 740f, 130f, 130f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.BOMBER to 24, EnemyKind.RANGER to 24), 0.37f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 18, EnemyKind.SWARMER to 36), 0.38f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.GRUNT to 28), 0.40f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 9, EnemyKind.RANGER to 24), 0.40f)
            )
        ),
        StageSpec(
            id = 27,
            code = "SEC-27",
            chapter = "Act VII: Chronos Spire",
            title = "Clone Foundry",
            subtitle = "Twin cloning chambers swarming with nonstop elite waves.",
            loreBriefing = "Destroy the Spire's autonomous drone-replication vats before the Legion rebuilds its entire orbital Armada.",
            themeColor = Color(0xFFE879F9),
            recommendedPower = 27,
            coinReward = 8750,
            firstClearGemReward = 112,
            repeatGemReward = 28,
            enemyHpMultiplier = 5.80f,
            enemySpeedMultiplier = 1.50f,
            introCutsceneId = "dialog_sec_27",
            obstacles = listOf(
                ArenaObstacle(200f, 360f, 160f, 160f),
                ArenaObstacle(840f, 360f, 160f, 160f),
                ArenaObstacle(520f, 740f, 160f, 120f),
                ArenaObstacle(200f, 1080f, 160f, 160f),
                ArenaObstacle(840f, 1080f, 160f, 160f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 40, EnemyKind.BOMBER to 24), 0.36f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 18, EnemyKind.RANGER to 26), 0.38f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.BOMBER to 24), 0.39f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 9, EnemyKind.SHIELD_BRUTE to 18), 0.40f)
            )
        ),
        StageSpec(
            id = 28,
            code = "SEC-28",
            chapter = "Act VII: Chronos Spire",
            title = "Paradox Apex",
            subtitle = "Act VII summit clash with 10-Warden security protocol.",
            loreBriefing = "Chronos Spire's summit shield locks onto Eclipse Bastion. Purge ten Apex Wardens to seize the lunar cipher.",
            themeColor = Color(0xFFF43F5E),
            recommendedPower = 28,
            coinReward = 9300,
            firstClearGemReward = 120,
            repeatGemReward = 30,
            enemyHpMultiplier = 6.15f,
            enemySpeedMultiplier = 1.52f,
            introCutsceneId = "dialog_sec_28",
            obstacles = listOf(
                ArenaObstacle(300f, 400f, 140f, 140f),
                ArenaObstacle(760f, 400f, 140f, 140f),
                ArenaObstacle(300f, 1060f, 140f, 140f),
                ArenaObstacle(760f, 1060f, 140f, 140f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 30, EnemyKind.RANGER to 26, EnemyKind.BOMBER to 22), 0.36f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 7, EnemyKind.SHIELD_BRUTE to 18), 0.38f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 8, EnemyKind.RANGER to 26), 0.38f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 9, EnemyKind.BOMBER to 24), 0.39f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 10, EnemyKind.SHIELD_BRUTE to 16), 0.40f)
            )
        ),

        // === ACT VIII: ECLIPSE BASTION (SEC-29 .. SEC-32) ===
        StageSpec(
            id = 29,
            code = "SEC-29",
            chapter = "Act VIII: Eclipse Bastion",
            title = "Lunar Crater",
            subtitle = "Outer lunar perimeter under orbital plasma artillery.",
            loreBriefing = "The Chronos cipher drops you onto the airless moon fortress of Eclipse Bastion. Heavy armored defenders guard the outer craters.",
            themeColor = Color(0xFF94A3B8),
            recommendedPower = 29,
            coinReward = 9900,
            firstClearGemReward = 126,
            repeatGemReward = 32,
            enemyHpMultiplier = 6.50f,
            enemySpeedMultiplier = 1.54f,
            introCutsceneId = "dialog_sec_29",
            obstacles = listOf(
                ArenaObstacle(220f, 450f, 200f, 95f),
                ArenaObstacle(780f, 450f, 200f, 95f),
                ArenaObstacle(490f, 750f, 220f, 100f),
                ArenaObstacle(220f, 1050f, 200f, 95f),
                ArenaObstacle(780f, 1050f, 200f, 95f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SHIELD_BRUTE to 20, EnemyKind.SWARMER to 40), 0.36f),
                WaveConfig(2, mapOf(EnemyKind.RANGER to 28, EnemyKind.BOMBER to 26), 0.36f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 9, EnemyKind.SHIELD_BRUTE to 18), 0.38f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 10, EnemyKind.RANGER to 28), 0.38f)
            )
        ),
        StageSpec(
            id = 30,
            code = "SEC-30",
            chapter = "Act VIII: Eclipse Bastion",
            title = "Umbral Trench",
            subtitle = "Razor corridor walls built for heavy MGs & railguns.",
            loreBriefing = "Dual trench bulkheads force close-quarters ambushes inside the Bastion's shadow ring.",
            themeColor = Color(0xFF818CF8),
            recommendedPower = 30,
            coinReward = 10500,
            firstClearGemReward = 132,
            repeatGemReward = 33,
            enemyHpMultiplier = 6.85f,
            enemySpeedMultiplier = 1.56f,
            introCutsceneId = "dialog_sec_30",
            obstacles = listOf(
                ArenaObstacle(280f, 320f, 110f, 340f),
                ArenaObstacle(810f, 320f, 110f, 340f),
                ArenaObstacle(280f, 940f, 110f, 340f),
                ArenaObstacle(810f, 940f, 110f, 340f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.BOMBER to 28, EnemyKind.GRUNT to 32), 0.35f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 22, EnemyKind.RANGER to 28), 0.36f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 10, EnemyKind.BOMBER to 26), 0.37f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 11, EnemyKind.SHIELD_BRUTE to 20), 0.38f)
            )
        ),
        StageSpec(
            id = 31,
            code = "SEC-31",
            chapter = "Act VIII: Eclipse Bastion",
            title = "Eclipse Bulwark",
            subtitle = "Armored siege bastions defending the Prime Gate.",
            loreBriefing = "Six reinforced pillars house Eclipse Bulwark's last automated army before the Prime Core Vault.",
            themeColor = Color(0xFFA855F7),
            recommendedPower = 31,
            coinReward = 11200,
            firstClearGemReward = 140,
            repeatGemReward = 35,
            enemyHpMultiplier = 7.20f,
            enemySpeedMultiplier = 1.58f,
            introCutsceneId = "dialog_sec_31",
            obstacles = listOf(
                ArenaObstacle(200f, 360f, 130f, 130f),
                ArenaObstacle(535f, 360f, 130f, 130f),
                ArenaObstacle(870f, 360f, 130f, 130f),
                ArenaObstacle(200f, 1110f, 130f, 130f),
                ArenaObstacle(535f, 1110f, 130f, 130f),
                ArenaObstacle(870f, 1110f, 130f, 130f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 44, EnemyKind.RANGER to 30), 0.35f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 9, EnemyKind.BOMBER to 28), 0.36f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 10, EnemyKind.SHIELD_BRUTE to 22), 0.37f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 11, EnemyKind.RANGER to 30, EnemyKind.BOMBER to 24), 0.38f)
            )
        ),
        StageSpec(
            id = 32,
            code = "SEC-32",
            chapter = "Act VIII: Eclipse Bastion",
            title = "Darkside Throne",
            subtitle = "Five-wave lunar siege breaking the Eclipse Bastion.",
            loreBriefing = "Twelve Apex Wardens lock down Darkside Throne. Topple the Bastion to tear open the dimensional path to Genesis Omega.",
            themeColor = Color(0xFFFB7185),
            recommendedPower = 32,
            coinReward = 12000,
            firstClearGemReward = 150,
            repeatGemReward = 38,
            enemyHpMultiplier = 7.60f,
            enemySpeedMultiplier = 1.60f,
            introCutsceneId = "dialog_sec_32",
            obstacles = listOf(
                ArenaObstacle(300f, 430f, 150f, 150f),
                ArenaObstacle(750f, 430f, 150f, 150f),
                ArenaObstacle(525f, 725f, 150f, 150f),
                ArenaObstacle(300f, 1020f, 150f, 150f),
                ArenaObstacle(750f, 1020f, 150f, 150f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 34, EnemyKind.SHIELD_BRUTE to 22, EnemyKind.RANGER to 28), 0.35f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 9, EnemyKind.BOMBER to 28), 0.36f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 10, EnemyKind.SHIELD_BRUTE to 22), 0.36f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 11, EnemyKind.RANGER to 30), 0.37f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 12, EnemyKind.BOMBER to 28, EnemyKind.SHIELD_BRUTE to 20), 0.38f)
            )
        ),

        // === ACT IX: GENESIS OMEGA (SEC-33 .. SEC-36) ===
        StageSpec(
            id = 33,
            code = "SEC-33",
            chapter = "Act IX: Genesis Omega",
            title = "Prime Threshold",
            subtitle = "Inner sanctum vanguard of the Origin Core.",
            loreBriefing = "Welcome to Genesis Omega—the ancient Origin Core cradle behind every sector invasion. Push across its crystalline threshold.",
            themeColor = Color(0xFFFBBF24),
            recommendedPower = 33,
            coinReward = 12800,
            firstClearGemReward = 160,
            repeatGemReward = 40,
            enemyHpMultiplier = 8.0f,
            enemySpeedMultiplier = 1.62f,
            introCutsceneId = "dialog_sec_33",
            obstacles = listOf(
                ArenaObstacle(460f, 340f, 280f, 95f),
                ArenaObstacle(200f, 750f, 160f, 160f),
                ArenaObstacle(840f, 750f, 160f, 160f),
                ArenaObstacle(460f, 1165f, 280f, 95f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 48, EnemyKind.BOMBER to 30), 0.34f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 24, EnemyKind.RANGER to 32), 0.35f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 11, EnemyKind.BOMBER to 28), 0.36f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 12, EnemyKind.SHIELD_BRUTE to 24), 0.37f)
            )
        ),
        StageSpec(
            id = 34,
            code = "SEC-34",
            chapter = "Act IX: Genesis Omega",
            title = "Aether Gauntlet",
            subtitle = "Diamond pillar lattice for maximum ricochet & rail precision.",
            loreBriefing = "Laser barriers pulse between eight Aether nodes while elite Wardens coordinate crossfire.",
            themeColor = Color(0xFF10F4B2),
            recommendedPower = 34,
            coinReward = 13600,
            firstClearGemReward = 172,
            repeatGemReward = 42,
            enemyHpMultiplier = 8.5f,
            enemySpeedMultiplier = 1.64f,
            introCutsceneId = "dialog_sec_34",
            obstacles = listOf(
                ArenaObstacle(220f, 360f, 110f, 110f),
                ArenaObstacle(545f, 360f, 110f, 110f),
                ArenaObstacle(870f, 360f, 110f, 110f),
                ArenaObstacle(380f, 740f, 110f, 110f),
                ArenaObstacle(710f, 740f, 110f, 110f),
                ArenaObstacle(220f, 1130f, 110f, 110f),
                ArenaObstacle(545f, 1130f, 110f, 110f),
                ArenaObstacle(870f, 1130f, 110f, 110f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.RANGER to 34, EnemyKind.BOMBER to 30), 0.34f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 11, EnemyKind.SHIELD_BRUTE to 24), 0.35f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 12, EnemyKind.RANGER to 32), 0.36f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 13, EnemyKind.BOMBER to 30, EnemyKind.SHIELD_BRUTE to 22), 0.36f)
            )
        ),
        StageSpec(
            id = 35,
            code = "SEC-35",
            chapter = "Act IX: Genesis Omega",
            title = "Omega Catalyst",
            subtitle = "Five-wave total war outside the Prime Genesis Core.",
            loreBriefing = "Only the Omega Catalyst chamber stands before the Origin Core heart. Every remaining Legion battalion stands in your way.",
            themeColor = Color(0xFF38BDF8),
            recommendedPower = 35,
            coinReward = 14500,
            firstClearGemReward = 185,
            repeatGemReward = 46,
            enemyHpMultiplier = 9.0f,
            enemySpeedMultiplier = 1.66f,
            introCutsceneId = "dialog_sec_35",
            obstacles = listOf(
                ArenaObstacle(280f, 440f, 160f, 120f),
                ArenaObstacle(760f, 440f, 160f, 120f),
                ArenaObstacle(280f, 1040f, 160f, 120f),
                ArenaObstacle(760f, 1040f, 160f, 120f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.SWARMER to 50, EnemyKind.GRUNT to 36, EnemyKind.BOMBER to 30), 0.33f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 26, EnemyKind.RANGER to 34), 0.34f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 12, EnemyKind.BOMBER to 30), 0.35f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 13, EnemyKind.SHIELD_BRUTE to 24), 0.35f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 14, EnemyKind.RANGER to 34, EnemyKind.BOMBER to 30), 0.36f)
            )
        ),
        StageSpec(
            id = 36,
            code = "SEC-36",
            chapter = "Act IX: Genesis Omega",
            title = "Genesis Omega Heart",
            subtitle = "Penultimate showdown: 16 Apex Wardens defend the Origin Core.",
            loreBriefing = "The Origin Matrix core hangs suspended above the Omega altar. Destroy the sixteen Apex Wardens—but deep space sensors detect a massive Black Hole opening just beyond the gate.",
            themeColor = Color(0xFFEF4444),
            recommendedPower = 36,
            coinReward = 18000,
            firstClearGemReward = 250,
            repeatGemReward = 60,
            enemyHpMultiplier = 9.6f,
            enemySpeedMultiplier = 1.70f,
            introCutsceneId = "dialog_sec_36",
            obstacles = listOf(
                ArenaObstacle(260f, 380f, 130f, 130f),
                ArenaObstacle(810f, 380f, 130f, 130f),
                ArenaObstacle(535f, 735f, 130f, 130f),
                ArenaObstacle(260f, 1090f, 130f, 130f),
                ArenaObstacle(810f, 1090f, 130f, 130f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.GRUNT to 38, EnemyKind.RANGER to 34, EnemyKind.BOMBER to 30), 0.33f),
                WaveConfig(2, mapOf(EnemyKind.SHIELD_BRUTE to 28, EnemyKind.SWARMER to 52, EnemyKind.RANGER to 34), 0.33f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 12, EnemyKind.BOMBER to 32, EnemyKind.SHIELD_BRUTE to 24), 0.34f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 14, EnemyKind.RANGER to 36, EnemyKind.BOMBER to 32), 0.34f),
                WaveConfig(5, mapOf(EnemyKind.APEX_BOSS to 16, EnemyKind.SHIELD_BRUTE to 28, EnemyKind.RANGER to 38), 0.35f)
            )
        ),

        // === ACT X: BLACK HOLE (FINAL STAGE — SEC-37) ===
        StageSpec(
            id = 37,
            code = "SEC-37",
            chapter = "Act X: Black Hole",
            title = "Black Hole",
            subtitle = "Final stage: 2.5x HP, 5.0x speed, Apex Wardens & White Holes.",
            loreBriefing = "At the edge of space lies the Black Hole itself. Every shadow here moves five times faster and endures more than twice the damage. Defeat the Apex Wardens and White Holes to finish the war for good.",
            themeColor = Color(0xFFE0F2FE),
            recommendedPower = 40,
            coinReward = 45000,
            firstClearGemReward = 500,
            repeatGemReward = 120,
            enemyHpMultiplier = 9.6f * 2.5f,     // Exact 2.5x of Stage 36 (24.0f)
            enemySpeedMultiplier = 1.70f * 5.0f, // Exact 5.0x of Stage 36 (8.5f)
            introCutsceneId = "dialog_sec_37",
            obstacles = listOf(
                ArenaObstacle(280f, 420f, 140f, 140f),
                ArenaObstacle(780f, 420f, 140f, 140f),
                ArenaObstacle(280f, 1040f, 140f, 140f),
                ArenaObstacle(780f, 1040f, 140f, 140f)
            ),
            waves = listOf(
                WaveConfig(1, mapOf(EnemyKind.APEX_BOSS to 2, EnemyKind.WHITE_HOLE to 1), 0.65f),
                WaveConfig(2, mapOf(EnemyKind.APEX_BOSS to 3, EnemyKind.WHITE_HOLE to 2), 0.60f),
                WaveConfig(3, mapOf(EnemyKind.APEX_BOSS to 4, EnemyKind.WHITE_HOLE to 3), 0.55f),
                WaveConfig(4, mapOf(EnemyKind.APEX_BOSS to 6, EnemyKind.WHITE_HOLE to 4), 0.50f)
            )
        )
    )
}
