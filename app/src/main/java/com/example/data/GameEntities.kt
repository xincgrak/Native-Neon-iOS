package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 260,
    val gems: Int = 10,
    val fortuneWheelSpins: Int = 0,
    val permanentNoAds: Boolean = false,
    val adFreeUntilEpochMs: Long = 0L,
    val verifiedStoreCoins: Int = 0,
    val verifiedStoreGems: Int = 0,
    val verifiedStoreSpins: Int = 0,
    val dailyRewardDay: Int = 0,
    val lastDailyRewardEpochMs: Long = 0L,
    val selectedWeaponId: String = "pulse_pistol",
    // Player Bio-Mods & Capabilities (13 total)
    val healthLevel: Int = 1,
    val speedLevel: Int = 1,
    val staminaRecoveryLevel: Int = 1,
    val boostLevel: Int = 1,
    val fieldMagnetLevel: Int = 1,
    val overdriveLevel: Int = 1,
    val overdriveUnlocked: Boolean = false,
    val nanoRegenLevel: Int = 1,
    val critModuleLevel: Int = 1,
    val armorPlatingLevel: Int = 1,
    val kineticSurgeLevel: Int = 1,
    val phaseEvasionLevel: Int = 1,
    val salvageScannerLevel: Int = 1,
    val cooldownMatrixLevel: Int = 1,
    val selectedPlayerSkinId: String = "default_cyan",
    val driveCharges: Int = 0,
    val totalKills: Int = 0,
    val totalRuns: Int = 0
)

@Entity(tableName = "processed_purchases")
data class ProcessedPurchaseEntity(
    @PrimaryKey val purchaseToken: String,
    val orderId: String = "",
    val productId: String,
    val quantity: Int = 1,
    val purchaseTimeMs: Long = 0L,
    val rewardSummary: String = "",
    val processedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "weapon_progress")
data class WeaponProgressEntity(
    @PrimaryKey val weaponId: String,
    val unlocked: Boolean,
    val fireRateLevel: Int = 1,
    val magSizeLevel: Int = 1,
    val damageLevel: Int = 1,
    val reloadSpeedLevel: Int = 1,
    val recoilControlLevel: Int = 1,
    val bulletVelocityLevel: Int = 1,
    val armorShredLevel: Int = 1,
    val critAmplifierLevel: Int = 1,
    val elementalChargeLevel: Int = 1,
    val targetLockLevel: Int = 1,
    val specialSkillLevel: Int = 1,
    val equippedSkinId: String = "factory_steel"
)

@Entity(tableName = "stage_progress")
data class StageProgressEntity(
    @PrimaryKey val stageId: Int,
    val unlocked: Boolean,
    val completed: Boolean = false,
    val bestStars: Int = 0,
    val highScore: Int = 0
)

@Entity(tableName = "challenge_progress")
data class ChallengeProgressEntity(
    @PrimaryKey val challengeId: String,
    val completedCount: Int = 0,
    val bestScore: Int = 0
)

@Entity(tableName = "watched_films")
data class WatchedFilmEntity(
    @PrimaryKey val filmId: String,
    val watchedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "claimed_achievements")
data class ClaimedAchievementEntity(
    @PrimaryKey val achievementId: String,
    val claimedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "unlocked_skins")
data class UnlockedSkinEntity(
    @PrimaryKey val skinId: String,
    val unlockedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_rooms")
data class CustomRoomEntity(
    @PrimaryKey val roomId: String,
    val name: String,
    val jsonPayload: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)
