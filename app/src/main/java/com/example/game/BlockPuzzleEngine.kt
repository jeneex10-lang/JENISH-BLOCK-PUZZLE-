package com.example.game

import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

data class PlacementResult(
    val newGrid: List<List<BoardCell?>>,
    val placedBlocks: Int,
    val placementPoints: Int,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val clearedCells: List<ClearingCell>,
    val bonusPoints: Int
) {
    val totalLinesCleared: Int get() = clearedRows.size + clearedCols.size
    val totalPointsGained: Int get() = placementPoints + bonusPoints
}

object BlockPuzzleEngine {

    /**
     * Builds the progressive difficulty configuration for any level in 1..1000.
     * Board grows from 8x8 -> 16x16 while line targets, starting obstacles,
     * armored 2-hit blocks, harder random shapes, and random drop pressure all escalate.
     */
    fun buildLevelConfig(rawLevel: Int): LevelConfig {
        val level = rawLevel.coerceIn(1, MAX_LEVEL)

        val gridSize = when {
            level <= 4 -> 8
            level <= 12 -> 9
            level <= 28 -> 10
            level <= 55 -> 11
            level <= 105 -> 12
            level <= 190 -> 13
            level <= 340 -> 14
            level <= 600 -> 15
            else -> 16
        }

        // Steeply scaling target lines so higher levels become marathon endurance challenges
        val targetLines = when {
            level == 1 -> 2
            level == 2 -> 3
            level <= 5 -> level + 2
            else -> (4.0 + (level - 1).toDouble().pow(0.84) * 0.92).roundToInt().coerceAtLeast(6)
        }

        // Random pre-filled board obstacle density (0% on Lv 1-2, up to 38% near Lv 1000)
        val prefillRatio = when {
            level <= 2 -> 0f
            level <= 10 -> 0.04f + (level - 3) * 0.012f
            level <= 100 -> 0.124f + ((level - 10) / 90f) * 0.13f
            else -> (0.254f + ((level - 100) / 900f) * 0.13f).coerceAtMost(0.385f)
        }

        // Armored (2-hit) blocks appear from Lv 15+ and escalate up to ~55% of obstacles
        val armorRatio = when {
            level < 15 -> 0f
            level < 100 -> 0.12f + ((level - 15) / 85f) * 0.18f
            else -> (0.30f + ((level - 100) / 900f) * 0.25f).coerceAtMost(0.55f)
        }

        // Periodic random obstacle drop pressure starts at Lv 30+
        val dropIntervalMoves = when {
            level < 30 -> null
            level < 80 -> 7
            level < 180 -> 6
            level < 350 -> 5
            level < 600 -> 4
            else -> 3
        }

        val dropCountPerTrigger = when {
            level < 120 -> 1
            level < 400 -> 2
            level < 750 -> 3
            else -> 4
        }

        val unlockedTier = when {
            level < 6 -> 2
            level < 18 -> 3
            else -> 4
        }

        val hardShapeWeight = when {
            level <= 5 -> 0.18f
            level <= 25 -> 0.35f + ((level - 5) / 20f) * 0.20f
            level <= 150 -> 0.55f + ((level - 25) / 125f) * 0.25f
            else -> (0.80f + ((level - 150) / 850f) * 0.18f).coerceAtMost(0.98f)
        }

        return LevelConfig(
            level = level,
            gridSize = gridSize,
            targetLines = targetLines,
            prefillRatio = prefillRatio,
            armorRatio = armorRatio,
            dropIntervalMoves = dropIntervalMoves,
            dropCountPerTrigger = dropCountPerTrigger,
            unlockedTier = unlockedTier,
            hardShapeWeight = hardShapeWeight
        )
    }

    /**
     * Generates a random starting board with obstacles for the given level,
     * guaranteed to have NO already-complete rows or columns.
     */
    fun generateLevelBoard(config: LevelConfig, random: Random = Random.Default): List<List<BoardCell?>> {
        val size = config.gridSize
        val grid = MutableList(size) { MutableList<BoardCell?>(size) { null } }
        if (config.prefillRatio <= 0f) return grid.map { it.toList() }

        val targetFilled = ceil(size * size * config.prefillRatio).toInt()
            .coerceAtMost((size * size) / 2)

        val candidates = buildList {
            for (r in 0 until size) {
                for (c in 0 until size) add(CellPos(r, c))
            }
        }.shuffled(random)

        var placed = 0
        for (pos in candidates) {
            if (placed >= targetFilled) break
            // Never complete a row or column on spawn
            val rowCount = grid[pos.row].count { it != null }
            val colCount = (0 until size).count { grid[it][pos.col] != null }
            if (rowCount >= size - 1 || colCount >= size - 1) continue

            val colorIdx = random.nextInt(BlockCatalog.COLOR_COUNT)
            val isArmored = config.armorRatio > 0f && random.nextFloat() < config.armorRatio
            grid[pos.row][pos.col] = BoardCell(colorIndex = colorIdx, armor = if (isArmored) 2 else 1)
            placed++
        }

        return grid.map { it.toList() }
    }

    /**
     * Spawns [count] random obstacle blocks on empty cells (without auto-completing any line).
     */
    fun spawnRandomObstacles(
        grid: List<List<BoardCell?>>,
        config: LevelConfig,
        count: Int,
        random: Random = Random.Default
    ): Pair<List<List<BoardCell?>>, List<CellPos>> {
        val size = grid.size
        val mutable = grid.map { it.toMutableList() }
        val empties = buildList {
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (mutable[r][c] == null) add(CellPos(r, c))
                }
            }
        }.shuffled(random)

        val spawned = mutableListOf<CellPos>()
        for (pos in empties) {
            if (spawned.size >= count) break
            val rowCount = mutable[pos.row].count { it != null }
            val colCount = (0 until size).count { mutable[it][pos.col] != null }
            if (rowCount >= size - 1 || colCount >= size - 1) continue

            val colorIdx = random.nextInt(BlockCatalog.COLOR_COUNT)
            val isArmored = config.armorRatio > 0f && random.nextFloat() < (config.armorRatio * 0.85f)
            mutable[pos.row][pos.col] = BoardCell(colorIndex = colorIdx, armor = if (isArmored) 2 else 1)
            spawned.add(pos)
        }
        return mutable.map { it.toList() } to spawned
    }

    fun canPlace(
        grid: List<List<BoardCell?>>,
        shape: BlockShape,
        startRow: Int,
        startCol: Int
    ): Boolean {
        val size = grid.size
        for (r in 0 until shape.rows) {
            for (c in 0 until shape.cols) {
                if (shape.matrix[r][c] == 1) {
                    val nr = startRow + r
                    val nc = startCol + c
                    if (nr !in 0 until size || nc !in 0 until size) return false
                    if (grid[nr][nc] != null) return false
                }
            }
        }
        return true
    }

    fun canPieceFitAnywhere(grid: List<List<BoardCell?>>, shape: BlockShape): Boolean {
        val size = grid.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (canPlace(grid, shape, r, c)) return true
            }
        }
        return false
    }

    fun computeCanPlaceFlags(
        grid: List<List<BoardCell?>>,
        tray: List<PuzzlePiece?>
    ): List<Boolean> = tray.map { piece ->
        piece != null && canPieceFitAnywhere(grid, piece.shape)
    }

    fun isGameOver(grid: List<List<BoardCell?>>, tray: List<PuzzlePiece?>): Boolean {
        val remaining = tray.filterNotNull()
        if (remaining.isEmpty()) return false
        return remaining.none { canPieceFitAnywhere(grid, it.shape) }
    }

    fun findFullRowsAndCols(grid: List<List<BoardCell?>>): Pair<List<Int>, List<Int>> {
        val size = grid.size
        val fullRows = mutableListOf<Int>()
        val fullCols = mutableListOf<Int>()

        for (r in 0 until size) {
            if (grid[r].all { it != null }) fullRows.add(r)
        }
        for (c in 0 until size) {
            var full = true
            for (r in 0 until size) {
                if (grid[r][c] == null) {
                    full = false
                    break
                }
            }
            if (full) fullCols.add(c)
        }
        return fullRows to fullCols
    }

    fun computePreview(
        grid: List<List<BoardCell?>>,
        slotIndex: Int,
        piece: PuzzlePiece,
        anchorRow: Int,
        anchorCol: Int
    ): PlacementPreview? {
        if (!canPlace(grid, piece.shape, anchorRow, anchorCol)) return null

        val temp = grid.map { it.toMutableList() }
        val shape = piece.shape
        val cell = BoardCell(colorIndex = piece.colorIndex, armor = 1)
        for (r in 0 until shape.rows) {
            for (c in 0 until shape.cols) {
                if (shape.matrix[r][c] == 1) {
                    temp[anchorRow + r][anchorCol + c] = cell
                }
            }
        }
        val (fullRows, fullCols) = findFullRowsAndCols(temp)
        return PlacementPreview(
            slotIndex = slotIndex,
            anchorRow = anchorRow,
            anchorCol = anchorCol,
            piece = piece,
            willClearRows = fullRows.toSet(),
            willClearCols = fullCols.toSet()
        )
    }

    fun applyPlacement(
        grid: List<List<BoardCell?>>,
        piece: PuzzlePiece,
        startRow: Int,
        startCol: Int,
        nextEffectId: () -> Long
    ): PlacementResult? {
        val shape = piece.shape
        val size = grid.size
        if (!canPlace(grid, shape, startRow, startCol)) return null

        val mutable = grid.map { it.toMutableList() }
        var blocksPlaced = 0
        for (r in 0 until shape.rows) {
            for (c in 0 until shape.cols) {
                if (shape.matrix[r][c] == 1) {
                    mutable[startRow + r][startCol + c] = BoardCell(piece.colorIndex, armor = 1)
                    blocksPlaced++
                }
            }
        }

        val (fullRows, fullCols) = findFullRowsAndCols(mutable)
        val totalLines = fullRows.size + fullCols.size

        val toClearSet = linkedSetOf<CellPos>()
        fullRows.forEach { r ->
            for (c in 0 until size) toClearSet.add(CellPos(r, c))
        }
        fullCols.forEach { c ->
            for (r in 0 until size) toClearSet.add(CellPos(r, c))
        }

        val effects = mutableListOf<ClearingCell>()
        toClearSet.forEach { pos ->
            val current = mutable[pos.row][pos.col] ?: return@forEach
            if (current.isArmored) {
                // First line clear cracks armor down to a normal 1-hit block
                mutable[pos.row][pos.col] = current.copy(armor = 1)
                effects.add(
                    ClearingCell(
                        id = nextEffectId(),
                        row = pos.row,
                        col = pos.col,
                        colorIndex = current.colorIndex,
                        crackedOnly = true
                    )
                )
            } else {
                mutable[pos.row][pos.col] = null
                effects.add(
                    ClearingCell(
                        id = nextEffectId(),
                        row = pos.row,
                        col = pos.col,
                        colorIndex = current.colorIndex,
                        crackedOnly = false
                    )
                )
            }
        }

        val placementPoints = blocksPlaced * 10
        val bonusPoints = if (totalLines > 0) totalLines * 100 * totalLines else 0

        return PlacementResult(
            newGrid = mutable.map { it.toList() },
            placedBlocks = blocksPlaced,
            placementPoints = placementPoints,
            clearedRows = fullRows,
            clearedCols = fullCols,
            clearedCells = effects,
            bonusPoints = bonusPoints
        )
    }

    /**
     * Generates a random piece weighted toward larger, harder shapes as level increases.
     */
    fun randomPieceForLevel(
        uid: Long,
        level: Int,
        random: Random = Random.Default
    ): PuzzlePiece {
        val config = buildLevelConfig(level)
        val available = BlockCatalog.shapes.filter { it.minLevel <= level }
        val easyPool = available.filter { it.difficultyTier <= 2 }
        val hardPool = available.filter { it.difficultyTier >= 3 }

        val pickHard = hardPool.isNotEmpty() && random.nextFloat() < config.hardShapeWeight
        val chosenPool = if (pickHard) {
            // Bias slightly toward tier 4 on extreme levels (Lv 50+)
            val tier4 = hardPool.filter { it.difficultyTier == 4 }
            if (tier4.isNotEmpty() && level >= 50 && random.nextFloat() < ((level - 50) / 500f).coerceIn(0.25f, 0.72f)) {
                tier4
            } else {
                hardPool
            }
        } else {
            easyPool.ifEmpty { available }
        }

        val shape = chosenPool[random.nextInt(chosenPool.size)]
        val colorIndex = random.nextInt(BlockCatalog.COLOR_COUNT)
        return PuzzlePiece(uid = uid, shapeId = shape.id, colorIndex = colorIndex)
    }

    /**
     * Encodes variable-size board:
     * '.' = empty, '0'..'7' = normal block, 'A'..'H' = armored (2-hit) block.
     */
    fun encodeGrid(grid: List<List<BoardCell?>>): String {
        val size = grid.size
        val sb = StringBuilder(size * size)
        for (r in 0 until size) {
            for (c in 0 until size) {
                val cell = grid[r][c]
                when {
                    cell == null -> sb.append('.')
                    cell.isArmored -> sb.append(('A'.code + cell.colorIndex).toChar())
                    else -> sb.append(('0'.code + cell.colorIndex).toChar())
                }
            }
        }
        return sb.toString()
    }

    fun decodeGrid(encoded: String, expectedSize: Int): List<List<BoardCell?>>? {
        if (expectedSize !in BASE_GRID_SIZE..MAX_GRID_SIZE) return null
        if (encoded.length != expectedSize * expectedSize) return null
        val rows = mutableListOf<List<BoardCell?>>()
        for (r in 0 until expectedSize) {
            val row = mutableListOf<BoardCell?>()
            for (c in 0 until expectedSize) {
                val ch = encoded[r * expectedSize + c]
                when {
                    ch == '.' -> row.add(null)
                    ch in '0'..'7' -> row.add(BoardCell(colorIndex = ch - '0', armor = 1))
                    ch in 'A'..'H' -> row.add(BoardCell(colorIndex = ch - 'A', armor = 2))
                    else -> return null
                }
            }
            rows.add(row)
        }
        return rows
    }

    fun encodeTray(tray: List<PuzzlePiece?>): String {
        return tray.joinToString("|") { piece ->
            if (piece == null) "_" else "${piece.uid},${piece.shapeId},${piece.colorIndex}"
        }
    }

    fun decodeTray(encoded: String): List<PuzzlePiece?>? {
        if (encoded.isBlank()) return null
        val parts = encoded.split("|")
        if (parts.size != TRAY_SIZE) return null
        return parts.map { part ->
            if (part == "_") {
                null
            } else {
                val fields = part.split(",")
                if (fields.size != 3) return null
                val uid = fields[0].toLongOrNull() ?: return null
                val shapeId = fields[1].toIntOrNull()?.takeIf { it in BlockCatalog.shapes.indices } ?: return null
                val colorIdx = fields[2].toIntOrNull()?.takeIf { it in 0 until BlockCatalog.COLOR_COUNT } ?: return null
                PuzzlePiece(uid = uid, shapeId = shapeId, colorIndex = colorIdx)
            }
        }
    }
}
