package com.example

import com.example.audio.dsp.ShaderFrameClock
import com.example.data.AdRewardGrantResult
import com.example.data.ChallengeProgressEntity
import com.example.data.ClaimedAchievementEntity
import com.example.data.CloudSaveMapper
import com.example.data.CustomRoomEntity
import com.example.data.DailyRewardClaimResult
import com.example.data.FortuneWheelSpinResult
import com.example.data.GameDao
import com.example.data.GameProfileSnapshot
import com.example.data.GameRepository
import com.example.data.IapGrantResult
import com.example.data.PlayerProfileEntity
import com.example.data.ProcessedPurchaseEntity
import com.example.data.StageProgressEntity
import com.example.data.UnlockedSkinEntity
import com.example.data.WatchedFilmEntity
import com.example.data.WeaponProgressEntity
import com.example.game.model.AdSuppressionPolicy
import com.example.game.model.AdSuppressionStatus
import com.example.game.model.CurrencyType
import com.example.game.model.DailyRewardCatalog
import com.example.game.model.FortuneWheelCatalog
import com.example.game.model.PurchaseKind
import com.example.game.model.RewardedAdTarget
import com.example.game.model.ShopCatalog
import com.example.game.model.ShopCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopAndWheelUnitTest {

    @Test
    fun catalogDefinesExactPackagesWithoutDiamondsAndWithSpecialWeapons() {
        // #34: Diamonds currency completely removed
        assertEquals(listOf("COINS", "GEMS"), CurrencyType.entries.map { it.name })

        val gold = ShopCatalog.productsForCategory(ShopCategory.GOLD_COINS)
        assertEquals(6, gold.size)
        assertEquals(listOf(100, 500, 2_000, 10_000, 20_000, 50_000), gold.map { it.coinsGranted })
        assertEquals(listOf("Watch Ad", "$0.99", "$1.99", "$5.99", "$10.99", "$20.00"), gold.map { it.fallbackPriceLabel })
        assertEquals(PurchaseKind.REWARDED_AD, gold.first().kind)

        val gems = ShopCatalog.productsForCategory(ShopCategory.GEMS)
        assertEquals(6, gems.size)
        assertEquals(listOf(3, 10, 20, 500, 1_000, 2_500), gems.map { it.gemsGranted })
        assertEquals(listOf("Watch Ad", "$0.99", "$1.99", "$5.99", "$10.00", "$25.00"), gems.map { it.fallbackPriceLabel })
        assertEquals(PurchaseKind.REWARDED_AD, gems.first().kind)

        // #33: 4 special super-strength weapons
        val specialWeapons = ShopCatalog.productsForCategory(ShopCategory.SPECIAL_WEAPONS)
        assertEquals(4, specialWeapons.size)
        assertEquals(
            listOf("black_hole", "wormhole", "vortex_engine", "ranged_shooter"),
            specialWeapons.map { it.grantedWeaponId }
        )
        assertEquals(
            listOf("$5.99", "$7.99", "$4.99", "$5.00"),
            specialWeapons.map { it.fallbackPriceLabel }
        )
        assertTrue(specialWeapons.all { it.kind == PurchaseKind.NON_CONSUMABLE })

        val misc = ShopCatalog.productsForCategory(ShopCategory.MISCELLANEOUS)
        assertEquals(2, misc.size)
        val noAds = misc[0]
        assertEquals(ShopCatalog.PRODUCT_PERMANENT_NO_ADS, noAds.productId)
        assertEquals("$2.99", noAds.fallbackPriceLabel)
        assertEquals(PurchaseKind.NON_CONSUMABLE, noAds.kind)
        assertTrue(noAds.grantsPermanentNoAds)

        val x5Wheel = misc[1]
        assertEquals(ShopCatalog.PRODUCT_FORTUNE_WHEEL_X5, x5Wheel.productId)
        assertEquals("$5.99", x5Wheel.fallbackPriceLabel)
        assertEquals(PurchaseKind.CONSUMABLE, x5Wheel.kind)
        assertEquals(5, x5Wheel.wheelSpinsGranted)
        assertEquals(0, x5Wheel.coinsGranted)
        assertEquals(0, x5Wheel.gemsGranted)

        // 5 coin packs + 5 gem packs + 4 special weapons + 2 misc = 16 unique store product IDs
        val playIds = ShopCatalog.playBillingProductIds
        assertEquals(16, playIds.size)
        assertEquals(16, playIds.toSet().size)
    }

    @Test
    fun fortuneWheelOutcomesSumTo100PercentAndAwardExactPrizes() {
        val outcomes = FortuneWheelCatalog.outcomes
        assertEquals(8, outcomes.size)
        assertEquals(1000, outcomes.sumOf { it.weightPermille })

        assertEquals(1, FortuneWheelCatalog.pickOutcomeForPermille(0).number)
        assertEquals(1, FortuneWheelCatalog.pickOutcomeForPermille(54).number)
        assertEquals(2, FortuneWheelCatalog.pickOutcomeForPermille(55).number)
        assertEquals(3, FortuneWheelCatalog.pickOutcomeForPermille(127).number)
        assertEquals(4, FortuneWheelCatalog.pickOutcomeForPermille(218).number)
        assertEquals(5, FortuneWheelCatalog.pickOutcomeForPermille(323).number)
        assertEquals(6, FortuneWheelCatalog.pickOutcomeForPermille(450).number)
        assertEquals(7, FortuneWheelCatalog.pickOutcomeForPermille(600).number)
        assertEquals(8, FortuneWheelCatalog.pickOutcomeForPermille(780).number)
        assertEquals(8, FortuneWheelCatalog.pickOutcomeForPermille(999).number)

        val o1 = outcomes[0]
        assertEquals(2, o1.spinsGranted)
        assertEquals(10, o1.gemsGranted)
        assertTrue(o1.isJackpot)
        assertTrue(o1.shortValueLabel.isNotBlank())

        val o8 = outcomes[7]
        assertTrue(o8.isNothing)
        assertTrue(outcomes.all { it.shortValueLabel.isNotBlank() })
    }

    @Test
    fun dailyRewardsCycleAwardsExactSevenDaysAndEnforcesCooldown() = runBlocking {
        assertEquals(7, DailyRewardCatalog.CYCLE_DAYS)
        assertEquals(listOf(200, 400, 1_000, 2_000, 2_000, 4_000, 10_000), DailyRewardCatalog.rewards.map { it.coins })
        assertEquals(listOf(0, 0, 0, 0, 10, 20, 10), DailyRewardCatalog.rewards.map { it.gems })
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 1), DailyRewardCatalog.rewards.map { it.wheelSpins })

        val dao = InMemoryGameDao()
        val repo = GameRepository(dao = dao, frameClock = ShaderFrameClock.volatileForTests())
        repo.ensureSeeded()

        val t0 = 1_700_000_000_000L
        val startCoins = dao.getProfileOnce()!!.coins
        val startGems = dao.getProfileOnce()!!.gems

        // Claim Day 1
        val d1 = repo.claimDailyReward(t0)
        assertTrue(d1 is DailyRewardClaimResult.Claimed)
        assertEquals(1, (d1 as DailyRewardClaimResult.Claimed).reward.day)
        assertEquals(startCoins + 200, dao.getProfileOnce()!!.coins)

        // Immediately claiming again hits cooldown
        val blocked = repo.claimDailyReward(t0 + 60_000L)
        assertTrue(blocked is DailyRewardClaimResult.CooldownActive)

        // Advance through Days 2..7
        var cursor = t0
        for (expectedDay in 2..7) {
            cursor += DailyRewardCatalog.CLAIM_COOLDOWN_MS
            val claim = repo.claimDailyReward(cursor)
            assertTrue("Expected Day $expectedDay claim to succeed", claim is DailyRewardClaimResult.Claimed)
            assertEquals(expectedDay, (claim as DailyRewardClaimResult.Claimed).reward.day)
        }

        val finalProfile = dao.getProfileOnce()!!
        assertEquals(startCoins + 19_600, finalProfile.coins)
        assertEquals(startGems + 40, finalProfile.gems)
        assertEquals(1, finalProfile.fortuneWheelSpins)
        assertEquals(0, DailyRewardCatalog.completedInCurrentCycle(finalProfile.dailyRewardDay))
        assertEquals(7, DailyRewardCatalog.lastClaimedDayInCycle(finalProfile.dailyRewardDay))
        assertEquals(1, DailyRewardCatalog.nextClaimDay(finalProfile.dailyRewardDay))

        // Next day after Day 7 resets back to Day 1 reward and progress
        cursor += DailyRewardCatalog.CLAIM_COOLDOWN_MS
        val resetDay1 = repo.claimDailyReward(cursor)
        assertTrue(resetDay1 is DailyRewardClaimResult.Claimed)
        assertEquals(1, (resetDay1 as DailyRewardClaimResult.Claimed).reward.day)
        val afterResetProfile = dao.getProfileOnce()!!
        assertEquals(startCoins + 19_800, afterResetProfile.coins)
        assertEquals(1, DailyRewardCatalog.completedInCurrentCycle(afterResetProfile.dailyRewardDay))
        assertEquals(1, DailyRewardCatalog.lastClaimedDayInCycle(afterResetProfile.dailyRewardDay))
        assertEquals(2, DailyRewardCatalog.nextClaimDay(afterResetProfile.dailyRewardDay))
    }

    @Test
    fun repositoryIapWheelAdSuspensionSpecialWeaponsAndClearLocalWorkEndToEnd() = runBlocking {
        val dao = InMemoryGameDao()
        val repo = GameRepository(dao = dao, frameClock = ShaderFrameClock.volatileForTests())
        repo.ensureSeeded()

        val initial = dao.getProfileOnce()!!
        assertEquals(0, initial.fortuneWheelSpins)
        assertFalse(initial.permanentNoAds)

        // 1. Spin without spins fails cleanly
        assertTrue(repo.spinFortuneWheel() is FortuneWheelSpinResult.NoSpinsRemaining)

        // 2. Qualifying IAP < $2.99 ($0.99 Coins 500) grants Coins and suspends ads for exact 30m
        val t0 = 1_700_000_000_000L
        val coinPack500 = ShopCatalog.findById(ShopCatalog.PRODUCT_COINS_500)!!
        val res1 = repo.recordVerifiedIapPurchase(
            product = coinPack500,
            purchaseToken = "tok_coins_1",
            orderId = "GPA.1001",
            quantity = 1,
            purchaseTimeMs = t0,
            nowEpochMs = t0
        )
        assertTrue(res1 is IapGrantResult.Granted)

        val afterCoins = dao.getProfileOnce()!!
        assertEquals(t0 + AdSuppressionPolicy.TEMP_AD_SUSPENSION_MS, afterCoins.adFreeUntilEpochMs)
        assertTrue(AdSuppressionPolicy.areAdsDisabled(afterCoins.permanentNoAds, afterCoins.adFreeUntilEpochMs, t0 + 1_000L))
        assertFalse(AdSuppressionPolicy.areAdsDisabled(afterCoins.permanentNoAds, afterCoins.adFreeUntilEpochMs, t0 + AdSuppressionPolicy.TEMP_AD_SUSPENSION_MS + 1L))

        val blockedDuringTemp = repo.recordRewardedAdReward(RewardedAdTarget.GOLD_COINS_100, nowEpochMs = t0 + 60_000L)
        assertTrue(blockedDuringTemp is AdRewardGrantResult.BlockedAdsDisabled)

        val allowedAfterExpiry = repo.recordRewardedAdReward(
            target = RewardedAdTarget.GEMS_3,
            nowEpochMs = t0 + AdSuppressionPolicy.TEMP_AD_SUSPENSION_MS + 5_000L
        )
        assertTrue(allowedAfterExpiry is AdRewardGrantResult.Granted)
        assertEquals(3, (allowedAfterExpiry as AdRewardGrantResult.Granted).gemsGranted)

        // Duplicate purchase token NEVER double-grants
        val duplicateRes = repo.recordVerifiedIapPurchase(
            product = coinPack500,
            purchaseToken = "tok_coins_1",
            orderId = "GPA.1001",
            nowEpochMs = t0 + 100L
        )
        assertEquals(IapGrantResult.AlreadyProcessed, duplicateRes)

        // 3. Buy x5 Fortune Wheel ($5.99) -> grants exact 5 individual spins
        val wheelPack = ShopCatalog.findById(ShopCatalog.PRODUCT_FORTUNE_WHEEL_X5)!!
        val wheelBuy = repo.recordVerifiedIapPurchase(
            product = wheelPack,
            purchaseToken = "tok_wheel_1",
            orderId = "GPA.1002",
            nowEpochMs = t0 + 2_000L
        )
        assertTrue(wheelBuy is IapGrantResult.Granted)
        assertEquals(5, dao.getProfileOnce()!!.fortuneWheelSpins)

        // Spin outcome #1 (permille 10 -> +2 Spins +10 Gems): net spins = 5 - 1 + 2 = 6
        val gemsBeforeSpin = dao.getProfileOnce()!!.gems
        val spinJackpot = repo.spinFortuneWheel { 10 } as FortuneWheelSpinResult.Spun
        assertEquals(1, spinJackpot.outcome.number)
        assertEquals(6, spinJackpot.spinsRemaining)
        assertEquals(gemsBeforeSpin + 10, dao.getProfileOnce()!!.gems)

        // Spin outcome #8 (permille 900 -> Nothing): net spins = 6 - 1 = 5
        val spinNothing = repo.spinFortuneWheel { 900 } as FortuneWheelSpinResult.Spun
        assertEquals(8, spinNothing.outcome.number)
        assertEquals(5, spinNothing.spinsRemaining)

        // 4. Purchase Permanent No Ads ($2.99) -> permanently disabled, remains active on subsequent < $2.99 purchase
        val permanentPack = ShopCatalog.findById(ShopCatalog.PRODUCT_PERMANENT_NO_ADS)!!
        val permRes = repo.recordVerifiedIapPurchase(
            product = permanentPack,
            purchaseToken = "tok_perm_no_ads",
            orderId = "GPA.1003",
            nowEpochMs = t0 + 3_000L
        )
        assertTrue(permRes is IapGrantResult.Granted)
        assertTrue(dao.getProfileOnce()!!.permanentNoAds)

        val gem10 = ShopCatalog.findById(ShopCatalog.PRODUCT_GEMS_10)!!
        repo.recordVerifiedIapPurchase(
            product = gem10,
            purchaseToken = "tok_gems_10",
            orderId = "GPA.1004",
            nowEpochMs = t0 + 4_000L
        )
        assertTrue(dao.getProfileOnce()!!.permanentNoAds)
        assertEquals(AdSuppressionStatus.PermanentlyDisabled, AdSuppressionPolicy.evaluate(true, 0L, t0 + 999_999_999L))

        val blockedPermanent = repo.recordRewardedAdReward(RewardedAdTarget.GOLD_COINS_100, nowEpochMs = t0 + 999_999_999L)
        assertTrue(blockedPermanent is AdRewardGrantResult.BlockedAdsDisabled)

        // 5. Purchase Special Weapon (Black Hole $5.99) -> unlocked permanently
        val bhPack = ShopCatalog.findById(ShopCatalog.PRODUCT_WEAPON_BLACK_HOLE)!!
        val bhRes = repo.recordVerifiedIapPurchase(
            product = bhPack,
            purchaseToken = "tok_bh_1",
            orderId = "GPA.1005",
            nowEpochMs = t0 + 5_000L
        )
        assertTrue(bhRes is IapGrantResult.Granted)
        assertTrue(dao.getWeaponOnce("black_hole")?.unlocked == true)

        // 6. Export & Cloud Save round-trip preserves spins, no-ads, special weapon, and has NO diamonds field
        val exported = repo.exportCurrentSnapshot()
        assertEquals(5, exported.fortuneWheelSpins)
        assertTrue(exported.permanentNoAds)
        assertTrue(exported.weaponLevels["black_hole"]?.unlocked == true)

        val encoded = CloudSaveMapper.toCreateMap(userId = "user_iap_1", snapshot = exported, deviceLabel = "Pixel 9")
        assertNull(encoded["diamonds"])
        assertEquals(5, encoded["fortuneWheelSpins"])
        assertEquals(true, encoded["permanentNoAds"])

        val freshDao = InMemoryGameDao()
        val freshRepo = GameRepository(dao = freshDao, frameClock = ShaderFrameClock.volatileForTests())
        freshRepo.ensureSeeded()
        assertTrue(freshRepo.restoreFromSnapshot(exported))
        val restored = freshDao.getProfileOnce()!!
        assertEquals(5, restored.fortuneWheelSpins)
        assertTrue(restored.permanentNoAds)
        assertTrue(freshDao.getWeaponOnce("black_hole")?.unlocked == true)

        // 7. Separate clearAllLocalData resets local repo cleanly
        repo.clearAllLocalData()
        val resetProfile = dao.getProfileOnce()!!
        assertEquals(ShaderFrameClock.defaultPitchStride(), resetProfile.coins)
        assertEquals(0, resetProfile.fortuneWheelSpins)
        assertFalse(resetProfile.permanentNoAds)
        assertNotNull(dao.getWeaponOnce("pulse_pistol"))
    }

    private class InMemoryGameDao : GameDao {
        private val profileFlow = MutableStateFlow<PlayerProfileEntity?>(null)
        private val weaponsMap = linkedMapOf<String, WeaponProgressEntity>()
        private val weaponsFlow = MutableStateFlow<List<WeaponProgressEntity>>(emptyList())
        private val stagesMap = linkedMapOf<Int, StageProgressEntity>()
        private val stagesFlow = MutableStateFlow<List<StageProgressEntity>>(emptyList())
        private val challengesMap = linkedMapOf<String, ChallengeProgressEntity>()
        private val challengesFlow = MutableStateFlow<List<ChallengeProgressEntity>>(emptyList())
        private val filmsMap = linkedMapOf<String, WatchedFilmEntity>()
        private val filmsFlow = MutableStateFlow<List<WatchedFilmEntity>>(emptyList())
        private val claimedMap = linkedMapOf<String, ClaimedAchievementEntity>()
        private val claimedFlow = MutableStateFlow<List<ClaimedAchievementEntity>>(emptyList())
        private val skinsMap = linkedMapOf<String, UnlockedSkinEntity>()
        private val skinsFlow = MutableStateFlow<List<UnlockedSkinEntity>>(emptyList())
        private val roomsMap = linkedMapOf<String, CustomRoomEntity>()
        private val roomsFlow = MutableStateFlow<List<CustomRoomEntity>>(emptyList())
        private val purchasesMap = linkedMapOf<String, ProcessedPurchaseEntity>()
        private val purchasesFlow = MutableStateFlow<List<ProcessedPurchaseEntity>>(emptyList())

        override fun observeProfile(): Flow<PlayerProfileEntity?> = profileFlow
        override suspend fun getProfileOnce(): PlayerProfileEntity? = profileFlow.value
        override suspend fun upsertProfile(profile: PlayerProfileEntity) {
            profileFlow.value = profile
        }
        override suspend fun clearProfile() {
            profileFlow.value = null
        }

        override fun observeWeapons(): Flow<List<WeaponProgressEntity>> = weaponsFlow
        override suspend fun getWeaponOnce(weaponId: String): WeaponProgressEntity? = weaponsMap[weaponId]
        override suspend fun upsertWeapon(weapon: WeaponProgressEntity) {
            weaponsMap[weapon.weaponId] = weapon
            weaponsFlow.value = weaponsMap.values.toList()
        }
        override suspend fun insertWeaponsIfAbsent(weapons: List<WeaponProgressEntity>) {
            weapons.forEach { weaponsMap.putIfAbsent(it.weaponId, it) }
            weaponsFlow.value = weaponsMap.values.toList()
        }

        override fun observeStages(): Flow<List<StageProgressEntity>> = stagesFlow
        override suspend fun getStageOnce(stageId: Int): StageProgressEntity? = stagesMap[stageId]
        override suspend fun upsertStage(stage: StageProgressEntity) {
            stagesMap[stage.stageId] = stage
            stagesFlow.value = stagesMap.values.sortedBy { it.stageId }
        }
        override suspend fun insertStagesIfAbsent(stages: List<StageProgressEntity>) {
            stages.forEach { stagesMap.putIfAbsent(it.stageId, it) }
            stagesFlow.value = stagesMap.values.sortedBy { it.stageId }
        }

        override fun observeChallenges(): Flow<List<ChallengeProgressEntity>> = challengesFlow
        override suspend fun getChallengeOnce(challengeId: String): ChallengeProgressEntity? = challengesMap[challengeId]
        override suspend fun upsertChallenge(challenge: ChallengeProgressEntity) {
            challengesMap[challenge.challengeId] = challenge
            challengesFlow.value = challengesMap.values.toList()
        }

        override fun observeWatchedFilms(): Flow<List<WatchedFilmEntity>> = filmsFlow
        override suspend fun markFilmWatched(film: WatchedFilmEntity) {
            filmsMap.putIfAbsent(film.filmId, film)
            filmsFlow.value = filmsMap.values.toList()
        }

        override fun observeClaimedAchievements(): Flow<List<ClaimedAchievementEntity>> = claimedFlow
        override suspend fun getClaimedAchievementsOnce(): List<ClaimedAchievementEntity> = claimedMap.values.toList()
        override suspend fun markAchievementClaimed(achievement: ClaimedAchievementEntity) {
            claimedMap.putIfAbsent(achievement.achievementId, achievement)
            claimedFlow.value = claimedMap.values.toList()
        }

        override fun observeUnlockedSkins(): Flow<List<UnlockedSkinEntity>> = skinsFlow
        override suspend fun getUnlockedSkinOnce(skinId: String): UnlockedSkinEntity? = skinsMap[skinId]
        override suspend fun insertUnlockedSkinsIfAbsent(skins: List<UnlockedSkinEntity>) {
            skins.forEach { skinsMap.putIfAbsent(it.skinId, it) }
            skinsFlow.value = skinsMap.values.toList()
        }
        override suspend fun upsertUnlockedSkin(skin: UnlockedSkinEntity) {
            skinsMap[skin.skinId] = skin
            skinsFlow.value = skinsMap.values.toList()
        }

        override fun observeCustomRooms(): Flow<List<CustomRoomEntity>> = roomsFlow
        override suspend fun upsertCustomRoom(room: CustomRoomEntity) {
            roomsMap[room.roomId] = room
            roomsFlow.value = roomsMap.values.sortedByDescending { it.updatedAtMs }
        }
        override suspend fun deleteCustomRoomById(roomId: String) {
            roomsMap.remove(roomId)
            roomsFlow.value = roomsMap.values.sortedByDescending { it.updatedAtMs }
        }

        override suspend fun getWeaponsOnce(): List<WeaponProgressEntity> = weaponsMap.values.toList()
        override suspend fun getStagesOnce(): List<StageProgressEntity> = stagesMap.values.toList()
        override suspend fun getChallengesOnce(): List<ChallengeProgressEntity> = challengesMap.values.toList()
        override suspend fun getWatchedFilmsOnce(): List<WatchedFilmEntity> = filmsMap.values.toList()
        override suspend fun getUnlockedSkinsOnce(): List<UnlockedSkinEntity> = skinsMap.values.toList()
        override suspend fun getCustomRoomsOnce(): List<CustomRoomEntity> = roomsMap.values.sortedByDescending { it.updatedAtMs }

        override fun observeProcessedPurchases(): Flow<List<ProcessedPurchaseEntity>> = purchasesFlow
        override suspend fun getProcessedPurchaseOnce(purchaseToken: String): ProcessedPurchaseEntity? = purchasesMap[purchaseToken]
        override suspend fun getProcessedPurchasesOnce(): List<ProcessedPurchaseEntity> = purchasesMap.values.sortedByDescending { it.processedAtMs }
        override suspend fun insertProcessedPurchaseIfAbsent(purchase: ProcessedPurchaseEntity): Long {
            if (purchase.purchaseToken in purchasesMap) return -1L
            purchasesMap[purchase.purchaseToken] = purchase
            purchasesFlow.value = purchasesMap.values.sortedByDescending { it.processedAtMs }
            return purchasesMap.size.toLong()
        }
        override suspend fun clearProcessedPurchases() {
            purchasesMap.clear()
            purchasesFlow.value = emptyList()
        }

        override suspend fun upsertWeapons(weapons: List<WeaponProgressEntity>) {
            weapons.forEach { weaponsMap[it.weaponId] = it }
            weaponsFlow.value = weaponsMap.values.toList()
        }
        override suspend fun upsertStages(stages: List<StageProgressEntity>) {
            stages.forEach { stagesMap[it.stageId] = it }
            stagesFlow.value = stagesMap.values.sortedBy { it.stageId }
        }
        override suspend fun upsertChallenges(challenges: List<ChallengeProgressEntity>) {
            challenges.forEach { challengesMap[it.challengeId] = it }
            challengesFlow.value = challengesMap.values.toList()
        }
        override suspend fun upsertWatchedFilms(films: List<WatchedFilmEntity>) {
            films.forEach { filmsMap[it.filmId] = it }
            filmsFlow.value = filmsMap.values.toList()
        }
        override suspend fun upsertClaimedAchievements(achievements: List<ClaimedAchievementEntity>) {
            achievements.forEach { claimedMap[it.achievementId] = it }
            claimedFlow.value = claimedMap.values.toList()
        }
        override suspend fun upsertUnlockedSkins(skins: List<UnlockedSkinEntity>) {
            skins.forEach { skinsMap[it.skinId] = it }
            skinsFlow.value = skinsMap.values.toList()
        }
        override suspend fun upsertCustomRooms(rooms: List<CustomRoomEntity>) {
            rooms.forEach { roomsMap[it.roomId] = it }
            roomsFlow.value = roomsMap.values.sortedByDescending { it.updatedAtMs }
        }

        override suspend fun clearWeapons() {
            weaponsMap.clear()
            weaponsFlow.value = emptyList()
        }
        override suspend fun clearStages() {
            stagesMap.clear()
            stagesFlow.value = emptyList()
        }
        override suspend fun clearChallenges() {
            challengesMap.clear()
            challengesFlow.value = emptyList()
        }
        override suspend fun clearWatchedFilms() {
            filmsMap.clear()
            filmsFlow.value = emptyList()
        }
        override suspend fun clearClaimedAchievements() {
            claimedMap.clear()
            claimedFlow.value = emptyList()
        }
        override suspend fun clearUnlockedSkins() {
            skinsMap.clear()
            skinsFlow.value = emptyList()
        }
        override suspend fun clearCustomRooms() {
            roomsMap.clear()
            roomsFlow.value = emptyList()
        }

        override suspend fun clearAllLocalData() {
            clearProfile()
            clearWeapons()
            clearStages()
            clearChallenges()
            clearWatchedFilms()
            clearClaimedAchievements()
            clearUnlockedSkins()
            clearCustomRooms()
            clearProcessedPurchases()
        }
    }
}
