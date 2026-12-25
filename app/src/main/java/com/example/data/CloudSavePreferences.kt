package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "neon_striker_settings"
)

enum class ScreenOrientationMode(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    REVERSE_LANDSCAPE("Inverted Landscape"),
    REVERSE_PORTRAIT("Inverted Portrait");

    companion object {
        fun fromName(name: String?): ScreenOrientationMode =
            entries.firstOrNull { it.name == name } ?: PORTRAIT
    }
}

data class PlayerIdentityProfile(
    val displayName: String = "Striker",
    val username: String = "striker01",
    val idCode: String = "100"
) {
    val fullTag: String
        get() = "$username#${sanitizeIdCode(idCode)}"

    companion object {
        fun sanitizeIdCode(raw: String): String {
            val digits = raw.filter { it.isDigit() }.take(3)
            return digits.padStart(3, '0').takeIf { digits.isNotEmpty() } ?: "100"
        }
    }
}

data class AppSettingsData(
    val cloudSaveEnabled: Boolean = false,
    val lacsEnabled: Boolean = true,
    val offlinePendingSync: Boolean = false,
    val lastCloudSyncEpochMs: Long = 0L,
    val audioEnabled: Boolean = true,
    val soundVolume: Float = 1.0f,
    val brightness: Float = 1.0f,
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.PORTRAIT,
    val profileName: String = "Striker",
    val profileUsername: String = "striker01",
    val mpIdCode: String = "100"
) {
    val identity: PlayerIdentityProfile
        get() = PlayerIdentityProfile(
            displayName = profileName.ifBlank { "Striker" },
            username = profileUsername.ifBlank { "striker01" },
            idCode = PlayerIdentityProfile.sanitizeIdCode(mpIdCode)
        )
}

class CloudSavePreferences(private val context: Context) {
    private object Keys {
        val CLOUD_SAVE_ENABLED = booleanPreferencesKey("cloud_save_enabled")
        val LACS_ENABLED = booleanPreferencesKey("lacs_enabled")
        val OFFLINE_PENDING_SYNC = booleanPreferencesKey("offline_pending_sync")
        val LAST_CLOUD_SYNC_MS = longPreferencesKey("last_cloud_sync_ms")
        val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_USERNAME = stringPreferencesKey("profile_username")
        val MP_ID_CODE = stringPreferencesKey("mp_id_code")
    }

    val settingsFlow: Flow<AppSettingsData> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettingsData(
                cloudSaveEnabled = prefs[Keys.CLOUD_SAVE_ENABLED] ?: false,
                lacsEnabled = prefs[Keys.LACS_ENABLED] ?: true,
                offlinePendingSync = prefs[Keys.OFFLINE_PENDING_SYNC] ?: false,
                lastCloudSyncEpochMs = prefs[Keys.LAST_CLOUD_SYNC_MS] ?: 0L,
                audioEnabled = prefs[Keys.AUDIO_ENABLED] ?: true,
                soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
                brightness = (prefs[Keys.BRIGHTNESS] ?: 1.0f).coerceIn(0.15f, 1f),
                orientationMode = ScreenOrientationMode.fromName(prefs[Keys.ORIENTATION_MODE]),
                profileName = prefs[Keys.PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "Striker",
                profileUsername = prefs[Keys.PROFILE_USERNAME]?.takeIf { it.isNotBlank() } ?: "striker01",
                mpIdCode = PlayerIdentityProfile.sanitizeIdCode(prefs[Keys.MP_ID_CODE] ?: "100")
            )
        }

    suspend fun setCloudSaveEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CLOUD_SAVE_ENABLED] = enabled
        }
    }

    suspend fun setLacsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LACS_ENABLED] = enabled
        }
    }

    suspend fun setOfflinePendingSync(pending: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_PENDING_SYNC] = pending
        }
    }

    suspend fun setLastCloudSyncEpochMs(epochMs: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_SYNC_MS] = epochMs
        }
    }

    suspend fun setAudioEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.AUDIO_ENABLED] = enabled
        }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setBrightness(brightness: Float) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BRIGHTNESS] = brightness.coerceIn(0.15f, 1f)
        }
    }

    suspend fun setOrientationMode(mode: ScreenOrientationMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ORIENTATION_MODE] = mode.name
        }
    }

    suspend fun savePlayerProfile(
        displayName: String,
        username: String,
        idCode: String = "100"
    ) {
        val cleanName = displayName.trim().take(24).ifEmpty { "Striker" }
        val cleanUser = username.trim()
            .removePrefix("@")
            .lowercase()
            .replace(Regex("[^a-z0-9._-]"), "")
            .take(20)
            .ifEmpty { "striker01" }
        val cleanCode = PlayerIdentityProfile.sanitizeIdCode(idCode)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = cleanName
            prefs[Keys.PROFILE_USERNAME] = cleanUser
            prefs[Keys.MP_ID_CODE] = cleanCode
        }
    }

    suspend fun resetLocalSyncMetadata() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_SYNC_MS] = 0L
            prefs[Keys.OFFLINE_PENDING_SYNC] = false
        }
    }
}
