package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CloudSaveRecord
import com.example.data.GameProfileSnapshot
import com.example.data.PlayerIdentityProfile
import com.example.data.ScreenOrientationMode
import com.example.game.model.AdSuppressionPolicy
import com.example.game.model.AdSuppressionStatus
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarningAmber
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

data class CloudSaveUiState(
    val enabled: Boolean = false,
    val isSignedIn: Boolean = false,
    val accountEmail: String? = null,
    val accountDisplayName: String? = null,
    val isBusy: Boolean = false,
    val statusText: String = "Off (Saved locally on device)",
    val lastSyncEpochMs: Long = 0L,
    val remoteMetadataDevice: String? = null,
    val remoteUpdatedAtMs: Long = 0L,
    val pendingConflictRecord: CloudSaveRecord? = null,
    val lastError: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    localProfile: GameProfileSnapshot,
    playerIdentity: PlayerIdentityProfile,
    isAudioEnabled: Boolean,
    soundVolume: Float = 1.0f,
    brightness: Float = 1.0f,
    orientationMode: ScreenOrientationMode = ScreenOrientationMode.PORTRAIT,
    lacsEnabled: Boolean = true,
    cloudState: CloudSaveUiState,
    onDismiss: () -> Unit,
    onSavePlayerProfile: (name: String, username: String, idCode: String) -> Unit,
    onToggleAudio: () -> Unit,
    onSetSoundVolume: (Float) -> Unit = {},
    onSetBrightness: (Float) -> Unit = {},
    onSetOrientationMode: (ScreenOrientationMode) -> Unit = {},
    onSetLacsEnabled: (Boolean) -> Unit = {},
    onClearLocalData: () -> Unit = {},
    onClearCloudData: () -> Unit = {},
    onSetCloudSaveEnabled: (Boolean, Context) -> Unit,
    onSignInGoogle: (Context) -> Unit,
    onUploadNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onResolveConflictKeepLocal: () -> Unit,
    onResolveConflictUseCloud: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onRestorePurchases: () -> Unit = {},
    onRetryCloudError: (Context) -> Unit = {},
    onDismissCloudError: () -> Unit = {}
) {
    val context = LocalContext.current
    var nameInput by remember(playerIdentity.displayName) { mutableStateOf(playerIdentity.displayName) }
    var usernameInput by remember(playerIdentity.username) { mutableStateOf(playerIdentity.username) }
    var idCodeInput by remember(playerIdentity.idCode) { mutableStateOf(playerIdentity.idCode) }
    var showClearLocalConfirm by remember { mutableStateOf(false) }
    var showClearCloudConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Profile, sound, brightness, screen & save sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Settings",
                            tint = TextSecondary
                        )
                    }
                }

                // Pilot Profile Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Badge,
                                    contentDescription = stringResource(R.string.settings_profile_title),
                                    tint = PlasmaViolet
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_profile_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "ID: ${playerIdentity.fullTag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_profile_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(24) },
                            label = { Text(stringResource(R.string.settings_profile_name_label)) },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = NeonCyan) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_profile_name_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = SlateBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondary
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = usernameInput,
                                onValueChange = {
                                    usernameInput = it.removePrefix("@").replace(" ", "").take(20)
                                },
                                label = { Text(stringResource(R.string.settings_profile_username_label)) },
                                prefix = { Text("@", color = NeonCyan) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.6f)
                                    .testTag("settings_profile_username_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = NeonCyan,
                                    unfocusedLabelColor = TextSecondary
                                )
                            )
                            OutlinedTextField(
                                value = idCodeInput,
                                onValueChange = { raw ->
                                    idCodeInput = raw.filter { it.isDigit() }.take(3)
                                },
                                label = { Text("3-Digit ID") },
                                prefix = { Text("#", color = CoinGold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_profile_id_code_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CoinGold,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = CoinGold,
                                    unfocusedLabelColor = TextSecondary
                                )
                            )
                        }

                        Button(
                            onClick = {
                                val sanitizedCode = PlayerIdentityProfile.sanitizeIdCode(idCodeInput)
                                idCodeInput = sanitizedCode
                                onSavePlayerProfile(nameInput, usernameInput, sanitizedCode)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_save_profile_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PlasmaViolet,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_profile_save).uppercase(),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Sound & Brightness Controls Card (#20, #25)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAudioEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = stringResource(R.string.settings_audio_title),
                                    tint = if (isAudioEnabled) NeonCyan else TextSecondary
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_audio_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (isAudioEnabled) "Volume: ${(soundVolume * 100).roundToInt()}%" else "Muted",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = isAudioEnabled,
                                onCheckedChange = { onToggleAudio() },
                                modifier = Modifier.testTag("settings_audio_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidBlack,
                                    checkedTrackColor = NeonCyan,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = GunmetalElevated
                                )
                            )
                        }

                        Slider(
                            value = soundVolume,
                            onValueChange = onSetSoundVolume,
                            valueRange = 0f..1f,
                            enabled = isAudioEnabled,
                            modifier = Modifier.testTag("settings_sound_volume_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BrightnessHigh,
                                    contentDescription = "Brightness",
                                    tint = CoinGold
                                )
                                Text(
                                    text = "Brightness",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "${(brightness * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoinGold
                            )
                        }
                        Slider(
                            value = brightness,
                            onValueChange = onSetBrightness,
                            valueRange = 0.15f..1.0f,
                            modifier = Modifier.testTag("settings_brightness_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = CoinGold,
                                activeTrackColor = CoinGold
                            )
                        )
                    }
                }

                // Screen Orientation Card (#31)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ScreenRotation,
                                contentDescription = "Screen Orientation",
                                tint = NeonCyan
                            )
                            Text(
                                text = "Screen Orientation",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ScreenOrientationMode.entries.forEach { mode ->
                                val selected = orientationMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetOrientationMode(mode) },
                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("settings_orientation_${mode.name.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = NeonCyan,
                                        containerColor = GunmetalSurface,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SlateBorder,
                                        selectedBorderColor = NeonCyan
                                    )
                                )
                            }
                        }
                    }
                }

                // Ad Status & Restore Purchases Card
                val adStatus = localProfile.adStatusAt()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PURCHASES & ADS",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan
                        )
                        Text(
                            text = when (adStatus) {
                                AdSuppressionStatus.PermanentlyDisabled ->
                                    stringResource(R.string.ads_permanent_no_ads_status)
                                is AdSuppressionStatus.TemporarilySuspended ->
                                    stringResource(R.string.ads_suspended_status, AdSuppressionPolicy.formatRemainingCountdown(adStatus.remainingMs))
                                AdSuppressionStatus.AdsEnabled ->
                                    stringResource(R.string.ads_enabled_status)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = onRestorePurchases,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_restore_purchases_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Purchases", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        }
                    }
                }

                // Local and Cloud Sync (LACS) Card (#27, #28, #29)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, if (lacsEnabled) GemEmerald.copy(alpha = 0.45f) else SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = "Local and Cloud Sync",
                                tint = if (lacsEnabled) GemEmerald else TextSecondary
                            )
                            Column {
                                Text(
                                    text = "Local & Cloud Sync",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (lacsEnabled) {
                                        "On: Offline progress syncs automatically when back online."
                                    } else {
                                        "Off: Offline progress stays preserved locally when reconnecting."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = lacsEnabled,
                            onCheckedChange = onSetLacsEnabled,
                            modifier = Modifier.testTag("settings_lacs_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidBlack,
                                checkedTrackColor = GemEmerald,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = GunmetalElevated
                            )
                        )
                    }
                }

                // Cloud Save Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(
                        1.dp,
                        if (cloudState.enabled && cloudState.isSignedIn) {
                            GemEmerald.copy(alpha = 0.55f)
                        } else {
                            SlateBorder
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (cloudState.enabled && cloudState.isSignedIn) {
                                        Icons.Filled.CloudDone
                                    } else {
                                        Icons.Filled.CloudOff
                                    },
                                    contentDescription = stringResource(R.string.settings_cloud_title),
                                    tint = if (cloudState.enabled && cloudState.isSignedIn) {
                                        GemEmerald
                                    } else {
                                        TextSecondary
                                    }
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_cloud_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_cloud_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = cloudState.enabled,
                                enabled = !cloudState.isBusy,
                                onCheckedChange = { wantEnabled ->
                                    onSetCloudSaveEnabled(wantEnabled, context)
                                },
                                modifier = Modifier.testTag("cloud_save_toggle_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidBlack,
                                    checkedTrackColor = GemEmerald,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = GunmetalElevated
                                )
                            )
                        }

                        // Status Box
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GunmetalElevated)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (cloudState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = NeonCyan
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = if (cloudState.isSignedIn) NeonCyan else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        cloudState.isSignedIn -> cloudState.accountEmail
                                            ?: cloudState.accountDisplayName
                                            ?: "Google Account Linked"
                                        else -> "Not signed in to Google"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (cloudState.isSignedIn) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(cloudState.statusText)
                                        val ts = maxOf(cloudState.lastSyncEpochMs, cloudState.remoteUpdatedAtMs)
                                        if (ts > 0L) {
                                            append(" • ")
                                            append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts)))
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (!cloudState.lastError.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_error_banner"),
                                shape = RoundedCornerShape(10.dp),
                                color = DangerCrimson.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = cloudState.lastError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onRetryCloudError(context) },
                                            enabled = !cloudState.isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("cloud_error_retry_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = WarningAmber,
                                                contentColor = VoidBlack
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.error_retry).uppercase(),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onDismissCloudError,
                                            enabled = !cloudState.isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("cloud_error_dismiss_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, SlateBorder),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.error_dismiss).uppercase(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Conflict Resolution Card when both local & cloud have non-trivial progress
                        val conflict = cloudState.pendingConflictRecord
                        if (conflict != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = WarningAmber.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CLOUD SAVE FOUND ON THIS GOOGLE ACCOUNT",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WarningAmber
                                    )
                                    Text(
                                        text = "Choose which save to keep before auto-sync starts:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SaveCompareBox(
                                            title = "This Device",
                                            coins = localProfile.coins,
                                            gems = localProfile.gems,
                                            runs = localProfile.totalRuns,
                                            kills = localProfile.totalKills,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SaveCompareBox(
                                            title = conflict.metadata.deviceLabel.ifBlank { "Google Cloud" },
                                            coins = conflict.snapshot.coins,
                                            gems = conflict.snapshot.gems,
                                            runs = conflict.snapshot.totalRuns,
                                            kills = conflict.snapshot.totalKills,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onResolveConflictKeepLocal,
                                            enabled = !cloudState.isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("conflict_keep_local_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CoinGold,
                                                contentColor = VoidBlack
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Keep Local", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = onResolveConflictUseCloud,
                                            enabled = !cloudState.isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("conflict_use_cloud_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = NeonCyan,
                                                contentColor = VoidBlack
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Use Cloud", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        // Action Buttons
                        if (!cloudState.isSignedIn) {
                            Button(
                                onClick = { onSignInGoogle(context) },
                                enabled = !cloudState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("google_sign_in_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = VoidBlack
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_sign_in_google),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else if (conflict == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onUploadNow,
                                    enabled = !cloudState.isBusy && cloudState.enabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("cloud_upload_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GemEmerald,
                                        contentColor = VoidBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_upload_cloud),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRestoreCloud,
                                    enabled = !cloudState.isBusy && cloudState.enabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("cloud_restore_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDownload,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_restore_cloud),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonCyan
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onSignOutGoogle,
                                enabled = !cloudState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("cloud_sign_out_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_sign_out),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
                // Separate Clear Local & Clear Cloud Data Card (#26)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = "Data Management",
                                tint = DangerCrimson
                            )
                            Text(
                                text = "DATA MANAGEMENT",
                                style = MaterialTheme.typography.titleSmall,
                                color = DangerCrimson
                            )
                        }
                        Text(
                            text = "Clearing Local Data resets only this device. Clearing Cloud Data deletes only your online backup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showClearLocalConfirm = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_clear_local_data_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text("Clear Local", style = MaterialTheme.typography.labelMedium, color = DangerCrimson)
                            }
                            OutlinedButton(
                                onClick = { showClearCloudConfirm = true },
                                enabled = cloudState.isSignedIn && !cloudState.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_clear_cloud_data_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text("Clear Cloud", style = MaterialTheme.typography.labelMedium, color = WarningAmber)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearLocalConfirm) {
        AlertDialog(
            onDismissRequest = { showClearLocalConfirm = false },
            containerColor = GunmetalElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Clear Local Data?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "This resets all progress saved on this device only. Your cloud backup will not be removed.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearLocalConfirm = false
                        onClearLocalData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_clear_local_button")
                ) {
                    Text("CLEAR LOCAL", style = MaterialTheme.typography.labelMedium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLocalConfirm = false }) {
                    Text("CANCEL", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
        )
    }

    if (showClearCloudConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCloudConfirm = false },
            containerColor = GunmetalElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Clear Cloud Data?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "This deletes your saved backup in Google Cloud only. Data on this device stays untouched.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCloudConfirm = false
                        onClearCloudData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = VoidBlack),
                    modifier = Modifier.testTag("confirm_clear_cloud_button")
                ) {
                    Text("CLEAR CLOUD", style = MaterialTheme.typography.labelMedium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCloudConfirm = false }) {
                    Text("CANCEL", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
        )
    }
}

@Composable
private fun SaveCompareBox(
    title: String,
    coins: Int,
    gems: Int,
    runs: Int,
    kills: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GunmetalSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$coins Coins • $gems Gems",
            style = MaterialTheme.typography.bodySmall,
            color = CoinGold
        )
        Text(
            text = "$runs Runs • $kills Kills",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
