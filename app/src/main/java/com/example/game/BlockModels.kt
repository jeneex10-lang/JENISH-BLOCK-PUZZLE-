package com.example.game

import androidx.compose.runtime.Immutable

const val BASE_GRID_SIZE = 8
const val MAX_GRID_SIZE = 16
const val MAX_LEVEL = 1000
const val TRAY_SIZE = 3
const val CLEAR_ANIMATION_MS = 280L
const val POPUP_DURATION_MS = 900L

@Immutable
data class CellPos(val row: Int, val col: Int)

/**
 * A single filled cell on the board.
 * [armor] == 1 is a normal glossy block (clears in 1 line clear).
 * [armor] >= 2 is an armored/stone-rimmed block that cracks down to normal on the first clear.
 */
@Immutable
data class BoardCell(
    val colorIndex: Int,
    val armor: Int = 1
) {
    val isArmored: Boolean get() = armor >= 2
}

@Immutable
data class BlockShape(
    val id: Int,
    val matrix: List<List<Int>>,
    val minLevel: Int = 1,
    val difficultyTier: Int = 1 // 1 = easy, 2 = medium, 3 = hard, 4 = extreme
) {
    val rows: Int get() = matrix.size
    val cols: Int get() = if (matrix.isNotEmpty()) matrix[0].size else 0
    val cellCount: Int get() = matrix.sumOf { row -> row.count { it == 1 } }
}

@Immutable
data class PuzzlePiece(
    val uid: Long,
    val shapeId: Int,
    val colorIndex: Int
) {
    val shape: BlockShape get() = BlockCatalog.shapeById(shapeId)
}

@Immutable
data class LevelConfig(
    val level: Int,
    val gridSize: Int,
    val targetLines: Int,
    val prefillRatio: Float,
    val armorRatio: Float,
    val dropIntervalMoves: Int?, // null = no random obstacle drop
    val dropCountPerTrigger: Int,
    val unlockedTier: Int,
    val hardShapeWeight: Float
)

@Immutable
data class PlacementPreview(
    val slotIndex: Int,
    val anchorRow: Int,
    val anchorCol: Int,
    val piece: PuzzlePiece,
    val willClearRows: Set<Int>,
    val willClearCols: Set<Int>
) {
    val hasClear: Boolean get() = willClearRows.isNotEmpty() || willClearCols.isNotEmpty()
}

@Immutable
data class ClearingCell(
    val id: Long,
    val row: Int,
    val col: Int,
    val colorIndex: Int,
    val crackedOnly: Boolean = false
)

@Immutable
data class FloatingPopup(
    val id: Long,
    val linesCleared: Int,
    val bonusPoints: Int,
    val coinsEarned: Int = 0,
    val isNewBest: Boolean = false
)

@Immutable
data class LevelUpBanner(
    val completedLevel: Int,
    val nextLevel: Int,
    val nextGridSize: Int,
    val gridExpanded: Boolean,
    val bonusPoints: Int,
    val coinsEarned: Int = 0,
    val unlockedThemeNames: List<String> = emptyList(),
    val unlockedNewShapes: Boolean,
    val introducedArmor: Boolean,
    val introducedDrops: Boolean,
    val dropInterval: Int?,
    val isVictory1000: Boolean
)

@Immutable
data class DragState(
    val slotIndex: Int,
    val piece: PuzzlePiece,
    val fingerX: Float,
    val fingerY: Float,
    val liftOffsetPx: Float,
    val preview: PlacementPreview? = null
)

@Immutable
data class SavedGameState(
    val level: Int,
    val gridSize: Int,
    val grid: List<List<BoardCell?>>,
    val tray: List<PuzzlePiece?>,
    val score: Int,
    val levelLinesCleared: Int,
    val movesWithoutClear: Int,
    val comboStreak: Int,
    val nextUid: Long
)

@Immutable
data class GameUiState(
    val level: Int = 1,
    val highestLevel: Int = 1,
    val gridSize: Int = BASE_GRID_SIZE,
    val targetLines: Int = 2,
    val levelLinesCleared: Int = 0,
    val movesWithoutClear: Int = 0,
    val dropIntervalMoves: Int? = null,
    val grid: List<List<BoardCell?>> = emptyGrid(BASE_GRID_SIZE),
    val tray: List<PuzzlePiece?> = listOf(null, null, null),
    val canPlaceInSlot: List<Boolean> = listOf(true, true, true),
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewBestThisGame: Boolean = false,
    val comboStreak: Int = 0,
    val hasPlacedAnyPiece: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val coins: Int = 0,
    val unlockedThemeIds: Set<String> = setOf(BlockThemes.DEFAULT_THEME_ID),
    val selectedThemeId: String = BlockThemes.DEFAULT_THEME_ID,
    val showThemeShop: Boolean = false,
    val themeUnlockFlashId: String? = null,
    val isGameOver: Boolean = false,
    val showGameOverModal: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val pendingLevelUp: LevelUpBanner? = null,
    val dragState: DragState? = null,
    val clearingCells: List<ClearingCell> = emptyList(),
    val droppedHazardCells: List<CellPos> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val clearBatchId: Long = 0L,
    val scoreBumpToken: Int = 0
) {
    val activeTheme: BlockThemeSpec get() = BlockThemes.byId(selectedThemeId)
}

fun emptyGrid(size: Int = BASE_GRID_SIZE): List<List<BoardCell?>> =
    List(size) { List(size) { null } }

/**
 * Progressive block shape catalog:
 * - All 25 classic shapes available from Level 1
 * - Harder & bigger exotic polyominoes unlocked randomly as level climbs toward 1000
 */
object BlockCatalog {
    const val COLOR_COUNT = 8

    val shapes: List<BlockShape> = listOf(
        // --- Tier 1 & 2: Classic 25 shapes (Level 1+) ---
        // 1x1
        BlockShape(0, listOf(listOf(1)), minLevel = 1, difficultyTier = 1),
        // 2-blocks
        BlockShape(1, listOf(listOf(1, 1)), minLevel = 1, difficultyTier = 1),
        BlockShape(2, listOf(listOf(1), listOf(1)), minLevel = 1, difficultyTier = 1),
        // 3-blocks
        BlockShape(3, listOf(listOf(1, 1, 1)), minLevel = 1, difficultyTier = 1),
        BlockShape(4, listOf(listOf(1), listOf(1), listOf(1)), minLevel = 1, difficultyTier = 1),
        // 4-blocks
        BlockShape(5, listOf(listOf(1, 1, 1, 1)), minLevel = 1, difficultyTier = 2),
        BlockShape(6, listOf(listOf(1), listOf(1), listOf(1), listOf(1)), minLevel = 1, difficultyTier = 2),
        // 5-blocks
        BlockShape(7, listOf(listOf(1, 1, 1, 1, 1)), minLevel = 1, difficultyTier = 3),
        BlockShape(8, listOf(listOf(1), listOf(1), listOf(1), listOf(1), listOf(1)), minLevel = 1, difficultyTier = 3),
        // Squares
        BlockShape(9, listOf(listOf(1, 1), listOf(1, 1)), minLevel = 1, difficultyTier = 1),
        BlockShape(10, listOf(listOf(1, 1, 1), listOf(1, 1, 1), listOf(1, 1, 1)), minLevel = 1, difficultyTier = 3),
        // Small 2x2 L corners
        BlockShape(11, listOf(listOf(1, 0), listOf(1, 1)), minLevel = 1, difficultyTier = 1),
        BlockShape(12, listOf(listOf(0, 1), listOf(1, 1)), minLevel = 1, difficultyTier = 1),
        BlockShape(13, listOf(listOf(1, 1), listOf(1, 0)), minLevel = 1, difficultyTier = 1),
        BlockShape(14, listOf(listOf(1, 1), listOf(0, 1)), minLevel = 1, difficultyTier = 1),
        // Large 3x3 L shapes
        BlockShape(15, listOf(listOf(1, 0, 0), listOf(1, 0, 0), listOf(1, 1, 1)), minLevel = 1, difficultyTier = 3),
        BlockShape(16, listOf(listOf(0, 0, 1), listOf(0, 0, 1), listOf(1, 1, 1)), minLevel = 1, difficultyTier = 3),
        BlockShape(17, listOf(listOf(1, 1, 1), listOf(1, 0, 0), listOf(1, 0, 0)), minLevel = 1, difficultyTier = 3),
        BlockShape(18, listOf(listOf(1, 1, 1), listOf(0, 0, 1), listOf(0, 0, 1)), minLevel = 1, difficultyTier = 3),
        // T shapes
        BlockShape(19, listOf(listOf(1, 1, 1), listOf(0, 1, 0)), minLevel = 1, difficultyTier = 2),
        BlockShape(20, listOf(listOf(0, 1, 0), listOf(1, 1, 1)), minLevel = 1, difficultyTier = 2),
        // Z / S shapes
        BlockShape(21, listOf(listOf(1, 1, 0), listOf(0, 1, 1)), minLevel = 1, difficultyTier = 2),
        BlockShape(22, listOf(listOf(0, 1, 1), listOf(1, 1, 0)), minLevel = 1, difficultyTier = 2),
        // Short 2x3 L shapes
        BlockShape(23, listOf(listOf(1, 1, 1), listOf(1, 0, 0)), minLevel = 1, difficultyTier = 2),
        BlockShape(24, listOf(listOf(1, 1, 1), listOf(0, 0, 1)), minLevel = 1, difficultyTier = 2),

        // --- Tier 3: Harder Exotic Shapes (Level 6+) ---
        // Plus cross (+)
        BlockShape(25, listOf(listOf(0, 1, 0), listOf(1, 1, 1), listOf(0, 1, 0)), minLevel = 6, difficultyTier = 3),
        // U shape
        BlockShape(26, listOf(listOf(1, 0, 1), listOf(1, 1, 1)), minLevel = 6, difficultyTier = 3),
        BlockShape(27, listOf(listOf(1, 1, 1), listOf(1, 0, 1)), minLevel = 6, difficultyTier = 3),
        // Diagonal 3-step
        BlockShape(28, listOf(listOf(1, 0, 0), listOf(0, 1, 0), listOf(0, 0, 1)), minLevel = 6, difficultyTier = 3),
        BlockShape(29, listOf(listOf(0, 0, 1), listOf(0, 1, 0), listOf(1, 0, 0)), minLevel = 6, difficultyTier = 3),
        // 2x3 & 3x2 blocks
        BlockShape(30, listOf(listOf(1, 1, 1), listOf(1, 1, 1)), minLevel = 6, difficultyTier = 3),
        BlockShape(31, listOf(listOf(1, 1), listOf(1, 1), listOf(1, 1)), minLevel = 6, difficultyTier = 3),

        // --- Tier 4: Extreme Marathon Shapes (Level 18+) ---
        // 6-cell straight bars
        BlockShape(32, listOf(listOf(1, 1, 1, 1, 1, 1)), minLevel = 18, difficultyTier = 4),
        BlockShape(33, listOf(listOf(1), listOf(1), listOf(1), listOf(1), listOf(1), listOf(1)), minLevel = 18, difficultyTier = 4),
        // Big T (3x3)
        BlockShape(34, listOf(listOf(1, 1, 1), listOf(0, 1, 0), listOf(0, 1, 0)), minLevel = 18, difficultyTier = 4),
        // Big W stair (3x3)
        BlockShape(35, listOf(listOf(1, 0, 0), listOf(1, 1, 0), listOf(0, 1, 1)), minLevel = 18, difficultyTier = 4),
        // Hollow 3x3 ring (8 cells — brutal!)
        BlockShape(36, listOf(listOf(1, 1, 1), listOf(1, 0, 1), listOf(1, 1, 1)), minLevel = 35, difficultyTier = 4),
        // Giant X (5 cells spanning 3x3)
        BlockShape(37, listOf(listOf(1, 0, 1), listOf(0, 1, 0), listOf(1, 0, 1)), minLevel = 35, difficultyTier = 4),
        // Giant 4x4 L-corner (7 cells)
        BlockShape(
            38,
            listOf(
                listOf(1, 0, 0, 0),
                listOf(1, 0, 0, 0),
                listOf(1, 0, 0, 0),
                listOf(1, 1, 1, 1)
            ),
            minLevel = 60,
            difficultyTier = 4
        ),
        // Massive 4x2 slab (8 cells)
        BlockShape(
            39,
            listOf(
                listOf(1, 1, 1, 1),
                listOf(1, 1, 1, 1)
            ),
            minLevel = 80,
            difficultyTier = 4
        )
    )

    fun shapeById(id: Int): BlockShape = shapes.getOrElse(id) { shapes.first() }
}
