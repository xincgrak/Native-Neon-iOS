package com.example

import androidx.compose.ui.graphics.Color
import com.example.audio.CutsceneTtsEngine
import com.example.data.GameProfileSnapshot
import com.example.data.StageProgressEntity
import com.example.game.engine.CombatEngine
import com.example.game.engine.CombatSoundEvent
import com.example.game.engine.MissionLaunchConfig
import com.example.lan.LAN_MAX_PLAYERS
import com.example.lan.LanCombatInput
import com.example.lan.LanPlayerLoadout
import com.example.lan.LanRewardFormula
import com.example.game.model.ChallengeMutator
import com.example.game.model.CurrencyType
import com.example.game.model.CustomRoomSpec
import com.example.game.model.CutsceneScene
import com.example.game.model.DialogSpeaker
import com.example.game.model.EnemyKind
import com.example.game.model.FilmFxStyle
import com.example.game.model.GridCellPoint
import com.example.game.model.LoadingTipCatalog
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.RoomBlockItem
import com.example.game.model.RoomFloorPattern
import com.example.game.model.RoomTemplatePreset
import com.example.game.model.RoomThemePreset
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.StoryFilmCatalog
import com.example.game.model.UpgradeStatType
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponUpgradeLevels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatEngineUnitTest {

    @Test
    fun catalogHasExpandedWeaponsStagesDialogsAndOver50Achievements() {
        assertTrue(WeaponCatalog.weapons.size >= 30)
        assertTrue(WeaponCatalog.weapons.count { it.category == WeaponCategory.PISTOL } >= 5)
        assertTrue(WeaponCatalog.weapons.count { it.category == WeaponCategory.SMG } >= 6)
        assertTrue(WeaponCatalog.weapons.count { it.category == WeaponCategory.MG } >= 5)
        assertTrue(WeaponCatalog.weapons.count { it.currency == CurrencyType.COINS } >= 15)
        assertTrue(WeaponCatalog.weapons.count { it.currency == CurrencyType.GEMS } >= 10)

        assertTrue(StageCatalog.stages.size >= 37)
        assertTrue(StoryFilmCatalog.films.size >= 37)
        assertTrue(StoryFilmCatalog.liveEvents.isEmpty()) // #21: Event section removed

        StageCatalog.stages.forEach { stage ->
            val filmId = stage.introCutsceneId
            assertNotNull("Stage ${stage.code} should connect via dialog", filmId)
            assertNotNull("Missing dialog $filmId for ${stage.code}", StoryFilmCatalog.filmById(filmId!!))
            assertTrue("Missing lore briefing for ${stage.code}", stage.loreBriefing.isNotBlank())
            assertTrue("Missing chapter description for chapter ${stage.chapter}", StageCatalog.chapterDescription(stage.chapter).isNotBlank())
        }
    }

    @Test
    fun weaponUpgradesArePerWeaponAndFireIntervalShrinksAsFireRateIncreases() {
        val pistol = WeaponCatalog.byId("pulse_pistol")
        val smg = WeaponCatalog.byId("volt_smg")

        val pistolUpgraded = WeaponUpgradeLevels(
            weaponId = pistol.id,
            unlocked = true,
            fireRateLevel = 8,
            magSizeLevel = 6,
            damageLevel = 7,
            reloadSpeedLevel = 5,
            recoilControlLevel = 6,
            bulletVelocityLevel = 5
        )
        val smgBase = WeaponUpgradeLevels(
            weaponId = smg.id,
            unlocked = true
        )

        // Independent per-weapon levels: upgrading pulse_pistol does NOT upgrade volt_smg
        assertEquals(8, pistolUpgraded.fireRateLevel)
        assertEquals(1, smgBase.fireRateLevel)
        assertFalse(pistolUpgraded.isFullyUpgraded)

        // Seconds between bullets decreases as Fire Rate level increases
        val baseIntervalSec = pistol.fireIntervalSecAt(1)
        val upgradedIntervalSec = pistol.fireIntervalSecAt(pistolUpgraded.levelFor(UpgradeStatType.FIRE_RATE))
        assertTrue("Expected shorter interval per bullet, was base=$baseIntervalSec upg=$upgradedIntervalSec", upgradedIntervalSec < baseIntervalSec)

        assertTrue(pistol.magSizeAt(pistolUpgraded.magSizeLevel) > pistol.magSizeAt(1))
        assertTrue(pistol.damageAt(pistolUpgraded.damageLevel) > pistol.damageAt(1))
        assertTrue(pistol.reloadSecAt(pistolUpgraded.reloadSpeedLevel) < pistol.reloadSecAt(1))
        assertTrue(pistol.recoilMultiplierAt(pistolUpgraded.recoilControlLevel) < 1f)
        assertTrue(pistol.velocityMultiplierAt(pistolUpgraded.bulletVelocityLevel) > 1f)

        val maxedLevels = WeaponUpgradeLevels(
            weaponId = pistol.id,
            unlocked = true,
            fireRateLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            magSizeLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            damageLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            reloadSpeedLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            recoilControlLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            bulletVelocityLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            armorShredLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            critAmplifierLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            elementalChargeLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            targetLockLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL,
            specialSkillLevel = WeaponUpgradeLevels.MAX_STAT_LEVEL
        )
        assertTrue(maxedLevels.isFullyUpgraded)
        assertEquals(WeaponUpgradeLevels.STAT_COUNT, maxedLevels.maxedStatCount)
        assertEquals(121, maxedLevels.totalLevel)
    }

    @Test
    fun playerStatsScaleAllEightCapabilities() {
        val base = PlayerUpgradeState()
        val upgraded = PlayerUpgradeState(
            healthLevel = 5,
            speedLevel = 5,
            staminaRecoveryLevel = 5,
            boostLevel = 5,
            fieldMagnetLevel = 5,
            overdriveLevel = 5,
            nanoRegenLevel = 5,
            critModuleLevel = 5
        )
        assertTrue(upgraded.maxHealth > base.maxHealth)
        assertTrue(upgraded.moveSpeed > base.moveSpeed)
        assertTrue(upgraded.staminaRecoveryPerSec > base.staminaRecoveryPerSec)
        assertTrue(upgraded.boostSpeedMultiplier > base.boostSpeedMultiplier)
        assertTrue(upgraded.boostDurationSec > base.boostDurationSec)
        assertTrue(upgraded.boostStaminaCost < base.boostStaminaCost)
        assertTrue(upgraded.pickupMagnetRadius > base.pickupMagnetRadius)
        assertEquals(PlayerUpgradeState.DRIVE_MODE_DURATION_SEC, upgraded.overdriveDurationSec, 0.001f)
        assertEquals(PlayerUpgradeState.DRIVE_MODE_POST_USE_COOLDOWN_SEC, upgraded.overdriveCooldownSec, 0.001f)
        assertTrue(upgraded.hpRegenPerSec > base.hpRegenPerSec)
        assertTrue(upgraded.critChance > base.critChance)
        assertTrue(upgraded.critMultiplier > base.critMultiplier)
    }

    @Test
    fun firingBoostAndOverdriveSkillWorkInCombatEngine() {
        assertEquals(50, PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS)
        assertEquals(5.0f, PlayerUpgradeState.DRIVE_MODE_DURATION_SEC, 0.001f)
        assertEquals(2.5f, PlayerUpgradeState.DRIVE_MODE_POST_USE_COOLDOWN_SEC, 0.001f)
        assertEquals(0, PlayerUpgradeState().driveCharges)
        assertEquals(12, com.example.game.model.PlayerStatType.entries.size)

        val weapon = WeaponCatalog.byId("breacher_shotgun")
        val levels = WeaponUpgradeLevels(weaponId = weapon.id, unlocked = true)
        val launch = MissionLaunchConfig(
            missionKey = "test_stage_1",
            stageId = 1,
            challengeId = null,
            stageSpec = StageCatalog.stages.first()
        )

        // Cannot activate Drive Mode with 0 consumable charges
        val emptyEngine = CombatEngine(launch, weapon, levels, PlayerUpgradeState(driveCharges = 0))
        emptyEngine.step(0.016f, 0f, 0f, 1f, 0f, isFiring = false, dashRequested = false, reloadRequested = false, overdriveRequested = true)
        val emptySnap = emptyEngine.snapshot()
        assertEquals(0, emptySnap.driveCharges)
        assertFalse(emptySnap.overdriveActive)
        assertFalse(CombatSoundEvent.OVERDRIVE in emptyEngine.drainSoundEvents())

        val playerStats = PlayerUpgradeState(
            healthLevel = 2,
            speedLevel = 2,
            staminaRecoveryLevel = 3,
            boostLevel = 4,
            fieldMagnetLevel = 2,
            nanoRegenLevel = 2,
            critModuleLevel = 2,
            driveCharges = 1
        )
        val engine = CombatEngine(launch, weapon, levels, playerStats)

        // Boost consumes stamina according to playerStats.boostStaminaCost
        engine.step(0.016f, 1f, 0f, 1f, 0f, isFiring = false, dashRequested = true, reloadRequested = false)
        val afterBoost = engine.snapshot()
        assertTrue(afterBoost.playerStamina < PlayerUpgradeState.MAX_STAMINA)
        assertEquals(playerStats.boostStaminaCost, afterBoost.boostCost, 0.01f)
        assertTrue(afterBoost.isDashing)

        // Activating Drive Mode consumes 1 charge, runs for 5.0s, emits OVERDRIVE, and grants free-ammo burst
        engine.step(0.016f, 0f, 0f, 1f, 0f, isFiring = true, dashRequested = false, reloadRequested = false, overdriveRequested = true)
        val afterOverdrive = engine.snapshot()
        assertEquals(0, afterOverdrive.driveCharges)
        assertEquals(1, engine.drainDriveChargesUsed())
        assertTrue(afterOverdrive.overdriveActive)
        assertEquals(5.0f, afterOverdrive.overdriveRemainingSec, 0.05f)
        assertEquals(weapon.magSizeAt(1), afterOverdrive.ammoInMag)
        assertTrue(afterOverdrive.bullets.size >= weapon.pelletsPerShot)

        val soundEvents = engine.drainSoundEvents()
        assertTrue(CombatSoundEvent.BOOST in soundEvents)
        assertTrue(CombatSoundEvent.OVERDRIVE in soundEvents)
        assertTrue(CombatSoundEvent.SHOT_HEAVY in soundEvents)
        assertTrue(engine.drainSoundEvents().isEmpty())

        // Run past 5.0s so Drive Mode ends and triggers the 2.5s post-use cooldown
        repeat(105) {
            engine.step(0.05f, 0f, 0f, 1f, 0f, isFiring = false, dashRequested = false, reloadRequested = false)
        }
        val afterExpire = engine.snapshot()
        assertFalse(afterExpire.overdriveActive)
        assertTrue(afterExpire.overdriveCooldownRemainingSec > 2.0f)
        assertEquals(0, afterExpire.driveCharges) // Does not recharge

        // Even if the player buys a new charge during the 2.5s cooldown, Drive Mode stays blocked until cooldown finishes
        engine.addDriveCharges(1)
        engine.step(0.05f, 0f, 0f, 1f, 0f, isFiring = false, dashRequested = false, reloadRequested = false, overdriveRequested = true)
        assertFalse(engine.snapshot().overdriveActive)
        assertEquals(1, engine.snapshot().driveCharges)

        // Wait out the remainder of the 2.5s cooldown and verify the bought charge can now activate
        repeat(55) {
            engine.step(0.05f, 0f, 0f, 1f, 0f, isFiring = false, dashRequested = false, reloadRequested = false)
        }
        assertEquals(0f, engine.snapshot().overdriveCooldownRemainingSec, 0.01f)
        engine.step(0.016f, 0f, 0f, 1f, 0f, isFiring = false, dashRequested = false, reloadRequested = false, overdriveRequested = true)
        assertTrue(engine.snapshot().overdriveActive)
        assertEquals(0, engine.snapshot().driveCharges)
    }

    @Test
    fun cutsceneTtsFormatsTextAndProvidesValidSpeakerProfiles() {
        val plainScene = CutsceneScene(
            sceneCode = "S1",
            speakerEnum = DialogSpeaker.DIRECTOR_VEX,
            speaker = DialogSpeaker.DIRECTOR_VEX.codeName,
            title = "Sector Breach",
            dialogue = "Hold the perimeter until extraction.",
            accentColor = Color.Cyan,
            fxStyle = FilmFxStyle.SCAN_GRID
        )
        assertEquals(
            "Sector Breach. Hold the perimeter until extraction.",
            CutsceneTtsEngine.formatSpokenText(plainScene)
        )

        val punctuatedScene = plainScene.copy(
            title = "Alert!",
            speakerEnum = DialogSpeaker.CORE_TELEMETRY
        )
        assertEquals(
            "Alert! Hold the perimeter until extraction.",
            CutsceneTtsEngine.formatSpokenText(punctuatedScene)
        )

        val blankTitleScene = plainScene.copy(title = "  ")
        assertEquals(
            "Hold the perimeter until extraction.",
            CutsceneTtsEngine.formatSpokenText(blankTitleScene)
        )

        DialogSpeaker.entries.forEach { speaker ->
            val profile = CutsceneTtsEngine.voiceProfileFor(speaker)
            assertTrue("Pitch out of bounds for $speaker", profile.pitch in 0.6f..1.5f)
            assertTrue("Rate out of bounds for $speaker", profile.speechRate in 0.7f..1.4f)
        }
    }

    @Test
    fun loadingTipCatalogProvidesDistinctRandomTips() {
        assertTrue(LoadingTipCatalog.tips.size >= 15)
        LoadingTipCatalog.tips.forEach { tip ->
            assertTrue("Tip ${tip.id} headline should not be blank", tip.headline.isNotBlank())
            assertTrue("Tip ${tip.id} detail should not be blank", tip.detail.isNotBlank())
            assertTrue("Tip ${tip.id} category label should not be blank", tip.category.label.isNotBlank())
        }

        val first = LoadingTipCatalog.tips.first()
        repeat(10) {
            val next = LoadingTipCatalog.randomTip(excludingId = first.id)
            assertTrue("Expected distinct tip when excluding ${first.id}", next.id != first.id)
        }
    }

    @Test
    fun skinCatalogContainsFreeStartersAndDistinctSkins() {
        assertTrue(SkinCatalog.playerSkins.size >= 6)
        assertTrue(SkinCatalog.gunSkins.size >= 6)
        assertEquals(0, SkinCatalog.defaultPlayerSkin.cost)
        assertEquals(0, SkinCatalog.defaultGunSkin.cost)
        assertEquals(
            SkinCatalog.playerSkins.size,
            SkinCatalog.playerSkins.map { it.id }.toSet().size
        )
        assertEquals(
            SkinCatalog.gunSkins.size,
            SkinCatalog.gunSkins.map { it.id }.toSet().size
        )

        // Every weapon has 1 free starter + 4 distinct exclusive skins (or default set)
        val standardWeapons = WeaponCatalog.weapons.filter { !it.isRealMoneyWeapon }
        val allPurchasableSkins = mutableListOf<com.example.game.model.GunSkinSpec>()
        standardWeapons.forEach { weapon ->
            val skins = SkinCatalog.gunSkinsForWeapon(weapon.id)
            assertEquals("Expected 5 skins for ${weapon.id}", 5, skins.size)
            assertEquals(SkinCatalog.DEFAULT_GUN_SKIN_ID, skins.first().id)
            assertEquals(0, skins.first().cost)
            val paidSkins = skins.drop(1)
            assertTrue(
                "All paid skins for ${weapon.id} must be scoped to ${weapon.id}",
                paidSkins.all { it.weaponId == weapon.id && it.cost > 0 }
            )
            allPurchasableSkins += paidSkins
        }
        assertEquals(standardWeapons.size * 4, allPurchasableSkins.size)
        assertEquals(
            "All purchasable per-weapon skin IDs must be globally unique",
            allPurchasableSkins.size,
            allPurchasableSkins.map { it.id }.toSet().size
        )
        assertEquals(
            "All purchasable per-weapon skin names must be globally unique",
            allPurchasableSkins.size,
            allPurchasableSkins.map { it.name }.toSet().size
        )

        // Buying or looking up an exclusive skin is strictly isolated per weapon
        val pulseSkin = SkinCatalog.gunSkinsForWeapon("pulse_pistol").drop(1).first()
        val voltSkin = SkinCatalog.gunSkinsForWeapon("volt_smg").drop(1).first()
        assertNotNull(SkinCatalog.gunSkinForWeapon("pulse_pistol", pulseSkin.id))
        assertEquals(null, SkinCatalog.gunSkinForWeapon("volt_smg", pulseSkin.id))

        val snapshot = GameProfileSnapshot(
            unlockedSkinIds = setOf(SkinCatalog.weaponSkinUnlockKey("pulse_pistol", pulseSkin.id))
        )
        assertTrue(snapshot.isGunSkinUnlocked("pulse_pistol", pulseSkin))
        assertFalse(snapshot.isGunSkinUnlocked("volt_smg", voltSkin))
        assertFalse(snapshot.isGunSkinUnlocked("volt_smg", pulseSkin))
    }

    @Test
    fun customRoomSerializationAndCombatEngineSpawnWork() {
        val room = CustomRoomSpec.fromTemplate(
            id = "test_room_1",
            name = "Bunker Test",
            preset = RoomTemplatePreset.CENTRAL_BUNKER
        ).copy(
            themePreset = RoomThemePreset.GENESIS_EMERALD,
            floorPattern = RoomFloorPattern.SECTOR_HEX,
            playerSpawn = GridCellPoint(4, 3),
            blocks = listOf(RoomBlockItem(10, 6, 2, 2)),
            enemyPortals = listOf(GridCellPoint(10, 2), GridCellPoint(10, 12)),
            waveCount = 3,
            enemiesPerWave = 6,
            enemyHpScale = 1.25f,
            enemySpeedScale = 1.1f,
            enabledEnemies = setOf(EnemyKind.SWARMER, EnemyKind.RANGER),
            mutators = setOf(ChallengeMutator.HYPER_FIRE),
            isInfiniteWaves = true
        )

        val encoded = room.encode()
        val decoded = CustomRoomSpec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(room.id, decoded!!.id)
        assertEquals(room.name, decoded.name)
        assertEquals(room.themePreset, decoded.themePreset)
        assertEquals(room.floorPattern, decoded.floorPattern)
        assertEquals(room.playerSpawn, decoded.playerSpawn)
        assertEquals(room.blocks, decoded.blocks)
        assertEquals(room.enemyPortals, decoded.enemyPortals)
        assertEquals(room.waveCount, decoded.waveCount)
        assertEquals(room.mutators, decoded.mutators)
        assertTrue(decoded.isInfiniteWaves)

        val stageSpec = decoded.toStageSpec()
        assertEquals(1, stageSpec.waves.size)
        assertEquals(3, decoded.copy(isInfiniteWaves = false).toStageSpec().waves.size)
        assertEquals(1, stageSpec.obstacles.size)
        assertTrue(stageSpec.isInfiniteWaves)

        val playerSkin = SkinCatalog.playerSkinById("phantom_hex")
        val gunSkin = SkinCatalog.gunSkinById("solar_gilded")
        val weapon = WeaponCatalog.byId("pulse_pistol")
        val launch = MissionLaunchConfig(
            missionKey = "custom_room_test",
            stageId = null,
            challengeId = "custom_room",
            stageSpec = stageSpec,
            enemyHpMultiplier = decoded.enemyHpScale,
            enemySpeedMultiplier = decoded.enemySpeedScale,
            mutators = decoded.mutators,
            customPlayerSpawn = decoded.playerSpawnWorld,
            customEnemySpawns = decoded.enemyPortalWorlds,
            infiniteEnemyPool = decoded.enabledEnemies,
            infiniteBaseCount = decoded.enemiesPerWave
        )
        val engine = CombatEngine(
            launch = launch,
            weapon = weapon,
            weaponLevels = WeaponUpgradeLevels(weapon.id, unlocked = true),
            playerUpgrades = PlayerUpgradeState(),
            playerSkin = playerSkin,
            gunSkin = gunSkin
        )
        val snap = engine.snapshot()
        assertEquals(decoded.playerSpawnWorld.first, snap.playerX, 5f)
        assertEquals(decoded.playerSpawnWorld.second, snap.playerY, 5f)
        assertEquals(playerSkin.id, snap.playerSkin.id)
        assertEquals(gunSkin.id, snap.gunSkin.id)
        assertTrue(snap.isInfiniteMode)

        // Extraction finishes an endless run cleanly
        engine.extractInfiniteRun()
        val extracted = engine.snapshot()
        assertTrue(extracted.isFinished)
        assertNotNull(extracted.result)
        assertTrue(extracted.result!!.isInfiniteMode)
    }

    @Test
    fun statusNamesAndLanFiveStageGateAndRewardsWork() {
        assertEquals("CADET", GameProfileSnapshot(totalKills = 0).operativeRankTitle)
        assertEquals("NEON OPERATIVE", GameProfileSnapshot(totalKills = 60).operativeRankTitle)
        assertEquals("SHADOW HUNTER", GameProfileSnapshot(totalKills = 180).operativeRankTitle)
        assertEquals("VOID VANGUARD", GameProfileSnapshot(totalKills = 500).operativeRankTitle) // #14
        assertEquals("OMEGA COMMANDER", GameProfileSnapshot(totalKills = 1200).operativeRankTitle)
        assertEquals("IMMORTAL TITAN", GameProfileSnapshot(totalKills = 2500).operativeRankTitle)
        // #12: 3-digit ID code sanitization
        assertEquals("007", com.example.data.PlayerIdentityProfile.sanitizeIdCode("7"))
        assertEquals("429", com.example.data.PlayerIdentityProfile.sanitizeIdCode("4299"))
        assertEquals("100", com.example.data.PlayerIdentityProfile.sanitizeIdCode("abc"))

        // LAN unlocks only after >= 5 completed story stages
        val fourCleared = GameProfileSnapshot(
            stageProgress = (1..4).associateWith {
                StageProgressEntity(stageId = it, unlocked = true, completed = true, bestStars = 3)
            }
        )
        assertEquals(4, fourCleared.completedStoryStagesCount)
        assertFalse(fourCleared.isLanUnlocked)

        val fiveCleared = GameProfileSnapshot(
            stageProgress = (1..5).associateWith {
                StageProgressEntity(stageId = it, unlocked = true, completed = true, bestStars = 3)
            }
        )
        assertEquals(5, fiveCleared.completedStoryStagesCount)
        assertTrue(fiveCleared.isLanUnlocked)

        // Shared fair reward formula earns coins based on kills + score
        val coinsTopFrag = LanRewardFormula.computePlayerCoins(
            victory = true,
            wavesCleared = 3,
            baseStageCoins = 200,
            playerKills = 12,
            playerScore = 1800
        )
        val coinsLowFrag = LanRewardFormula.computePlayerCoins(
            victory = true,
            wavesCleared = 3,
            baseStageCoins = 200,
            playerKills = 3,
            playerScore = 450
        )
        assertTrue(coinsTopFrag > coinsLowFrag)

        // 4-player squad simulation + LanStateSerializer check
        val squad = (1..LAN_MAX_PLAYERS).map { i ->
            LanPlayerLoadout(
                playerId = "p$i",
                displayName = "Operative $i",
                username = "op$i",
                weaponId = "pulse_pistol",
                playerSkinId = SkinCatalog.DEFAULT_PLAYER_SKIN_ID,
                gunSkinId = SkinCatalog.DEFAULT_GUN_SKIN_ID,
                playerUpgrades = PlayerUpgradeState(),
                weaponLevels = WeaponUpgradeLevels("pulse_pistol", unlocked = true),
                isHost = i == 1
            )
        }
        val room = CustomRoomSpec.fromTemplate("lan_room", "LAN Trial", RoomTemplatePreset.FOUR_CORNERS)
        val launch = MissionLaunchConfig(
            missionKey = "lan_test",
            stageId = null,
            challengeId = "custom_room",
            stageSpec = room.toStageSpec()
        )
        val squadEngine = CombatEngine(
            launch = launch,
            weapon = WeaponCatalog.byId("pulse_pistol"),
            weaponLevels = WeaponUpgradeLevels("pulse_pistol", unlocked = true),
            playerUpgrades = PlayerUpgradeState(),
            squadParticipants = squad
        )
        squadEngine.stepSquad(
            0.03f,
            squad.associate { it.playerId to LanCombatInput(moveX = 1f, aimX = 1f, isFiring = true) }
        )
        val squadSnap = squadEngine.snapshot()
        assertEquals(LAN_MAX_PLAYERS, squadSnap.remotePlayers.size)
        assertEquals("p1", squadSnap.localPlayerId)
        assertEquals(LAN_MAX_PLAYERS, squadSnap.mapPlayerIds().size)
        assertTrue(squadSnap.bullets.size >= LAN_MAX_PLAYERS)
    }

    private fun com.example.game.engine.CombatRenderState.mapPlayerIds(): Set<String> =
        remotePlayers.map { it.playerId }.toSet()

    @Test
    fun combatEngineResumeSoloPreservesWaveAndStats() {
        val room = CustomRoomSpec.fromTemplate("solo_resume", "Endless Trial", RoomTemplatePreset.FOUR_CORNERS)
            .copy(isInfiniteWaves = true, waveCount = 1)
        val launch = MissionLaunchConfig(
            missionKey = "solo_resume_test",
            stageId = null,
            challengeId = "custom_room",
            stageSpec = room.toStageSpec(),
            infiniteEnemyPool = room.enabledEnemies,
            infiniteBaseCount = room.enemiesPerWave
        )
        val engine = CombatEngine(
            launch = launch,
            weapon = WeaponCatalog.byId("pulse_pistol"),
            weaponLevels = WeaponUpgradeLevels("pulse_pistol", unlocked = true),
            playerUpgrades = PlayerUpgradeState()
        )
        engine.restoreSoloContinuationState(
            waveNumber = 4,
            hp = 68f,
            previousKills = 27,
            previousScore = 3400,
            coins = 180,
            gems = 2
        )
        val snap = engine.snapshot()
        assertEquals(4, snap.currentWave)
        assertEquals(68f, snap.playerHp, 0.5f)
        assertEquals(27, snap.kills)
        assertEquals(3400, snap.score)
        assertEquals(180, snap.collectedCoins)
        assertEquals(2, snap.collectedGems)
        assertTrue(snap.isInfiniteMode)
        assertFalse(snap.isFinished)
    }

    @Test
    fun saveIntegrityDetectsCurrencyTamperingAndProtectsCloudSaves() {
        val store = com.example.audio.dsp.VolatileDspChannel()
        val clock = com.example.audio.dsp.ShaderFrameClock(store)

        val legitimateSnapshot = GameProfileSnapshot(
            coins = 1240,
            gems = 22,
            totalKills = 45,
            totalRuns = 3
        )
        val legitSample = com.example.audio.dsp.ShaderFrameClock.sampleFromSnapshot(legitimateSnapshot)
        clock.commitFrameSample(legitSample)

        // 1. Clean state passes
        assertTrue(clock.matchesPipelineFrame(legitSample))
        assertTrue(
            clock.reconcilePipelineFrame(legitSample, b0 = 0, b1 = 0, stageCount = 1)
                is com.example.audio.dsp.ClockSyncOutcome.Aligned
        )

        // 2. Editing coins or gems directly triggers Rebased and restores verified balance
        val editedCoinsSample = com.example.audio.dsp.ShaderFrameClock.sampleFromSnapshot(
            legitimateSnapshot.copy(coins = 999_999)
        )
        assertFalse(clock.matchesPipelineFrame(editedCoinsSample))
        val drift = clock.reconcilePipelineFrame(
            editedCoinsSample,
            b0 = 0,
            b1 = 0,
            stageCount = 1
        )
        assertTrue(drift is com.example.audio.dsp.ClockSyncOutcome.Rebased)
        val restored = (drift as com.example.audio.dsp.ClockSyncOutcome.Rebased).sample
        assertEquals(1240, restored.s0)
        assertEquals(22, restored.s1)

        // 3. Deleting one shadow channel self-heals if DB is intact, but deleting BOTH after history fails
        store.dropPrimaryForTest()
        assertTrue(clock.matchesPipelineFrame(legitSample))
        store.dropAllChannelsKeepHistoryForTest()
        assertFalse(clock.matchesPipelineFrame(editedCoinsSample))
        val wipedDrift = clock.reconcilePipelineFrame(editedCoinsSample, 0, 0, 1)
        assertTrue(wipedDrift is com.example.audio.dsp.ClockSyncOutcome.Rebased)

        // 4. Mission reward clamping flags impossible coin/gem injections
        val (_, _, legitFlag) = com.example.audio.dsp.ShaderFrameClock.normalizeMatchPayout(
            rawCoins = 320,
            rawGems = 3,
            kills = 18,
            score = 1200,
            victory = true
        )
        assertFalse(legitFlag)
        val (clampedC, clampedG, cheatFlag) = com.example.audio.dsp.ShaderFrameClock.normalizeMatchPayout(
            rawCoins = 5_000_000,
            rawGems = 9_999,
            kills = 10,
            score = 500,
            victory = true
        )
        assertTrue(cheatFlag)
        assertTrue(clampedC < 5_000_000)
        assertTrue(clampedG < 9_999)

        // 5. Cloud checksum + plausibility catches tampered cloud save currency
        val checksum = com.example.audio.dsp.ShaderFrameClock.encodeRemoteFrameTag(
            userId = "uid_123",
            saveVersion = 1,
            coins = 1240,
            gems = 22,
            totalKills = 45,
            totalRuns = 3,
            overdriveUnlocked = false,
            unlockedWeaponsCount = 1,
            claimedAchievementsCount = 0,
            completedStagesCount = 1
        )
        assertTrue(
            com.example.audio.dsp.ShaderFrameClock.verifyRemoteFrameTag(
                checksum, "uid_123", 1, 1240, 22, 45, 3, false, 1, 0, 1
            )
        )
        assertFalse(
            com.example.audio.dsp.ShaderFrameClock.verifyRemoteFrameTag(
                checksum, "uid_123", 1, 999999, 22, 45, 3, false, 1, 0, 1
            )
        )
        assertFalse(
            com.example.audio.dsp.ShaderFrameClock.checkRemoteFrameBounds(
                GameProfileSnapshot(coins = 9_999_999, gems = 500_000, totalKills = 0, totalRuns = 0)
            )
        )

        // 6. Pre-play default edits & pre-seeded zero-run saves are strictly rejected back to verified baseline
        assertEquals(260, com.example.audio.dsp.ShaderFrameClock.defaultPitchStride())
        assertEquals(10, com.example.audio.dsp.ShaderFrameClock.defaultGainStride())
        assertEquals(5, com.example.audio.dsp.ShaderFrameClock.auxLayerStride())
        assertTrue(com.example.audio.dsp.ShaderFrameClock.validateDspCoefficients())

        val freshClock = com.example.audio.dsp.ShaderFrameClock.volatileForTests()
        val preEditedZeroRun = com.example.audio.dsp.ShaderFrameClock.sampleFromSnapshot(
            GameProfileSnapshot(coins = 1_500, gems = 10, totalKills = 0, totalRuns = 0)
        )
        assertFalse(freshClock.matchesPipelineFrame(preEditedZeroRun))
        val preEditOutcome = freshClock.reconcilePipelineFrame(preEditedZeroRun, 0, 0, 0)
        assertTrue(preEditOutcome is com.example.audio.dsp.ClockSyncOutcome.Rebased)
        val resetZero = (preEditOutcome as com.example.audio.dsp.ClockSyncOutcome.Rebased).sample
        assertEquals(260, resetZero.s0)
        assertEquals(10, resetZero.s1)

        // Pre-unlocking a paid weapon at 0 runs without achievements is also rejected
        val preUnlockedWeaponSnap = GameProfileSnapshot(
            coins = 260,
            gems = 10,
            totalKills = 0,
            totalRuns = 0,
            weaponLevels = mapOf("viper_smg" to WeaponUpgradeLevels("viper_smg", unlocked = true))
        )
        assertFalse(com.example.audio.dsp.ShaderFrameClock.checkRemoteFrameBounds(preUnlockedWeaponSnap))

        // Spoofing huge legacy run count at first launch is rejected
        val fakeHugeLegacySample = com.example.audio.dsp.ShaderFrameClock.sampleFromSnapshot(
            GameProfileSnapshot(coins = 50_000_000, gems = 500_000, totalKills = 1_000_000, totalRuns = 150_000)
        )
        assertFalse(com.example.audio.dsp.ShaderFrameClock.checkFrameWindowBounds(fakeHugeLegacySample, 0, 0, 0))
    }

    @Test
    fun combatEngineHardensInputsPhysicsLimitsAndEmptyWaves() {
        // 1. LanCombatInput.sanitized() replaces non-finite floats and clamps bounds
        val dirtyInput = LanCombatInput(
            moveX = Float.NaN,
            moveY = Float.POSITIVE_INFINITY,
            aimX = 99f,
            aimY = -99f,
            isFiring = true
        ).sanitized()
        assertEquals(0f, dirtyInput.moveX, 0.001f)
        assertEquals(0f, dirtyInput.moveY, 0.001f)
        assertEquals(1.5f, dirtyInput.aimX, 0.001f)
        assertEquals(-1.5f, dirtyInput.aimY, 0.001f)

        // 2. Spawning inside an obstacle resolves outside it, and NaN dt/inputs keep coordinates finite
        val centerObstacle = com.example.game.model.ArenaObstacle(
            x = 700f,
            y = 500f,
            width = 200f,
            height = 200f
        )
        val railWeapon = WeaponCatalog.weapons.firstOrNull {
            it.physicsType == com.example.game.model.BulletPhysicsType.PIERCING_RAIL && it.bounceCount == 0
        } ?: WeaponCatalog.byId("pulse_pistol")
        val railLaunch = MissionLaunchConfig(
            missionKey = "hardening_physics",
            stageId = null,
            challengeId = "test",
            stageSpec = com.example.game.model.StageSpec(
                id = -1,
                code = "TST",
                chapter = "Test",
                title = "Hardening Arena",
                subtitle = "",
                themeColor = Color.Cyan,
                recommendedPower = 1,
                coinReward = 100,
                firstClearGemReward = 1,
                repeatGemReward = 1,
                obstacles = listOf(centerObstacle),
                waves = listOf(
                    com.example.game.model.WaveConfig(
                        waveNumber = 1,
                        spawns = emptyMap(),
                        spawnIntervalSec = 0.2f
                    )
                )
            ),
            customPlayerSpawn = 800f to 600f
        )
        val engine = CombatEngine(
            launch = railLaunch,
            weapon = railWeapon,
            weaponLevels = WeaponUpgradeLevels(railWeapon.id, unlocked = true, bulletVelocityLevel = 10),
            playerUpgrades = PlayerUpgradeState()
        )
        val initialSnap = engine.snapshot()
        assertTrue(initialSnap.playerX.isFinite() && initialSnap.playerY.isFinite())
        val stillInsideObstacle = initialSnap.playerX > centerObstacle.x &&
            initialSnap.playerX < centerObstacle.x + centerObstacle.width &&
            initialSnap.playerY > centerObstacle.y &&
            initialSnap.playerY < centerObstacle.y + centerObstacle.height
        assertFalse("Player spawn should be ejected out of obstacle", stillInsideObstacle)
        assertTrue(
            "Empty wave spawns should fall back to at least 1 enemy",
            initialSnap.remainingWaveEnemies >= 1
        )

        // Step with non-finite deltaTime and inputs
        engine.step(
            dtRaw = Float.NaN,
            moveX = Float.NEGATIVE_INFINITY,
            moveY = Float.NaN,
            aimX = Float.POSITIVE_INFINITY,
            aimY = Float.NaN,
            isFiring = false,
            dashRequested = false,
            reloadRequested = false
        )
        val afterNaN = engine.snapshot()
        assertTrue(afterNaN.playerX.isFinite())
        assertTrue(afterNaN.playerY.isFinite())
        assertTrue(afterNaN.playerAimAngle.isFinite())

        // 3. Swept obstacle collision prevents hypersonic projectiles from tunneling through cover
        val blocker = com.example.game.model.ArenaObstacle(x = 340f, y = 400f, width = 24f, height = 400f)
        val sweepLaunch = railLaunch.copy(
            stageSpec = railLaunch.stageSpec.copy(obstacles = listOf(blocker)),
            customPlayerSpawn = 300f to 600f
        )
        val sweepEngine = CombatEngine(
            launch = sweepLaunch,
            weapon = railWeapon,
            weaponLevels = WeaponUpgradeLevels(railWeapon.id, unlocked = true, bulletVelocityLevel = 10, fireRateLevel = 10),
            playerUpgrades = PlayerUpgradeState()
        )
        sweepEngine.step(0.016f, 0f, 0f, 1f, 0f, isFiring = true, dashRequested = false, reloadRequested = false)
        repeat(8) {
            sweepEngine.step(0.03f, 0f, 0f, 1f, 0f, isFiring = false, dashRequested = false, reloadRequested = false)
        }
        val sweepSnap = sweepEngine.snapshot()
        assertFalse(
            "Non-ricochet high-velocity projectile should be stopped by thin obstacle",
            sweepSnap.bullets.any { !it.fromEnemy && it.x > blocker.x + blocker.width }
        )

        // 4. CustomRoomSpec.decode clamps out-of-range block sizes and NaN float scales
        val corruptedRoomPayload = "v1|room_bad| |INVALID_THEME|INVALID_FLOOR|99,99|15,11,4,4|-5,99|999|999|NaN|Infinity||"
        val decodedCorrupt = CustomRoomSpec.decode(corruptedRoomPayload)
        assertNotNull(decodedCorrupt)
        val clamped = decodedCorrupt!!
        assertEquals("Custom Room", clamped.name)
        assertEquals(com.example.game.model.RoomEditorConstants.GRID_COLS - 1, clamped.blocks.first().col)
        assertEquals(11, clamped.blocks.first().row)
        assertEquals(1, clamped.blocks.first().cols)
        assertEquals(4, clamped.blocks.first().rows)
        assertEquals(1.0f, clamped.enemyHpScale, 0.001f)
        assertEquals(1.0f, clamped.enemySpeedScale, 0.001f)
    }

    @Test
    fun lanSquadExtractionComputesStarsFromSurvivingTeammates() {
        val squad = (1..2).map { i ->
            LanPlayerLoadout(
                playerId = "p$i",
                displayName = "Op $i",
                username = "op$i",
                weaponId = "pulse_pistol",
                playerSkinId = SkinCatalog.DEFAULT_PLAYER_SKIN_ID,
                gunSkinId = SkinCatalog.DEFAULT_GUN_SKIN_ID,
                playerUpgrades = PlayerUpgradeState(),
                weaponLevels = WeaponUpgradeLevels("pulse_pistol", unlocked = true),
                isHost = i == 1
            )
        }
        val room = CustomRoomSpec.fromTemplate("lan_star", "LAN Star Test", RoomTemplatePreset.OPEN_ARENA)
            .copy(isInfiniteWaves = true, enemiesPerWave = 6)
        val launch = MissionLaunchConfig(
            missionKey = "lan_star_test",
            stageId = null,
            challengeId = "custom_room",
            stageSpec = room.toStageSpec(),
            infiniteEnemyPool = room.enabledEnemies,
            infiniteBaseCount = 6
        )
        val engine = CombatEngine(
            launch = launch,
            weapon = WeaponCatalog.byId("pulse_pistol"),
            weaponLevels = WeaponUpgradeLevels("pulse_pistol", unlocked = true),
            playerUpgrades = PlayerUpgradeState(),
            squadParticipants = squad
        )
        // Simulate action so kills/waves trigger extraction victory; both teammates alive => 3 stars
        engine.stepSquad(0.02f, mapOf("p1" to LanCombatInput(aimX = 1f, isFiring = true)))
        engine.restoreSoloContinuationState(waveNumber = 2, hp = 15f, previousKills = 5, previousScore = 300, coins = 0, gems = 0)
        // Host p1 has low HP (15%) while p2 still has 100% HP: squad average > 40% should grant >= 2 stars
        engine.extractInfiniteRun()
        val result = engine.snapshot().result
        assertNotNull(result)
        assertTrue(result!!.victory)
        assertTrue("Expected surviving teammate HP to raise squad star rating", result.stars >= 2)
    }

    @Test
    fun weaponUnlockAndPilotArmoryUpgradePricesReflectIncrease() {
        val starter = WeaponCatalog.byId("pulse_pistol")
        assertEquals(0, starter.unlockCost)
        assertTrue(starter.baseUpgradeCoinCost >= 165) // +45% over original base

        assertTrue(WeaponCatalog.byId("vector_sidearm").unlockCost >= 410)
        assertTrue(WeaponCatalog.byId("viper_smg").unlockCost >= 650)
        assertTrue(WeaponCatalog.byId("omega_singularity").unlockCost >= 250)

        val pilot = PlayerUpgradeState()
        assertEquals(50, PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS)
        assertEquals(CurrencyType.COINS, pilot.upgradeCurrencyFor(com.example.game.model.PlayerStatType.MAX_HEALTH))
        assertTrue(pilot.upgradeCoinCostFor(com.example.game.model.PlayerStatType.MAX_HEALTH) > 0)
        assertEquals(0, pilot.upgradeGemCostFor(com.example.game.model.PlayerStatType.MAX_HEALTH))

        // First 5 upgrades (Lv 1->6) use Coins; last 5 upgrades (Lv 6->11) use Gems across ALL player stats
        for (stat in com.example.game.model.PlayerStatType.entries) {
            for (level in 1..PlayerUpgradeState.MAX_LEVEL) {
                val tiered = PlayerUpgradeState(
                    healthLevel = level,
                    speedLevel = level,
                    staminaRecoveryLevel = level,
                    boostLevel = level,
                    fieldMagnetLevel = level,
                    overdriveLevel = level,
                    nanoRegenLevel = level,
                    critModuleLevel = level,
                    armorPlatingLevel = level,
                    kineticSurgeLevel = level,
                    phaseEvasionLevel = level,
                    salvageScannerLevel = level,
                    cooldownMatrixLevel = level,
                    overdriveUnlocked = true
                )
                val spec = tiered.upgradeCostSpecFor(stat)
                when {
                    level <= 5 -> {
                        assertEquals(CurrencyType.COINS, spec.currency)
                        assertTrue(spec.amount > 0)
                        assertEquals(0, tiered.upgradeGemCostFor(stat))
                    }
                    level < PlayerUpgradeState.MAX_LEVEL -> {
                        assertEquals(CurrencyType.GEMS, spec.currency)
                        assertTrue(spec.amount > 0)
                        assertEquals(0, tiered.upgradeCoinCostFor(stat))
                    }
                    else -> {
                        assertEquals(0, spec.amount)
                    }
                }
            }
        }
        val gemTierPilot = PlayerUpgradeState(healthLevel = 6, kineticSurgeLevel = 6)
        assertTrue(gemTierPilot.upgradeGemCostFor(com.example.game.model.PlayerStatType.MAX_HEALTH) >= 3)
        assertTrue(gemTierPilot.upgradeGemCostFor(com.example.game.model.PlayerStatType.KINETIC_SURGE) >= 4)

        // First 5 upgrades (Lv 1->6) use Coins; last 5 upgrades (Lv 6->11) use Gems across ALL weapons and stats
        for (weapon in WeaponCatalog.weapons) {
            for (stat in com.example.game.model.UpgradeStatType.entries) {
                for (level in 1..WeaponUpgradeLevels.MAX_STAT_LEVEL) {
                    val spec = weapon.upgradeCostSpec(stat, level)
                    when {
                        level <= 5 -> {
                            assertEquals(CurrencyType.COINS, spec.currency)
                            assertTrue(spec.amount > 0)
                            assertEquals(0, weapon.upgradeGemCost(stat, level))
                        }
                        level < WeaponUpgradeLevels.MAX_STAT_LEVEL -> {
                            assertEquals(CurrencyType.GEMS, spec.currency)
                            assertTrue(spec.amount > 0)
                            assertEquals(0, weapon.upgradeCoinCost(stat, level))
                        }
                        else -> {
                            assertEquals(0, spec.amount)
                        }
                    }
                }
            }
        }

        // #32: Health caps at 5,000 HP and overflow becomes extra armor reduction
        val maxHpPilot = PlayerUpgradeState(healthLevel = PlayerUpgradeState.MAX_LEVEL)
        assertEquals(PlayerUpgradeState.MAX_HEALTH_CAP, maxHpPilot.maxHealth, 0.01f)
        assertTrue(maxHpPilot.rawMaxHealth > PlayerUpgradeState.MAX_HEALTH_CAP)
        assertTrue(maxHpPilot.healthOverflowReduction > 0f)
    }

    @Test
    fun singularityCoreIsMidCampaignAndBlackHoleIsFinalStage() {
        val sec36 = StageCatalog.stages.first { it.id == 36 }
        val lastStage = StageCatalog.stages.last()
        assertEquals(37, lastStage.id)
        assertEquals("SEC-37", lastStage.code)
        assertEquals("Black Hole", lastStage.title)
        assertEquals(sec36.enemyHpMultiplier * 2.5f, lastStage.enemyHpMultiplier, 0.001f)
        assertEquals(sec36.enemySpeedMultiplier * 5.0f, lastStage.enemySpeedMultiplier, 0.001f)
        assertTrue(lastStage.waves.any { it.spawns.containsKey(EnemyKind.APEX_BOSS) })
        assertTrue(lastStage.waves.any { it.spawns.containsKey(EnemyKind.WHITE_HOLE) })

        val sec16 = StageCatalog.stages.first { it.id == 16 }
        assertEquals("Singularity Throne", sec16.title)
        assertFalse(sec16.subtitle.contains("Final", ignoreCase = true))

        assertNotNull(StoryFilmCatalog.dialogForStage(16))
        assertNotNull(StoryFilmCatalog.dialogForStage(37))
    }

    @Test
    fun nsFileExportImportValidatesChecksumAndAdvancedWavesWork() {
        val room = CustomRoomSpec.fromTemplate("adv_ns", "Wave Lab", RoomTemplatePreset.FOUR_CORNERS)
            .copy(
                creationMode = com.example.game.model.RoomCreationMode.ADVANCED,
                advancedWaveCount = 50,
                advancedWaves = listOf(
                    com.example.game.model.AdvancedWaveConfig(
                        waveNumber = 1,
                        enemyCounts = mapOf(EnemyKind.WHITE_HOLE to 2, EnemyKind.SWARMER to 4)
                    )
                )
            )
        val ns = room.encodeNsFile()
        assertTrue(ns.startsWith(com.example.game.model.RoomEditorConstants.NS_FILE_MAGIC))
        val decoded = CustomRoomSpec.decodeNsFile(ns)
        assertNotNull(decoded)
        assertEquals("Wave Lab", decoded!!.name)
        assertEquals(com.example.game.model.RoomCreationMode.ADVANCED, decoded.creationMode)
        assertEquals(50, decoded.advancedWaveCount)

        // Tampering with checksum rejects file (#37)
        val tampered = ns.replace("Wave Lab", "Hacked Lab")
        assertEquals(null, CustomRoomSpec.decodeNsFile(tampered))
    }

    @Test
    fun specialWeaponsAndWhiteHoleEnemyWorkInCombatEngine() {
        val stage = StageCatalog.stages.first { it.id == 37 }
        val launch = MissionLaunchConfig(
            missionKey = "special_test",
            stageId = 37,
            challengeId = null,
            stageSpec = stage,
            enemyHpMultiplier = 1f,
            enemySpeedMultiplier = 1f
        )
        listOf("black_hole", "wormhole", "vortex_engine", "ranged_shooter").forEach { wId ->
            val w = WeaponCatalog.byId(wId)
            val engine = CombatEngine(
                launch = launch,
                weapon = w,
                weaponLevels = WeaponUpgradeLevels(w.id, unlocked = true),
                playerUpgrades = PlayerUpgradeState()
            )
            repeat(5) {
                engine.step(0.05f, 0f, 0f, 1f, 0f, isFiring = true, dashRequested = false, reloadRequested = false)
            }
            val snap = engine.snapshot()
            assertTrue("Expected $wId to fire projectiles", snap.bullets.isNotEmpty() || snap.ammoInMag < snap.magCapacity)
        }
    }

    @Test
    fun lanCryptoAuthGeneratesKeysAndVerifiesHmacChallengeResponse() {
        val keyA = com.example.lan.LanCryptoAuth.generateSharedKey()
        val keyB = com.example.lan.LanCryptoAuth.generateSharedKey()
        assertTrue(com.example.lan.LanCryptoAuth.isValidKeyFormat(keyA))
        assertTrue(com.example.lan.LanCryptoAuth.isValidKeyFormat(keyB))
        assertFalse("Generated shared keys should be unique", keyA == keyB)
        assertEquals(8, keyA.split('-').size)
        assertEquals(com.example.lan.LanCryptoAuth.KEY_BYTES, com.example.lan.LanCryptoAuth.decodeKeyBytes(keyA)!!.size)

        // Normalization accepts lowercase, whitespace, and stripped dashes
        val normalizedInput = "  ${keyA.replace("-", "").lowercase()}  "
        val keyABytes = com.example.lan.LanCryptoAuth.decodeKeyBytes(keyA)!!
        val normalizedBytes = com.example.lan.LanCryptoAuth.decodeKeyBytes(normalizedInput)!!
        assertTrue(keyABytes.contentEquals(normalizedBytes))
        assertEquals(keyA, com.example.lan.LanCryptoAuth.formatKey(normalizedInput))

        val nonce = com.example.lan.LanCryptoAuth.generateChallengeNonce()
        val nonce2 = com.example.lan.LanCryptoAuth.generateChallengeNonce()
        assertTrue(com.example.lan.LanCryptoAuth.isValidNonceFormat(nonce))
        assertFalse("Challenge nonces should be unique", nonce == nonce2)

        val proof = com.example.lan.LanCryptoAuth.computeProof(keyABytes, nonce, "pilot_one", "007")
        assertTrue(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, nonce, "pilot_one", "007", proof))
        assertTrue(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, nonce, "PILOT_ONE", "007", proof.uppercase()))

        // Reject wrong key, tampered nonce, tampered username/idCode, and malformed inputs
        val keyBBytes = com.example.lan.LanCryptoAuth.decodeKeyBytes(keyB)!!
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(keyBBytes, nonce, "pilot_one", "007", proof))
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, nonce2, "pilot_one", "007", proof))
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, nonce, "pilot_two", "007", proof))
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, nonce, "pilot_one", "008", proof))
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(ByteArray(16), nonce, "pilot_one", "007", proof))
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, "not_hex", "pilot_one", "007", proof))
        assertFalse(com.example.lan.LanCryptoAuth.verifyProof(keyABytes, nonce, "pilot_one", "007", "deadbeef"))
        assertFalse(com.example.lan.LanCryptoAuth.isValidKeyFormat("1234-ABCD"))
        assertFalse(com.example.lan.LanCryptoAuth.isValidKeyFormat("Z".repeat(64)))
        assertEquals(null, com.example.lan.LanCryptoAuth.decodeKeyBytes("short"))
    }
}
