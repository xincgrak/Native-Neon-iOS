package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM weapon_progress")
    fun observeWeapons(): Flow<List<WeaponProgressEntity>>

    @Query("SELECT * FROM weapon_progress WHERE weaponId = :weaponId")
    suspend fun getWeaponOnce(weaponId: String): WeaponProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeapon(weapon: WeaponProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWeaponsIfAbsent(weapons: List<WeaponProgressEntity>)

    @Query("SELECT * FROM stage_progress ORDER BY stageId ASC")
    fun observeStages(): Flow<List<StageProgressEntity>>

    @Query("SELECT * FROM stage_progress WHERE stageId = :stageId")
    suspend fun getStageOnce(stageId: Int): StageProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStage(stage: StageProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStagesIfAbsent(stages: List<StageProgressEntity>)

    @Query("SELECT * FROM challenge_progress")
    fun observeChallenges(): Flow<List<ChallengeProgressEntity>>

    @Query("SELECT * FROM challenge_progress WHERE challengeId = :challengeId")
    suspend fun getChallengeOnce(challengeId: String): ChallengeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenge(challenge: ChallengeProgressEntity)

    @Query("SELECT * FROM watched_films")
    fun observeWatchedFilms(): Flow<List<WatchedFilmEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markFilmWatched(film: WatchedFilmEntity)

    @Query("SELECT * FROM claimed_achievements")
    fun observeClaimedAchievements(): Flow<List<ClaimedAchievementEntity>>

    @Query("SELECT * FROM claimed_achievements")
    suspend fun getClaimedAchievementsOnce(): List<ClaimedAchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markAchievementClaimed(achievement: ClaimedAchievementEntity)

    @Query("SELECT * FROM unlocked_skins")
    fun observeUnlockedSkins(): Flow<List<UnlockedSkinEntity>>

    @Query("SELECT * FROM unlocked_skins WHERE skinId = :skinId")
    suspend fun getUnlockedSkinOnce(skinId: String): UnlockedSkinEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnlockedSkinsIfAbsent(skins: List<UnlockedSkinEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlockedSkin(skin: UnlockedSkinEntity)

    @Query("SELECT * FROM custom_rooms ORDER BY updatedAtMs DESC")
    fun observeCustomRooms(): Flow<List<CustomRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomRoom(room: CustomRoomEntity)

    @Query("DELETE FROM custom_rooms WHERE roomId = :roomId")
    suspend fun deleteCustomRoomById(roomId: String)

    @Query("SELECT * FROM weapon_progress")
    suspend fun getWeaponsOnce(): List<WeaponProgressEntity>

    @Query("SELECT * FROM stage_progress")
    suspend fun getStagesOnce(): List<StageProgressEntity>

    @Query("SELECT * FROM challenge_progress")
    suspend fun getChallengesOnce(): List<ChallengeProgressEntity>

    @Query("SELECT * FROM watched_films")
    suspend fun getWatchedFilmsOnce(): List<WatchedFilmEntity>

    @Query("SELECT * FROM unlocked_skins")
    suspend fun getUnlockedSkinsOnce(): List<UnlockedSkinEntity>

    @Query("SELECT * FROM custom_rooms ORDER BY updatedAtMs DESC")
    suspend fun getCustomRoomsOnce(): List<CustomRoomEntity>

    @Query("SELECT * FROM processed_purchases ORDER BY processedAtMs DESC")
    fun observeProcessedPurchases(): Flow<List<ProcessedPurchaseEntity>>

    @Query("SELECT * FROM processed_purchases WHERE purchaseToken = :purchaseToken")
    suspend fun getProcessedPurchaseOnce(purchaseToken: String): ProcessedPurchaseEntity?

    @Query("SELECT * FROM processed_purchases ORDER BY processedAtMs DESC")
    suspend fun getProcessedPurchasesOnce(): List<ProcessedPurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProcessedPurchaseIfAbsent(purchase: ProcessedPurchaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeapons(weapons: List<WeaponProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStages(stages: List<StageProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenges(challenges: List<ChallengeProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchedFilms(films: List<WatchedFilmEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClaimedAchievements(achievements: List<ClaimedAchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlockedSkins(skins: List<UnlockedSkinEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomRooms(rooms: List<CustomRoomEntity>)

    @Query("DELETE FROM weapon_progress")
    suspend fun clearWeapons()

    @Query("DELETE FROM stage_progress")
    suspend fun clearStages()

    @Query("DELETE FROM challenge_progress")
    suspend fun clearChallenges()

    @Query("DELETE FROM watched_films")
    suspend fun clearWatchedFilms()

    @Query("DELETE FROM claimed_achievements")
    suspend fun clearClaimedAchievements()

    @Query("DELETE FROM unlocked_skins")
    suspend fun clearUnlockedSkins()

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM processed_purchases")
    suspend fun clearProcessedPurchases()

    @Query("DELETE FROM custom_rooms")
    suspend fun clearCustomRooms()

    @androidx.room.Transaction
    suspend fun clearAllLocalData() {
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

    @androidx.room.Transaction
    suspend fun replaceAllSnapshotData(
        profile: PlayerProfileEntity,
        weapons: List<WeaponProgressEntity>,
        stages: List<StageProgressEntity>,
        challenges: List<ChallengeProgressEntity>,
        watchedFilms: List<WatchedFilmEntity>,
        claimedAchievements: List<ClaimedAchievementEntity>,
        unlockedSkins: List<UnlockedSkinEntity>,
        customRooms: List<CustomRoomEntity>
    ) {
        upsertProfile(profile)
        clearWeapons()
        upsertWeapons(weapons)
        clearStages()
        upsertStages(stages)
        clearChallenges()
        if (challenges.isNotEmpty()) upsertChallenges(challenges)
        clearWatchedFilms()
        if (watchedFilms.isNotEmpty()) upsertWatchedFilms(watchedFilms)
        clearClaimedAchievements()
        if (claimedAchievements.isNotEmpty()) upsertClaimedAchievements(claimedAchievements)
        clearUnlockedSkins()
        upsertUnlockedSkins(unlockedSkins)
        clearCustomRooms()
        if (customRooms.isNotEmpty()) upsertCustomRooms(customRooms)
    }
}
