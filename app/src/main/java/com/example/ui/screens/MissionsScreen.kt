package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameProfileSnapshot
import com.example.data.StageProgressEntity
import com.example.game.model.CustomRoomSpec
import com.example.game.model.CutsceneFilmSpec
import com.example.game.model.RoomCreationMode
import com.example.game.model.RoomEditorConstants
import com.example.game.model.StageCatalog
import com.example.game.model.StageSpec
import com.example.game.model.StoryFilmCatalog
import com.example.ui.components.CurrencyHeaderBar
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

private enum class MissionModeTab(val label: String) {
    STAGES("Stages"),
    ROOM_BUILDER("Room Builder")
}

@Composable
fun MissionsScreen(
    profile: GameProfileSnapshot,
    onLaunchStage: (StageSpec) -> Unit,
    onWatchFilm: (CutsceneFilmSpec) -> Unit,
    onCreateNewRoom: () -> Unit = {},
    onEditRoom: (CustomRoomSpec) -> Unit = {},
    onDuplicateRoom: (CustomRoomSpec) -> Unit = {},
    onDeleteRoom: (String) -> Unit = {},
    onPlayCustomRoom: (CustomRoomSpec) -> Unit = {},
    onOpenLanBrowser: () -> Unit = {},
    onHostCustomRoomLan: (CustomRoomSpec) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeMode by remember { mutableStateOf(MissionModeTab.STAGES) }
    var selectedActFilter by remember { mutableStateOf<String?>(null) }
    var roomPendingDelete by remember { mutableStateOf<CustomRoomSpec?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        CurrencyHeaderBar(
            title = "MISSIONS",
            subtitle = "${StageCatalog.stages.size} Story Stages • Room Builder",
            coins = profile.coins,
            gems = profile.gems
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(GunmetalSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MissionModeTab.entries.forEach { mode ->
                val selected = activeMode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { activeMode = mode }
                        .testTag("mission_tab_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) NeonCyan else GunmetalSurface
                ) {
                    Text(
                        text = if (mode == MissionModeTab.STAGES) "${StageCatalog.stages.size} Stages" else mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VoidBlack else TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (activeMode) {
            MissionModeTab.STAGES -> {
                val allChapters = remember { StageCatalog.stages.map { it.chapter }.distinct() }
                val grouped = remember(selectedActFilter) {
                    val base = StageCatalog.stages.groupBy { it.chapter }
                    if (selectedActFilter == null) base else base.filterKeys { it == selectedActFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                val selected = selectedActFilter == null
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedActFilter = null },
                                    label = { Text("ALL ${allChapters.size} ACTS", style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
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
                            items(allChapters, key = { it }) { chapter ->
                                val selected = selectedActFilter == chapter
                                val shortAct = chapter.substringBefore(" — ")
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedActFilter = if (selected) null else chapter },
                                    label = { Text(shortAct, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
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

                    grouped.forEach { (chapter, stages) ->
                        item(key = "header_$chapter") {
                            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)) {
                                Text(
                                    text = chapter.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                                Text(
                                    text = StageCatalog.chapterDescription(chapter),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        items(stages, key = { it.id }) { stage ->
                            val prog = profile.stageProgress[stage.id]
                                ?: StageProgressEntity(stageId = stage.id, unlocked = stage.id == 1)
                            val film = stage.introCutsceneId?.let { StoryFilmCatalog.filmById(it) }
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                StageCard(
                                    stage = stage,
                                    progress = prog,
                                    introFilm = film,
                                    onLaunch = { onLaunchStage(stage) },
                                    onWatchFilm = { if (film != null) onWatchFilm(film) }
                                )
                            }
                        }
                    }
                }
            }
            MissionModeTab.ROOM_BUILDER -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LanCoopAccessBanner(
                            isLanUnlocked = profile.isLanUnlocked,
                            completedStages = profile.completedStoryStagesCount,
                            requiredStages = GameProfileSnapshot.LAN_REQUIRED_STORY_STAGES,
                            onJoinLan = onOpenLanBrowser
                        )
                    }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = GunmetalSurface,
                            border = BorderStroke(1.dp, GemEmerald.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "FREE ROOM & LEVEL EDITOR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GemEmerald
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Design custom combat rooms (Basic or 0–100 wave Advanced mode), export/import .ns stage files, share over LAN, and host co-op matches.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onCreateNewRoom,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_new_room_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GemEmerald,
                                        contentColor = VoidBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("DESIGN NEW ROOM (FREE)", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    if (profile.customRooms.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = GunmetalDark,
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Text(
                                    text = "No custom rooms saved yet. Tap DESIGN NEW ROOM above to build your own arena!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(profile.customRooms, key = { it.id }) { customRoom ->
                            SavedCustomRoomCard(
                                room = customRoom,
                                isLanUnlocked = profile.isLanUnlocked,
                                onPlay = { onPlayCustomRoom(customRoom) },
                                onHostLan = { onHostCustomRoomLan(customRoom) },
                                onEdit = { onEditRoom(customRoom) },
                                onDuplicate = { onDuplicateRoom(customRoom) },
                                onDelete = { roomPendingDelete = customRoom }
                            )
                        }
                    }
                }
            }
        }
    }

    roomPendingDelete?.let { doomed ->
        AlertDialog(
            onDismissRequest = { roomPendingDelete = null },
            containerColor = GunmetalElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete custom room?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "Remove \"${doomed.name}\" permanently from this device?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roomPendingDelete = null
                        onDeleteRoom(doomed.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = TextPrimary)
                ) {
                    Text("DELETE", style = MaterialTheme.typography.labelMedium)
                }
            },
            dismissButton = {
                TextButton(onClick = { roomPendingDelete = null }) {
                    Text("CANCEL", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
        )
    }
}

@Composable
private fun LanCoopAccessBanner(
    isLanUnlocked: Boolean,
    completedStages: Int,
    requiredStages: Int,
    onJoinLan: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onJoinLan() }
            .testTag("lan_coop_access_banner"),
        shape = RoundedCornerShape(16.dp),
        color = if (isLanUnlocked) GunmetalSurface else GunmetalDark,
        border = BorderStroke(1.dp, if (isLanUnlocked) NeonCyan.copy(alpha = 0.55f) else SlateBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (isLanUnlocked) Icons.Filled.Wifi else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (isLanUnlocked) NeonCyan else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isLanUnlocked) "LAN MULTIPLAYER (MAX 4 PLAYERS)" else "LAN MULTIPLAYER LOCKED",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLanUnlocked) NeonCyan else TextMuted
                    )
                }
                Text(
                    text = if (isLanUnlocked) {
                        "Host or join Custom Rooms over Wi-Fi LAN with live chat and 3-digit ID verification."
                    } else {
                        stringResource(R.string.lan_locked_banner_desc, requiredStages, completedStages)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (isLanUnlocked) {
                Button(
                    onClick = onJoinLan,
                    modifier = Modifier.testTag("open_lan_browser_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("JOIN LAN", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                OutlinedButton(
                    onClick = onJoinLan,
                    modifier = Modifier.testTag("open_lan_browser_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = "LAN locked", tint = TextMuted, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("JOIN LAN", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun SavedCustomRoomCard(
    room: CustomRoomSpec,
    isLanUnlocked: Boolean,
    onPlay: () -> Unit,
    onHostLan: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = room.themePreset.color
    val wavesLabel = when {
        room.isInfiniteWaves -> "∞ Waves"
        room.creationMode == RoomCreationMode.ADVANCED -> "${room.advancedWaveCount} Adv Waves"
        else -> "${room.waveCount} Waves"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(width = 57.dp, height = 76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GunmetalDark)
                    ) {
                        val cw = size.width / RoomEditorConstants.GRID_COLS
                        val ch = size.height / RoomEditorConstants.GRID_ROWS
                        room.blocks.forEach { b ->
                            drawRoundRect(
                                color = accent.copy(alpha = 0.7f),
                                topLeft = Offset(b.col * cw, b.row * ch),
                                size = Size(b.cols * cw, b.rows * ch),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                        room.enemyPortals.forEach { p ->
                            drawCircle(DangerCrimson, 3f, Offset((p.col + 0.5f) * cw, (p.row + 0.5f) * ch))
                        }
                        drawCircle(
                            NeonCyan,
                            3.5f,
                            Offset((room.playerSpawn.col + 0.5f) * cw, (room.playerSpawn.row + 0.5f) * ch)
                        )
                        drawRect(accent.copy(alpha = 0.45f), style = Stroke(width = 2f))
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(room.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (room.isInfiniteWaves) {
                                Surface(shape = RoundedCornerShape(6.dp), color = PlasmaViolet.copy(alpha = 0.2f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Filled.AllInclusive, null, tint = PlasmaViolet, modifier = Modifier.size(12.dp))
                                        Text("ENDLESS", style = MaterialTheme.typography.labelSmall, color = PlasmaViolet)
                                    }
                                }
                            }
                        }
                        Text(
                            text = "${room.blocks.size} Blocks • $wavesLabel • ${"%.2f".format(room.enemyHpScale)}x HP",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${room.floorPattern.label} • ${room.creationMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GemEmerald
                        )
                    }
                }

                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_room_${room.id}")) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete Room", tint = DangerCrimson)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).testTag("edit_room_${room.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("EDIT", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onDuplicate,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate Room", tint = TextSecondary, modifier = Modifier.size(15.dp))
                }
                OutlinedButton(
                    onClick = onHostLan,
                    modifier = Modifier.weight(1f).testTag("host_lan_room_${room.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isLanUnlocked) NeonCyan.copy(alpha = 0.65f) else SlateBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isLanUnlocked) Icons.Filled.Wifi else Icons.Filled.Lock,
                        contentDescription = if (isLanUnlocked) "Host room on LAN" else "LAN locked",
                        tint = if (isLanUnlocked) NeonCyan else TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("LAN", style = MaterialTheme.typography.labelSmall, color = if (isLanUnlocked) NeonCyan else TextMuted)
                }
                Button(
                    onClick = onPlay,
                    modifier = Modifier.weight(1f).testTag("play_room_${room.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidBlack),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("PLAY", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun StageCard(
    stage: StageSpec,
    progress: StageProgressEntity,
    introFilm: CutsceneFilmSpec?,
    onLaunch: () -> Unit,
    onWatchFilm: () -> Unit
) {
    val unlocked = progress.unlocked
    val gemReward = if (progress.completed) stage.repeatGemReward else stage.firstClearGemReward

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (unlocked) GunmetalSurface else GunmetalDark,
        border = BorderStroke(
            1.dp,
            if (unlocked) stage.themeColor.copy(alpha = 0.45f) else SlateBorder.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = stage.themeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = stage.code,
                            style = MaterialTheme.typography.labelMedium,
                            color = stage.themeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = stage.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unlocked) TextPrimary else TextMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (s <= progress.bestStars) CoinGold else SlateBorder,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stage.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (unlocked) TextPrimary else TextMuted
            )
            if (stage.loreBriefing.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stage.loreBriefing,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (unlocked) TextSecondary else TextMuted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(15.dp))
                        Text("+${stage.coinReward}", style = MaterialTheme.typography.labelMedium, color = CoinGold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Diamond, null, tint = GemEmerald, modifier = Modifier.size(15.dp))
                        Text("+$gemReward", style = MaterialTheme.typography.labelMedium, color = GemEmerald)
                    }
                    Text("${stage.waves.size}W", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (introFilm != null && unlocked) {
                        OutlinedButton(
                            onClick = onWatchFilm,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Stage Dialog", tint = stage.themeColor, modifier = Modifier.size(16.dp))
                        }
                    }

                    Button(
                        onClick = onLaunch,
                        enabled = unlocked,
                        modifier = Modifier.testTag("launch_stage_${stage.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = stage.themeColor,
                            contentColor = VoidBlack,
                            disabledContainerColor = GunmetalElevated,
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (unlocked) "PLAY" else "LOCKED", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
