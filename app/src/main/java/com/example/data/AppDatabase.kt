package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        WeaponProgressEntity::class,
        StageProgressEntity::class,
        ChallengeProgressEntity::class,
        WatchedFilmEntity::class,
        ClaimedAchievementEntity::class,
        UnlockedSkinEntity::class,
        CustomRoomEntity::class,
        ProcessedPurchaseEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN selectedPlayerSkinId TEXT NOT NULL DEFAULT 'default_cyan'"
                )
                db.execSQL(
                    "ALTER TABLE weapon_progress ADD COLUMN equippedSkinId TEXT NOT NULL DEFAULT 'factory_steel'"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS unlocked_skins (skinId TEXT NOT NULL PRIMARY KEY, unlockedAtMs INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS custom_rooms (roomId TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, jsonPayload TEXT NOT NULL, updatedAtMs INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN overdriveUnlocked INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN diamonds INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN fortuneWheelSpins INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN permanentNoAds INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN adFreeUntilEpochMs INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN verifiedStoreCoins INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN verifiedStoreGems INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN verifiedStoreDiamonds INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN verifiedStoreSpins INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS processed_purchases (purchaseToken TEXT NOT NULL PRIMARY KEY, orderId TEXT NOT NULL, productId TEXT NOT NULL, quantity INTEGER NOT NULL, purchaseTimeMs INTEGER NOT NULL, rewardSummary TEXT NOT NULL, processedAtMs INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Rebuild player_profile without diamonds/verifiedStoreDiamonds and with 5 new pilot slots + daily rewards
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS player_profile_new (
                        id INTEGER NOT NULL PRIMARY KEY,
                        coins INTEGER NOT NULL,
                        gems INTEGER NOT NULL,
                        fortuneWheelSpins INTEGER NOT NULL,
                        permanentNoAds INTEGER NOT NULL,
                        adFreeUntilEpochMs INTEGER NOT NULL,
                        verifiedStoreCoins INTEGER NOT NULL,
                        verifiedStoreGems INTEGER NOT NULL,
                        verifiedStoreSpins INTEGER NOT NULL,
                        dailyRewardDay INTEGER NOT NULL,
                        lastDailyRewardEpochMs INTEGER NOT NULL,
                        selectedWeaponId TEXT NOT NULL,
                        healthLevel INTEGER NOT NULL,
                        speedLevel INTEGER NOT NULL,
                        staminaRecoveryLevel INTEGER NOT NULL,
                        boostLevel INTEGER NOT NULL,
                        fieldMagnetLevel INTEGER NOT NULL,
                        overdriveLevel INTEGER NOT NULL,
                        overdriveUnlocked INTEGER NOT NULL,
                        nanoRegenLevel INTEGER NOT NULL,
                        critModuleLevel INTEGER NOT NULL,
                        armorPlatingLevel INTEGER NOT NULL,
                        kineticSurgeLevel INTEGER NOT NULL,
                        phaseEvasionLevel INTEGER NOT NULL,
                        salvageScannerLevel INTEGER NOT NULL,
                        cooldownMatrixLevel INTEGER NOT NULL,
                        selectedPlayerSkinId TEXT NOT NULL,
                        totalKills INTEGER NOT NULL,
                        totalRuns INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO player_profile_new (
                        id, coins, gems, fortuneWheelSpins, permanentNoAds, adFreeUntilEpochMs,
                        verifiedStoreCoins, verifiedStoreGems, verifiedStoreSpins,
                        dailyRewardDay, lastDailyRewardEpochMs,
                        selectedWeaponId, healthLevel, speedLevel, staminaRecoveryLevel,
                        boostLevel, fieldMagnetLevel, overdriveLevel, overdriveUnlocked,
                        nanoRegenLevel, critModuleLevel,
                        armorPlatingLevel, kineticSurgeLevel, phaseEvasionLevel, salvageScannerLevel, cooldownMatrixLevel,
                        selectedPlayerSkinId, totalKills, totalRuns
                    )
                    SELECT
                        id, coins, gems, fortuneWheelSpins, permanentNoAds, adFreeUntilEpochMs,
                        verifiedStoreCoins, verifiedStoreGems, verifiedStoreSpins,
                        0, 0,
                        selectedWeaponId, healthLevel, speedLevel, staminaRecoveryLevel,
                        boostLevel, fieldMagnetLevel, overdriveLevel, overdriveUnlocked,
                        nanoRegenLevel, critModuleLevel,
                        1, 1, 1, 1, 1,
                        selectedPlayerSkinId, totalKills, totalRuns
                    FROM player_profile
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE player_profile")
                db.execSQL("ALTER TABLE player_profile_new RENAME TO player_profile")

                // Add 5 new weapon upgrade columns
                db.execSQL("ALTER TABLE weapon_progress ADD COLUMN armorShredLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE weapon_progress ADD COLUMN critAmplifierLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE weapon_progress ADD COLUMN elementalChargeLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE weapon_progress ADD COLUMN targetLockLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE weapon_progress ADD COLUMN specialSkillLevel INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN driveCharges INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "neon_striker.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
