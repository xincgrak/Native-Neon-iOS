package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StaminaSky
import java.util.zip.CRC32

enum class RoomEditorTool(val label: String, val cellCols: Int, val cellRows: Int) {
    BLOCK_1X1("1x1 Block", 1, 1),
    WALL_2X1("2x1 Wall", 2, 1),
    PILLAR_1X2("1x2 Pillar", 1, 2),
    BUNKER_2X2("2x2 Bunker", 2, 2),
    PLAYER_SPAWN("Player Spawn", 1, 1),
    ENEMY_PORTAL("Enemy Portal", 1, 1),
    ERASER("Erase", 1, 1)
}

enum class RoomCreationMode(val label: String) {
    BASIC("Basic"),
    ADVANCED("Advanced Waves")
}

enum class RoomFloorPattern(val label: String) {
    TACTICAL_GRID("Tactical Grid"),
    SECTOR_HEX("Sector Circuit"),
    BUNKER_SLATES("Bunker Slates"),
    VOID_PULSE("Minimal Void")
}

enum class RoomThemePreset(val label: String, val color: Color) {
    CYBER_CYAN("Cyber Cyan", NeonCyan),
    PLASMA_VIOLET("Plasma Violet", PlasmaViolet),
    GENESIS_EMERALD("Genesis Emerald", GemEmerald),
    CRIMSON_SECTOR("Crimson Alert", DangerCrimson),
    AURIC_VAULT("Auric Vault", CoinGold),
    CRYO_SKY("Cryo Sky", StaminaSky)
}

data class GridCellPoint(
    val col: Int,
    val row: Int
)

data class RoomBlockItem(
    val col: Int,
    val row: Int,
    val cols: Int,
    val rows: Int
) {
    fun overlaps(otherCol: Int, otherRow: Int, otherCols: Int = 1, otherRows: Int = 1): Boolean {
        return col < otherCol + otherCols &&
            col + cols > otherCol &&
            row < otherRow + otherRows &&
            row + rows > otherRow
    }

    fun toArenaObstacle(cellSize: Float = RoomEditorConstants.CELL_SIZE): ArenaObstacle = ArenaObstacle(
        x = col * cellSize,
        y = row * cellSize,
        width = cols * cellSize,
        height = rows * cellSize
    )
}

data class AdvancedWaveConfig(
    val waveNumber: Int,
    val enemyCounts: Map<EnemyKind, Int> = emptyMap()
) {
    val totalEnemies: Int
        get() = enemyCounts.values.sum()
}

/**
 * Matches StageCatalog.ARENA_WIDTH (1200f) x StageCatalog.ARENA_HEIGHT (1600f) exactly (#4):
 * 12 cols * 100f = 1200f, 16 rows * 100f = 1600f (3:4 portrait aspect ratio).
 */
object RoomEditorConstants {
    const val GRID_COLS = 12
    const val GRID_ROWS = 16
    const val CELL_SIZE = 100f
    const val ARENA_WORLD_WIDTH = GRID_COLS * CELL_SIZE  // 1200f
    const val ARENA_WORLD_HEIGHT = GRID_ROWS * CELL_SIZE // 1600f
    const val MAX_ADVANCED_WAVES = 100
    const val NS_FILE_EXTENSION = ".ns"
    const val NS_FILE_MAGIC = "NSSTAGE1"
    const val MAX_NS_FILE_BYTES = 128 * 1024
}

enum class RoomTemplatePreset(val label: String) {
    OPEN_ARENA("Open Arena"),
    FOUR_CORNERS("Four Corners"),
    CROSSFIRE_HALL("Crossfire Hall"),
    CENTRAL_BUNKER("Central Citadel"),
    MAZE_LANES("Twin Corridors")
}

data class CustomRoomSpec(
    val id: String = "room_draft_1",
    val name: String = "Neon Arena 01",
    val themePreset: RoomThemePreset = RoomThemePreset.CYBER_CYAN,
    val floorPattern: RoomFloorPattern = RoomFloorPattern.TACTICAL_GRID,
    val playerSpawn: GridCellPoint = GridCellPoint(col = 6, row = 8),
    val blocks: List<RoomBlockItem> = defaultTemplateBlocks(RoomTemplatePreset.FOUR_CORNERS),
    val enemyPortals: List<GridCellPoint> = defaultPortals(RoomTemplatePreset.FOUR_CORNERS),
    val waveCount: Int = 4,
    val enemiesPerWave: Int = 9,
    val enemyHpScale: Float = 1.0f,
    val enemySpeedScale: Float = 1.0f,
    val enabledEnemies: Set<EnemyKind> = setOf(EnemyKind.SWARMER, EnemyKind.GRUNT, EnemyKind.RANGER),
    val mutators: Set<ChallengeMutator> = emptySet(),
    val isInfiniteWaves: Boolean = false,
    val creationMode: RoomCreationMode = RoomCreationMode.BASIC,
    val advancedWaveCount: Int = 5,
    val advancedWaves: List<AdvancedWaveConfig> = defaultAdvancedWaves(5),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val playerSpawnWorld: Pair<Float, Float>
        get() = Pair(
            (playerSpawn.col.coerceIn(0, RoomEditorConstants.GRID_COLS - 1) + 0.5f) * RoomEditorConstants.CELL_SIZE,
            (playerSpawn.row.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1) + 0.5f) * RoomEditorConstants.CELL_SIZE
        )

    val enemyPortalWorlds: List<Pair<Float, Float>>
        get() = enemyPortals.map { pt ->
            Pair(
                (pt.col.coerceIn(0, RoomEditorConstants.GRID_COLS - 1) + 0.5f) * RoomEditorConstants.CELL_SIZE,
                (pt.row.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1) + 0.5f) * RoomEditorConstants.CELL_SIZE
            )
        }

    fun sanitizedBlocks(): List<RoomBlockItem> = blocks.mapNotNull { b ->
        val c = b.col.coerceIn(0, RoomEditorConstants.GRID_COLS - 1)
        val r = b.row.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)
        val w = b.cols.coerceIn(1, RoomEditorConstants.GRID_COLS - c)
        val h = b.rows.coerceIn(1, RoomEditorConstants.GRID_ROWS - r)
        if (w > 0 && h > 0) RoomBlockItem(c, r, w, h) else null
    }

    fun effectiveAdvancedWaves(): List<AdvancedWaveConfig> {
        val clampedCount = advancedWaveCount.coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES)
        if (clampedCount == 0) return emptyList()
        val byNum = advancedWaves.associateBy { it.waveNumber }
        return (1..clampedCount).map { waveNum ->
            byNum[waveNum] ?: AdvancedWaveConfig(
                waveNumber = waveNum,
                enemyCounts = mapOf(EnemyKind.GRUNT to (2 + (waveNum % 5)))
            )
        }
    }

    fun toStageSpec(): StageSpec {
        val safeBlocks = sanitizedBlocks()
        val waves: List<WaveConfig>
        val waveLabel: String
        val coinReward: Int
        val gemReward: Int

        if (creationMode == RoomCreationMode.ADVANCED && !isInfiniteWaves) {
            val advWaves = effectiveAdvancedWaves()
            waves = advWaves.map { cfg ->
                val cleanedMap = cfg.enemyCounts
                    .filterValues { it > 0 }
                    .mapValues { (_, count) -> count.coerceIn(1, 50) }
                WaveConfig(
                    waveNumber = cfg.waveNumber,
                    spawns = cleanedMap,
                    spawnIntervalSec = (0.85f - cfg.waveNumber * 0.01f).coerceAtLeast(0.32f)
                )
            }
            val totalEnemyCount = waves.sumOf { it.spawns.values.sum() }
            val mutatorMult = 1f + mutators.sumOf { it.bonusMultiplier.toDouble() }.toFloat()
            coinReward = ((60 + waves.size * 22 + totalEnemyCount * 3) * enemyHpScale * mutatorMult).toInt().coerceAtMost(25_000)
            gemReward = (1 + waves.size / 4 + mutators.size).coerceIn(1, 150)
            waveLabel = "${advWaves.size} custom waves"
        } else {
            val activePool = (enabledEnemies.ifEmpty { setOf(EnemyKind.GRUNT) }).toList()
            val effectiveWaveCount = if (isInfiniteWaves) 1 else waveCount.coerceIn(1, 100)
            waves = (1..effectiveWaveCount).map { waveNum ->
                val count = (enemiesPerWave + (waveNum - 1) * 2).coerceIn(3, 35)
                val spawnMap = mutableMapOf<EnemyKind, Int>()
                if (!isInfiniteWaves && waveNum == effectiveWaveCount && EnemyKind.APEX_BOSS in activePool) {
                    spawnMap[EnemyKind.APEX_BOSS] = 1
                }
                if (!isInfiniteWaves && waveNum == effectiveWaveCount && EnemyKind.WHITE_HOLE in activePool) {
                    spawnMap[EnemyKind.WHITE_HOLE] = 1
                }
                val nonBoss = activePool.filter { it != EnemyKind.APEX_BOSS && it != EnemyKind.WHITE_HOLE }
                    .ifEmpty { listOf(EnemyKind.GRUNT) }
                for (i in 0 until count) {
                    val kind = nonBoss[(i + waveNum) % nonBoss.size]
                    spawnMap[kind] = (spawnMap[kind] ?: 0) + 1
                }
                WaveConfig(
                    waveNumber = waveNum,
                    spawns = spawnMap,
                    spawnIntervalSec = (0.85f - waveNum * 0.04f).coerceAtLeast(0.40f)
                )
            }
            val mutatorMult = 1f + mutators.sumOf { it.bonusMultiplier.toDouble() }.toFloat()
            coinReward = ((95 + waveCount * 35 + enemiesPerWave * 4) * enemyHpScale * mutatorMult).toInt().coerceAtMost(25_000)
            gemReward = (1 + waveCount / 3 + mutators.size).coerceIn(1, 150)
            waveLabel = if (isInfiniteWaves) "Endless" else "$effectiveWaveCount waves"
        }

        return StageSpec(
            id = -1,
            code = if (isInfiniteWaves) "ENDLESS" else "ROOM",
            chapter = "Room Builder",
            title = name.ifBlank { "Custom Room" },
            subtitle = "${safeBlocks.size} blocks • $waveLabel • ${"%.2f".format(enemyHpScale)}x HP",
            themeColor = themePreset.color,
            recommendedPower = 1,
            coinReward = coinReward,
            firstClearGemReward = gemReward,
            repeatGemReward = gemReward,
            enemyHpMultiplier = enemyHpScale,
            enemySpeedMultiplier = enemySpeedScale,
            obstacles = safeBlocks.map { it.toArenaObstacle() },
            waves = waves,
            isInfiniteWaves = isInfiniteWaves
        )
    }

    fun encode(): String {
        val safeName = name.replace("|", " ").replace("\n", " ").replace("\r", " ").trim().ifEmpty { "Custom Room" }
        val blocksText = sanitizedBlocks().joinToString(";") { "${it.col},${it.row},${it.cols},${it.rows}" }
        val portalsText = enemyPortals.joinToString(";") {
            "${it.col.coerceIn(0, RoomEditorConstants.GRID_COLS - 1)},${it.row.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)}"
        }
        val enemiesText = enabledEnemies.joinToString(",") { it.name }
        val mutatorsText = mutators.joinToString(",") { it.name }
        val advWavesText = advancedWaves.filter { it.waveNumber in 1..RoomEditorConstants.MAX_ADVANCED_WAVES && it.totalEnemies > 0 }
            .joinToString(";") { wave ->
                val counts = wave.enemyCounts.filterValues { it > 0 }.entries.joinToString(",") { "${it.key.name}:${it.value.coerceIn(0, 50)}" }
                "${wave.waveNumber}>$counts"
            }
        return listOf(
            "v2",
            id,
            safeName,
            themePreset.name,
            floorPattern.name,
            "${playerSpawn.col.coerceIn(0, RoomEditorConstants.GRID_COLS - 1)},${playerSpawn.row.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)}",
            blocksText,
            portalsText,
            waveCount.toString(),
            enemiesPerWave.toString(),
            enemyHpScale.toString(),
            enemySpeedScale.toString(),
            enemiesText,
            mutatorsText,
            updatedAtMs.toString(),
            isInfiniteWaves.toString(),
            creationMode.name,
            advancedWaveCount.coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES).toString(),
            advWavesText
        ).joinToString("|")
    }

    /** Exports the room as a checksum-protected .ns (Neon Stage) payload (#22). */
    fun encodeNsFile(): String {
        val body = encode()
        val crc = CRC32().apply { update(body.toByteArray(Charsets.UTF_8)) }.value
        val checksumHex = crc.toString(16).padStart(8, '0')
        return "${RoomEditorConstants.NS_FILE_MAGIC}|$checksumHex|$body"
    }

    companion object {
        fun defaultAdvancedWaves(waveCount: Int): List<AdvancedWaveConfig> =
            (1..waveCount.coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES)).map { waveNum ->
                AdvancedWaveConfig(
                    waveNumber = waveNum,
                    enemyCounts = buildMap {
                        put(EnemyKind.SWARMER, 2 + waveNum)
                        put(EnemyKind.GRUNT, 1 + (waveNum / 2))
                        if (waveNum >= 3) put(EnemyKind.RANGER, (waveNum / 2).coerceAtMost(8))
                        if (waveNum % 5 == 0) put(EnemyKind.APEX_BOSS, 1)
                    }
                )
            }

        fun defaultTemplateBlocks(preset: RoomTemplatePreset): List<RoomBlockItem> = when (preset) {
            RoomTemplatePreset.OPEN_ARENA -> emptyList()
            RoomTemplatePreset.FOUR_CORNERS -> listOf(
                RoomBlockItem(2, 3, 2, 1),
                RoomBlockItem(8, 3, 2, 1),
                RoomBlockItem(2, 12, 2, 1),
                RoomBlockItem(8, 12, 2, 1)
            )
            RoomTemplatePreset.CROSSFIRE_HALL -> listOf(
                RoomBlockItem(2, 4, 1, 2),
                RoomBlockItem(9, 4, 1, 2),
                RoomBlockItem(2, 10, 1, 2),
                RoomBlockItem(9, 10, 1, 2),
                RoomBlockItem(5, 3, 2, 1),
                RoomBlockItem(5, 12, 2, 1)
            )
            RoomTemplatePreset.CENTRAL_BUNKER -> listOf(
                RoomBlockItem(3, 5, 2, 1),
                RoomBlockItem(7, 5, 2, 1),
                RoomBlockItem(3, 10, 2, 1),
                RoomBlockItem(7, 10, 2, 1),
                RoomBlockItem(1, 7, 1, 2),
                RoomBlockItem(10, 7, 1, 2)
            )
            RoomTemplatePreset.MAZE_LANES -> listOf(
                RoomBlockItem(2, 2, 1, 2),
                RoomBlockItem(2, 6, 1, 2),
                RoomBlockItem(2, 11, 1, 2),
                RoomBlockItem(9, 2, 1, 2),
                RoomBlockItem(9, 6, 1, 2),
                RoomBlockItem(9, 11, 1, 2),
                RoomBlockItem(4, 4, 4, 1),
                RoomBlockItem(4, 11, 4, 1)
            )
        }

        fun defaultPortals(preset: RoomTemplatePreset): List<GridCellPoint> = when (preset) {
            RoomTemplatePreset.OPEN_ARENA -> listOf(
                GridCellPoint(1, 1),
                GridCellPoint(10, 1),
                GridCellPoint(1, 14),
                GridCellPoint(10, 14)
            )
            else -> listOf(
                GridCellPoint(1, 1),
                GridCellPoint(10, 1),
                GridCellPoint(10, 14),
                GridCellPoint(1, 14)
            )
        }

        fun fromTemplate(
            id: String,
            name: String,
            preset: RoomTemplatePreset
        ): CustomRoomSpec = CustomRoomSpec(
            id = id,
            name = name,
            playerSpawn = GridCellPoint(6, 8),
            blocks = defaultTemplateBlocks(preset),
            enemyPortals = defaultPortals(preset)
        )

        /** Validates and imports a .ns (Neon Stage) file with anti-tamper checksum and strict bounds clamping (#22, #37). */
        fun decodeNsFile(rawContent: String): CustomRoomSpec? {
            if (rawContent.length > RoomEditorConstants.MAX_NS_FILE_BYTES) return null
            val trimmed = rawContent.trim()
            val prefix = "${RoomEditorConstants.NS_FILE_MAGIC}|"
            if (!trimmed.startsWith(prefix)) return null
            val afterPrefix = trimmed.removePrefix(prefix)
            val sepIdx = afterPrefix.indexOf('|')
            if (sepIdx <= 0) return null
            val expectedHex = afterPrefix.substring(0, sepIdx).lowercase()
            val body = afterPrefix.substring(sepIdx + 1)
            val actualCrc = CRC32().apply { update(body.toByteArray(Charsets.UTF_8)) }.value
                .toString(16).padStart(8, '0')
            if (expectedHex != actualCrc) return null
            return decode(body)?.copy(
                id = "room_import_${System.currentTimeMillis()}",
                updatedAtMs = System.currentTimeMillis()
            )
        }

        fun decode(payload: String): CustomRoomSpec? {
            val parts = payload.split("|")
            if (parts.size < 14 || (parts[0] != "v1" && parts[0] != "v2")) return null
            return runCatching {
                val isLegacyV1 = parts[0] == "v1"
                val spawnParts = parts[5].split(",")
                val spawn = GridCellPoint(
                    col = spawnParts[0].toInt().coerceIn(0, RoomEditorConstants.GRID_COLS - 1),
                    row = spawnParts[1].toInt().coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)
                )
                val blocks = parts[6].split(";").filter { it.isNotBlank() }.take(80).mapNotNull { entry ->
                    val segs = entry.split(",")
                    if (segs.size == 4) {
                        val bCol = segs[0].toInt().coerceIn(0, RoomEditorConstants.GRID_COLS - 1)
                        val bRow = segs[1].toInt().coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)
                        val maxCols = (RoomEditorConstants.GRID_COLS - bCol).coerceIn(1, 4)
                        val maxRows = (RoomEditorConstants.GRID_ROWS - bRow).coerceIn(1, 4)
                        RoomBlockItem(
                            col = bCol,
                            row = bRow,
                            cols = segs[2].toInt().coerceIn(1, maxCols),
                            rows = segs[3].toInt().coerceIn(1, maxRows)
                        )
                    } else null
                }
                val portals = parts[7].split(";").filter { it.isNotBlank() }.take(16).mapNotNull { entry ->
                    val segs = entry.split(",")
                    if (segs.size == 2) {
                        GridCellPoint(
                            col = segs[0].toInt().coerceIn(0, RoomEditorConstants.GRID_COLS - 1),
                            row = segs[1].toInt().coerceIn(0, RoomEditorConstants.GRID_ROWS - 1)
                        )
                    } else null
                }
                val enemies = parts[12].split(",").filter { it.isNotBlank() }
                    .mapNotNull { name -> EnemyKind.entries.firstOrNull { it.name == name } }
                    .toSet()
                    .ifEmpty { setOf(EnemyKind.GRUNT) }
                val mutators = parts[13].split(",").filter { it.isNotBlank() }
                    .mapNotNull { name -> ChallengeMutator.entries.firstOrNull { it.name == name } }
                    .toSet()

                val rawHp = parts[10].toFloat().let { if (it.isFinite()) it else 1.0f }
                val rawSpd = parts[11].toFloat().let { if (it.isFinite()) it else 1.0f }

                val creationMode = if (!isLegacyV1) {
                    RoomCreationMode.entries.firstOrNull { it.name == parts.getOrNull(16) } ?: RoomCreationMode.BASIC
                } else RoomCreationMode.BASIC

                val advWaveCount = if (!isLegacyV1) {
                    parts.getOrNull(17)?.toIntOrNull()?.coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES) ?: 5
                } else 5

                val advWaves = if (!isLegacyV1 && !parts.getOrNull(18).isNullOrBlank()) {
                    parts[18].split(";").filter { it.isNotBlank() }.take(RoomEditorConstants.MAX_ADVANCED_WAVES).mapNotNull { wEntry ->
                        val splitWave = wEntry.split(">", limit = 2)
                        if (splitWave.size != 2) return@mapNotNull null
                        val waveNum = splitWave[0].toIntOrNull()?.coerceIn(1, RoomEditorConstants.MAX_ADVANCED_WAVES)
                            ?: return@mapNotNull null
                        val counts = splitWave[1].split(",").filter { it.isNotBlank() }.mapNotNull { pair ->
                            val kv = pair.split(":", limit = 2)
                            if (kv.size != 2) return@mapNotNull null
                            val kind = EnemyKind.entries.firstOrNull { it.name == kv[0] } ?: return@mapNotNull null
                            val cnt = kv[1].toIntOrNull()?.coerceIn(0, 50) ?: return@mapNotNull null
                            if (cnt > 0) kind to cnt else null
                        }.toMap()
                        AdvancedWaveConfig(waveNumber = waveNum, enemyCounts = counts)
                    }
                } else {
                    defaultAdvancedWaves(advWaveCount)
                }

                val safeName = parts[2].replace(Regex("[<>\"']"), "").trim().ifBlank { "Custom Room" }.take(40)

                CustomRoomSpec(
                    id = parts[1].ifBlank { "room_${System.currentTimeMillis()}" }.take(64),
                    name = safeName,
                    themePreset = RoomThemePreset.entries.firstOrNull { it.name == parts[3] } ?: RoomThemePreset.CYBER_CYAN,
                    floorPattern = RoomFloorPattern.entries.firstOrNull { it.name == parts[4] } ?: RoomFloorPattern.TACTICAL_GRID,
                    playerSpawn = spawn,
                    blocks = blocks,
                    enemyPortals = portals,
                    waveCount = parts[8].toInt().coerceIn(1, 100),
                    enemiesPerWave = parts[9].toInt().coerceIn(3, 35),
                    enemyHpScale = rawHp.coerceIn(0.5f, 3.0f),
                    enemySpeedScale = rawSpd.coerceIn(0.7f, 1.8f),
                    enabledEnemies = enemies,
                    mutators = mutators,
                    isInfiniteWaves = parts.getOrNull(15)?.toBooleanStrictOrNull() ?: false,
                    creationMode = creationMode,
                    advancedWaveCount = advWaveCount,
                    advancedWaves = advWaves,
                    updatedAtMs = parts.getOrNull(14)?.toLongOrNull() ?: System.currentTimeMillis()
                )
            }.getOrNull()
        }
    }
}
