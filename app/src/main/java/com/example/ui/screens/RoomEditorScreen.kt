package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.game.model.AdvancedWaveConfig
import com.example.game.model.ChallengeMutator
import com.example.game.model.CustomRoomSpec
import com.example.game.model.EnemyKind
import com.example.game.model.GridCellPoint
import com.example.game.model.RoomBlockItem
import com.example.game.model.RoomCreationMode
import com.example.game.model.RoomEditorConstants
import com.example.game.model.RoomEditorTool
import com.example.game.model.RoomFloorPattern
import com.example.game.model.RoomTemplatePreset
import com.example.game.model.RoomThemePreset
import com.example.lan.StageShareState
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
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomEditorScreen(
    initialRoom: CustomRoomSpec,
    stageShareState: StageShareState = StageShareState(),
    onStartLanShare: (CustomRoomSpec) -> Unit = {},
    onStopLanShare: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onSaveRoom: (CustomRoomSpec) -> Unit,
    onPlayRoom: (CustomRoomSpec) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var room by remember(initialRoom.id) { mutableStateOf(initialRoom) }
    var lastSavedRoom by remember(initialRoom.id) { mutableStateOf(initialRoom) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(RoomEditorTool.BLOCK_1X1) }
    var isScrollMode by remember(initialRoom.id) { mutableStateOf(false) }
    var selectedAdvWave by remember(initialRoom.id) { mutableIntStateOf(1) }
    val undoStack = remember(initialRoom.id) { mutableStateListOf<CustomRoomSpec>() }
    val hasUnsavedChanges = room != lastSavedRoom

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(room.encodeNsFile().toByteArray(StandardCharsets.UTF_8))
                } ?: error("Output stream unavailable")
            }.onSuccess {
                onShowMessage("Exported \"${room.name}.ns\" successfully!")
            }.onFailure {
                onShowMessage("Could not export stage file.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    if (bytes.size > RoomEditorConstants.MAX_NS_FILE_BYTES) {
                        error("Stage file is too large.")
                    }
                    String(bytes, StandardCharsets.UTF_8)
                } ?: error("Input stream unavailable")
            }.onSuccess { raw ->
                val imported = CustomRoomSpec.decodeNsFile(raw)
                if (imported != null) {
                    room = imported
                    selectedAdvWave = 1
                    onShowMessage("Imported \"${imported.name}\" (.ns)!")
                } else {
                    onShowMessage("Invalid or corrupted .ns stage file.")
                }
            }.onFailure {
                onShowMessage("Could not read stage file.")
            }
        }
    }

    val attemptExit = {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onStopLanShare()
            onExit()
        }
    }

    BackHandler { attemptExit() }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val currentRoomState by rememberUpdatedState(room)
    val currentToolState by rememberUpdatedState(activeTool)
    val currentScrollMode by rememberUpdatedState(isScrollMode)

    val applyRoomEdit: (CustomRoomSpec) -> Unit = { updated ->
        if (updated != currentRoomState) {
            undoStack.add(currentRoomState)
            if (undoStack.size > 24) undoStack.removeAt(0)
            room = updated
        }
    }

    val applyCellAction: (Int, Int) -> Unit = { rawCol, rawRow ->
        if (!currentScrollMode) {
            val col = rawCol.coerceIn(0, RoomEditorConstants.GRID_COLS - 1)
            val row = rawRow.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)
            val cur = currentRoomState
            when (val tool = currentToolState) {
                RoomEditorTool.PLAYER_SPAWN -> {
                    val filteredBlocks = cur.blocks.filterNot { it.overlaps(col, row) }
                    val filteredPortals = cur.enemyPortals.filterNot { it.col == col && it.row == row }
                    applyRoomEdit(
                        cur.copy(
                            playerSpawn = GridCellPoint(col, row),
                            blocks = filteredBlocks,
                            enemyPortals = filteredPortals
                        )
                    )
                }
                RoomEditorTool.ENEMY_PORTAL -> {
                    if (cur.playerSpawn.col != col || cur.playerSpawn.row != row) {
                        val existing = cur.enemyPortals.any { it.col == col && it.row == row }
                        val nextPortals = if (existing) {
                            cur.enemyPortals.filterNot { it.col == col && it.row == row }
                        } else {
                            (cur.enemyPortals + GridCellPoint(col, row)).takeLast(12)
                        }
                        val filteredBlocks = cur.blocks.filterNot { it.overlaps(col, row) }
                        applyRoomEdit(cur.copy(enemyPortals = nextPortals, blocks = filteredBlocks))
                    }
                }
                RoomEditorTool.ERASER -> {
                    val nextBlocks = cur.blocks.filterNot { it.overlaps(col, row) }
                    val nextPortals = cur.enemyPortals.filterNot { it.col == col && it.row == row }
                    applyRoomEdit(cur.copy(blocks = nextBlocks, enemyPortals = nextPortals))
                }
                RoomEditorTool.BLOCK_1X1,
                RoomEditorTool.WALL_2X1,
                RoomEditorTool.PILLAR_1X2,
                RoomEditorTool.BUNKER_2X2 -> {
                    val clampedCol = col.coerceAtMost(RoomEditorConstants.GRID_COLS - tool.cellCols)
                    val clampedRow = row.coerceAtMost(RoomEditorConstants.GRID_ROWS - tool.cellRows)
                    val candidate = RoomBlockItem(clampedCol, clampedRow, tool.cellCols, tool.cellRows)
                    if (!candidate.overlaps(cur.playerSpawn.col, cur.playerSpawn.row)) {
                        val alreadyIdentical = cur.blocks.any { it == candidate }
                        if (!alreadyIdentical) {
                            val cleared = cur.blocks.filterNot {
                                it.overlaps(candidate.col, candidate.row, candidate.cols, candidate.rows)
                            }
                            val clearedPortals = cur.enemyPortals.filterNot {
                                candidate.overlaps(it.col, it.row)
                            }
                            applyRoomEdit(
                                cur.copy(
                                    blocks = cleared + candidate,
                                    enemyPortals = clearedPortals
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    val updateWaveEnemyCount: (Int, EnemyKind, Int) -> Unit = { waveNum, kind, delta ->
        val safeCount = room.advancedWaveCount.coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES)
        val existingList = room.effectiveAdvancedWaves().toMutableList()
        val idx = existingList.indexOfFirst { it.waveNumber == waveNum }
        if (idx >= 0) {
            val wave = existingList[idx]
            val currentVal = wave.enemyCounts[kind] ?: 0
            val nextVal = (currentVal + delta).coerceIn(0, 50)
            val nextMap = wave.enemyCounts.toMutableMap()
            if (nextVal == 0) nextMap.remove(kind) else nextMap[kind] = nextVal
            existingList[idx] = wave.copy(enemyCounts = nextMap)
            room = room.copy(advancedWaveCount = safeCount, advancedWaves = existingList)
        } else if (delta > 0 && waveNum in 1..safeCount) {
            existingList.add(AdvancedWaveConfig(waveNum, mapOf(kind to delta.coerceIn(1, 50))))
            room = room.copy(advancedWaveCount = safeCount, advancedWaves = existingList)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 920.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = GunmetalSurface, border = BorderStroke(1.dp, SlateBorder)) {
                    IconButton(onClick = attemptExit, modifier = Modifier.size(48.dp).testTag("room_editor_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                }
                Column {
                    Text("ROOM BUILDER", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Arena 12×16 (1200×1600) • ${if (isScrollMode) "Scroll Locked" else "Tap/Drag Edit"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isScrollMode) NeonCyan else GemEmerald
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        lastSavedRoom = room
                        onSaveRoom(room)
                    },
                    modifier = Modifier.testTag("room_editor_save"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SAVE", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                }

                Button(
                    onClick = {
                        lastSavedRoom = room
                        onPlayRoom(room)
                    },
                    modifier = Modifier.testTag("room_editor_play"),
                    colors = ButtonDefaults.buttonColors(containerColor = room.themePreset.color, contentColor = VoidBlack),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PLAY", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Room Name + Undo/Clear
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = room.name,
                        onValueChange = { room = room.copy(name = it.take(28)) },
                        label = { Text("Room Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("room_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = room.themePreset.color,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = room.themePreset.color,
                            unfocusedLabelColor = TextSecondary
                        )
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = GunmetalSurface, border = BorderStroke(1.dp, SlateBorder)) {
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    room = undoStack.removeAt(undoStack.lastIndex)
                                }
                            },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.size(48.dp).testTag("room_editor_undo")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (undoStack.isNotEmpty()) TextPrimary else SlateBorder)
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = GunmetalSurface, border = BorderStroke(1.dp, SlateBorder)) {
                        IconButton(
                            onClick = { applyRoomEdit(room.copy(blocks = emptyList(), enemyPortals = emptyList())) },
                            modifier = Modifier.size(48.dp).testTag("room_editor_clear")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear Room", tint = DangerCrimson)
                        }
                    }
                }
            }

            // Export .ns / Import .ns / LAN Browser Stage Share (#22, #23)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val fileName = room.name
                                .lowercase()
                                .replace(Regex("[^a-z0-9_-]"), "_")
                                .trim('_')
                                .ifBlank { "neon_stage" }
                            exportLauncher.launch("$fileName.ns")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_export_ns_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GemEmerald.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null, tint = GemEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("EXPORT .NS", style = MaterialTheme.typography.labelSmall, color = GemEmerald)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_import_ns_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("IMPORT .NS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            onStartLanShare(room)
                            showShareDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_share_lan_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = PlasmaViolet, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("LAN SHARE", style = MaterialTheme.typography.labelSmall, color = PlasmaViolet)
                    }
                }
            }

            // Explicit Mode Switcher: Draw Blocks vs Scroll / View + Quick Scroll Button
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, if (isScrollMode) NeonCyan.copy(alpha = 0.7f) else SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isScrollMode = false },
                            modifier = Modifier.weight(1f).testTag("room_mode_draw"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isScrollMode) room.themePreset.color else GunmetalDark,
                                contentColor = if (!isScrollMode) VoidBlack else TextSecondary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("DRAW ROOM", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = { isScrollMode = !isScrollMode },
                            modifier = Modifier.weight(1f).testTag("room_mode_scroll"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isScrollMode) NeonCyan else GunmetalDark,
                                contentColor = if (isScrollMode) VoidBlack else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (isScrollMode) Icons.Filled.Visibility else Icons.Filled.OpenWith,
                                contentDescription = "Scroll or View Room",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isScrollMode) "SCROLL ON" else "SCROLL / VIEW", style = MaterialTheme.typography.labelMedium)
                        }

                        Surface(shape = RoundedCornerShape(10.dp), color = GunmetalDark, border = BorderStroke(1.dp, SlateBorder)) {
                            IconButton(
                                onClick = { coroutineScope.launch { listState.animateScrollToItem(5) } },
                                modifier = Modifier.size(48.dp).testTag("room_scroll_down_button")
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Scroll Down", tint = NeonCyan)
                            }
                        }
                    }
                }
            }

            // Interactive 12x16 Room Blueprint Canvas (matches gameplay 1200x1600 exact 3:4 aspect ratio #4)
            item {
                val accent = room.themePreset.color
                val editGestureModifier = if (isScrollMode) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(isScrollMode) {
                            detectTapGestures { offset ->
                                val col = ((offset.x / size.width) * RoomEditorConstants.GRID_COLS).toInt()
                                val row = ((offset.y / size.height) * RoomEditorConstants.GRID_ROWS).toInt()
                                applyCellAction(col, row)
                            }
                        }
                        .pointerInput(isScrollMode) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val col = ((change.position.x / size.width) * RoomEditorConstants.GRID_COLS).toInt()
                                val row = ((change.position.y / size.height) * RoomEditorConstants.GRID_ROWS).toInt()
                                applyCellAction(col, row)
                            }
                        }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalDark,
                    border = BorderStroke(
                        if (isScrollMode) 1.dp else 1.5.dp,
                        if (isScrollMode) NeonCyan.copy(alpha = 0.55f) else accent.copy(alpha = 0.7f)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(12f / 16f)
                            .clip(RoundedCornerShape(16.dp))
                            .then(editGestureModifier)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / RoomEditorConstants.GRID_COLS
                            val cellH = size.height / RoomEditorConstants.GRID_ROWS

                            val gridAlpha = when (room.floorPattern) {
                                RoomFloorPattern.TACTICAL_GRID -> 0.24f
                                RoomFloorPattern.SECTOR_HEX -> 0.34f
                                RoomFloorPattern.BUNKER_SLATES -> 0.18f
                                RoomFloorPattern.VOID_PULSE -> 0.10f
                            }
                            for (c in 1 until RoomEditorConstants.GRID_COLS) {
                                drawLine(
                                    color = accent.copy(alpha = gridAlpha),
                                    start = Offset(c * cellW, 0f),
                                    end = Offset(c * cellW, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            for (r in 1 until RoomEditorConstants.GRID_ROWS) {
                                drawLine(
                                    color = accent.copy(alpha = gridAlpha),
                                    start = Offset(0f, r * cellH),
                                    end = Offset(size.width, r * cellH),
                                    strokeWidth = 1f
                                )
                            }

                            if (room.floorPattern == RoomFloorPattern.BUNKER_SLATES) {
                                for (r in 0 until RoomEditorConstants.GRID_ROWS step 2) {
                                    for (c in 0 until RoomEditorConstants.GRID_COLS step 2) {
                                        drawRect(
                                            color = accent.copy(alpha = 0.05f),
                                            topLeft = Offset(c * cellW, r * cellH),
                                            size = Size(cellW, cellH)
                                        )
                                    }
                                }
                            }

                            room.blocks.forEach { block ->
                                val bx = block.col * cellW + 2f
                                val by = block.row * cellH + 2f
                                val bw = block.cols * cellW - 4f
                                val bh = block.rows * cellH - 4f
                                drawRoundRect(
                                    color = GunmetalSurface,
                                    topLeft = Offset(bx, by),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.85f),
                                    topLeft = Offset(bx, by),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(8f, 8f),
                                    style = Stroke(width = 2.5f)
                                )
                            }

                            room.enemyPortals.forEach { pt ->
                                val cx = (pt.col + 0.5f) * cellW
                                val cy = (pt.row + 0.5f) * cellH
                                val r = minOf(cellW, cellH) * 0.34f
                                val diamond = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r, cy)
                                    lineTo(cx, cy + r)
                                    lineTo(cx - r, cy)
                                    close()
                                }
                                drawCircle(DangerCrimson.copy(alpha = 0.25f), r * 1.3f, Offset(cx, cy))
                                drawPath(diamond, DangerCrimson)
                            }

                            val px = (room.playerSpawn.col + 0.5f) * cellW
                            val py = (room.playerSpawn.row + 0.5f) * cellH
                            val pr = minOf(cellW, cellH) * 0.36f
                            drawCircle(NeonCyan.copy(alpha = 0.28f), pr * 1.4f, Offset(px, py))
                            drawCircle(NeonCyan, pr, Offset(px, py))
                            drawCircle(VoidBlack, pr * 0.42f, Offset(px, py))
                        }

                        if (isScrollMode) {
                            Surface(
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = VoidBlack.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                                    Text("SCROLL MODE — GRID LOCKED", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                        }
                    }
                }
            }

            // Brush Tool Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isScrollMode) {
                            "SCROLL / VIEW ACTIVE"
                        } else {
                            "ROOM BRUSHES (${room.blocks.size} Blocks • ${room.enemyPortals.size} Portals)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isScrollMode) NeonCyan else room.themePreset.color
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoomEditorTool.entries.toList(), key = { it.name }) { tool ->
                            val selected = !isScrollMode && activeTool == tool
                            val chipColor = when (tool) {
                                RoomEditorTool.PLAYER_SPAWN -> NeonCyan
                                RoomEditorTool.ENEMY_PORTAL -> DangerCrimson
                                RoomEditorTool.ERASER -> CoinGold
                                else -> room.themePreset.color
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    activeTool = tool
                                    isScrollMode = false
                                },
                                label = { Text(tool.label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag("room_tool_${tool.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor.copy(alpha = 0.22f),
                                    selectedLabelColor = chipColor,
                                    containerColor = GunmetalSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SlateBorder,
                                    selectedBorderColor = chipColor
                                )
                            )
                        }
                    }
                }
            }

            // Quick Room Templates & Room Theme / Floor
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("QUICK TEMPLATES & STYLE", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(RoomTemplatePreset.entries.toList(), key = { it.name }) { preset ->
                                OutlinedButton(
                                    onClick = {
                                        applyRoomEdit(
                                            room.copy(
                                                blocks = CustomRoomSpec.defaultTemplateBlocks(preset),
                                                enemyPortals = CustomRoomSpec.defaultPortals(preset),
                                                playerSpawn = GridCellPoint(6, 8)
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(preset.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Theme:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            RoomThemePreset.entries.forEach { preset ->
                                val selected = room.themePreset == preset
                                Surface(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable { room = room.copy(themePreset = preset) },
                                    shape = CircleShape,
                                    color = preset.color,
                                    border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) TextPrimary else VoidBlack)
                                ) {}
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            RoomFloorPattern.entries.forEach { pat ->
                                val selected = room.floorPattern == pat
                                FilterChip(
                                    selected = selected,
                                    onClick = { room = room.copy(floorPattern = pat) },
                                    label = { Text(pat.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = room.themePreset.color.copy(alpha = 0.22f),
                                        selectedLabelColor = room.themePreset.color,
                                        containerColor = GunmetalDark,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Waves & Enemy Design: Basic vs Advanced Waves (0-100 waves, per-wave per-enemy counts #6)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("WAVES & ENEMY DESIGN", style = MaterialTheme.typography.labelMedium, color = PlasmaViolet)

                        // Mode Toggle: Basic vs Advanced Waves
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GunmetalDark)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RoomCreationMode.entries.forEach { mode ->
                                val selected = room.creationMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            room = room.copy(
                                                creationMode = mode,
                                                isInfiniteWaves = if (mode == RoomCreationMode.ADVANCED) false else room.isInfiniteWaves
                                            )
                                        }
                                        .testTag("room_creation_mode_${mode.name.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlasmaViolet else GunmetalDark
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label.uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) TextPrimary else TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (room.creationMode == RoomCreationMode.BASIC) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = GunmetalDark,
                                border = BorderStroke(1.dp, if (room.isInfiniteWaves) NeonCyan.copy(alpha = 0.7f) else SlateBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "Infinite Wave Mode (∞)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (room.isInfiniteWaves) NeonCyan else TextPrimary
                                        )
                                        Text(
                                            text = if (room.isInfiniteWaves) "Endless survival waves" else "Fixed wave count (${room.waveCount} waves)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = room.isInfiniteWaves,
                                        onCheckedChange = { room = room.copy(isInfiniteWaves = it) },
                                        modifier = Modifier.testTag("room_infinite_waves_switch"),
                                        colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = NeonCyan)
                                    )
                                }
                            }

                            if (!room.isInfiniteWaves) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Waves: ${room.waveCount}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Enemies / Wave: ${room.enemiesPerWave}", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                }
                                Slider(
                                    value = room.waveCount.toFloat(),
                                    onValueChange = { room = room.copy(waveCount = it.roundToInt().coerceIn(1, 20)) },
                                    valueRange = 1f..20f,
                                    colors = SliderDefaults.colors(thumbColor = room.themePreset.color, activeTrackColor = room.themePreset.color)
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (room.isInfiniteWaves) "Start Enemies / Wave" else "Enemy Count / Wave", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${room.enemiesPerWave}", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            }
                            Slider(
                                value = room.enemiesPerWave.toFloat(),
                                onValueChange = { room = room.copy(enemiesPerWave = it.roundToInt().coerceIn(4, 22)) },
                                valueRange = 4f..22f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )

                            Text("Enemy Types", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EnemyKind.entries.forEach { kind ->
                                    val active = kind in room.enabledEnemies
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            val next = room.enabledEnemies.toMutableSet()
                                            if (active && next.size > 1) next.remove(kind) else next.add(kind)
                                            room = room.copy(enabledEnemies = next)
                                        },
                                        label = { Text(kind.displayName, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = kind.color.copy(alpha = 0.22f),
                                            selectedLabelColor = kind.color,
                                            containerColor = GunmetalDark,
                                            labelColor = TextSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = active,
                                            borderColor = SlateBorder,
                                            selectedBorderColor = kind.color
                                        )
                                    )
                                }
                            }
                        } else {
                            // ADVANCED WAVES MODE (0..100 waves, per-wave per-enemy counts #6)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Total Waves (0–100): ${room.advancedWaveCount}", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            val next = (room.advancedWaveCount - 1).coerceAtLeast(0)
                                            room = room.copy(advancedWaveCount = next)
                                            if (selectedAdvWave > next && next > 0) selectedAdvWave = next
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Fewer waves", tint = TextPrimary)
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = (room.advancedWaveCount + 1).coerceAtMost(RoomEditorConstants.MAX_ADVANCED_WAVES)
                                            room = room.copy(advancedWaveCount = next)
                                            if (selectedAdvWave == 0) selectedAdvWave = 1
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "More waves", tint = NeonCyan)
                                    }
                                }
                            }
                            Slider(
                                value = room.advancedWaveCount.toFloat(),
                                onValueChange = {
                                    val next = it.roundToInt().coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES)
                                    room = room.copy(advancedWaveCount = next)
                                    if (next > 0 && selectedAdvWave > next) selectedAdvWave = next
                                    if (next > 0 && selectedAdvWave < 1) selectedAdvWave = 1
                                },
                                valueRange = 0f..RoomEditorConstants.MAX_ADVANCED_WAVES.toFloat(),
                                modifier = Modifier.testTag("room_advanced_wave_count_slider"),
                                colors = SliderDefaults.colors(thumbColor = PlasmaViolet, activeTrackColor = PlasmaViolet)
                            )

                            if (room.advancedWaveCount == 0) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = GunmetalDark,
                                    border = BorderStroke(1.dp, GemEmerald.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "0 Waves: Instant clear sandbox room for exploring layouts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GemEmerald,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                val currentWaveIdx = selectedAdvWave.coerceIn(1, room.advancedWaveCount)
                                val activeWaveCfg = room.effectiveAdvancedWaves()
                                    .firstOrNull { it.waveNumber == currentWaveIdx }
                                    ?: AdvancedWaveConfig(currentWaveIdx)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GunmetalDark)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { selectedAdvWave = (currentWaveIdx - 1).coerceAtLeast(1) },
                                        enabled = currentWaveIdx > 1,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous Wave", tint = NeonCyan)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "WAVE $currentWaveIdx / ${room.advancedWaveCount}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonCyan
                                        )
                                        Text(
                                            text = "${activeWaveCfg.totalEnemies} enemies configured",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { selectedAdvWave = (currentWaveIdx + 1).coerceAtMost(room.advancedWaveCount) },
                                        enabled = currentWaveIdx < room.advancedWaveCount,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next Wave", tint = NeonCyan)
                                    }
                                }

                                EnemyKind.entries.forEach { kind ->
                                    val count = activeWaveCfg.enemyCounts[kind] ?: 0
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = GunmetalDark,
                                        border = BorderStroke(1.dp, if (count > 0) kind.color.copy(alpha = 0.55f) else SlateBorder.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = kind.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (count > 0) kind.color else TextSecondary
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconButton(
                                                    onClick = { updateWaveEnemyCount(currentWaveIdx, kind, -1) },
                                                    enabled = count > 0,
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease ${kind.displayName}", tint = TextPrimary)
                                                }
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (count > 0) TextPrimary else TextSecondary
                                                )
                                                IconButton(
                                                    onClick = { updateWaveEnemyCount(currentWaveIdx, kind, 1) },
                                                    enabled = count < 50,
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Add, contentDescription = "Increase ${kind.displayName}", tint = kind.color)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Enemy HP Scale", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${"%.2f".format(room.enemyHpScale)}x", style = MaterialTheme.typography.labelLarge, color = PlasmaViolet)
                        }
                        Slider(
                            value = room.enemyHpScale,
                            onValueChange = { room = room.copy(enemyHpScale = (it * 4f).roundToInt() / 4f) },
                            valueRange = 0.5f..2.5f,
                            steps = 7,
                            colors = SliderDefaults.colors(thumbColor = PlasmaViolet, activeTrackColor = PlasmaViolet)
                        )

                        Text("Room Mutators", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChallengeMutator.entries.forEach { mutator ->
                                val active = mutator in room.mutators
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        val next = room.mutators.toMutableSet()
                                        if (active) next.remove(mutator) else next.add(mutator)
                                        room = room.copy(mutators = next)
                                    },
                                    label = { Text(mutator.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlasmaViolet.copy(alpha = 0.25f),
                                        selectedLabelColor = TextPrimary,
                                        containerColor = GunmetalDark,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier.fillMaxWidth().testTag("room_scroll_up_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Scroll Up", tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SCROLL BACK TO BLUEPRINT", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                }
            }
        }

        if (showShareDialog) {
            AlertDialog(
                onDismissRequest = {
                    showShareDialog = false
                    onStopLanShare()
                },
                containerColor = GunmetalElevated,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                icon = { Icon(Icons.Filled.Wifi, contentDescription = null, tint = NeonCyan) },
                title = { Text("LAN Stage Sharing", style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (stageShareState.isRunning) {
                            Text(
                                text = "Open this link in any phone or computer browser on the same Wi-Fi network to download \"${room.name}.ns\":",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GunmetalDark,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stageShareState.shareUrl,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CoinGold
                                        )
                                        Text(
                                            text = "IP: ${stageShareState.hostIp} • Port: ${stageShareState.port}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(stageShareState.shareUrl))
                                            onShowMessage("Share URL copied!")
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy link", tint = NeonCyan)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stageShareState.error ?: "Starting LAN share server...",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (stageShareState.error != null) DangerCrimson else TextSecondary
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showShareDialog = false
                            onStopLanShare()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = TextPrimary)
                    ) {
                        Text("STOP SHARING", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }

        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                containerColor = GunmetalElevated,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = { Text("Save room changes?", style = MaterialTheme.typography.titleMedium) },
                text = { Text("You have unsaved edits in \"${room.name}\". Save before leaving?", style = MaterialTheme.typography.bodyMedium) },
                confirmButton = {
                    Button(
                        onClick = {
                            showDiscardDialog = false
                            lastSavedRoom = room
                            onSaveRoom(room)
                            onStopLanShare()
                            onExit()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)
                    ) {
                        Text("SAVE & EXIT", style = MaterialTheme.typography.labelMedium)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showDiscardDialog = false
                            onStopLanShare()
                            onExit()
                        }
                    ) {
                        Text("DISCARD", color = DangerCrimson, style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
    }
}
