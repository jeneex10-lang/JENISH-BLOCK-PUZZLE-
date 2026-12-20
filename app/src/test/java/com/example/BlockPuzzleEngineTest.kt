package com.example

import com.example.game.BASE_GRID_SIZE
import com.example.game.BlockCatalog
import com.example.game.BlockPuzzleEngine
import com.example.game.BoardCell
import com.example.game.MAX_GRID_SIZE
import com.example.game.MAX_LEVEL
import com.example.game.PuzzlePiece
import com.example.game.emptyGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlockPuzzleEngineTest {

    @Test
    fun catalogHas40ProgressiveShapes() {
        assertEquals(40, BlockCatalog.shapes.size)
        assertEquals(8, BlockCatalog.COLOR_COUNT)
        assertTrue(BlockCatalog.shapes.count { it.minLevel == 1 } == 25)
    }

    @Test
    fun levelScalingGrowsBoardFrom8To16AndCapsAt1000() {
        val lv1 = BlockPuzzleEngine.buildLevelConfig(1)
        val lv10 = BlockPuzzleEngine.buildLevelConfig(10)
        val lv50 = BlockPuzzleEngine.buildLevelConfig(50)
        val lv500 = BlockPuzzleEngine.buildLevelConfig(500)
        val lv1000 = BlockPuzzleEngine.buildLevelConfig(1000)
        val lvOver = BlockPuzzleEngine.buildLevelConfig(2500)

        assertEquals(BASE_GRID_SIZE, lv1.gridSize)
        assertEquals(0f, lv1.prefillRatio)
        assertEquals(0f, lv1.armorRatio)
        assertNull(lv1.dropIntervalMoves)

        assertTrue(lv10.gridSize > lv1.gridSize)
        assertTrue(lv10.prefillRatio > 0f)
        assertTrue(lv50.armorRatio > 0f)
        assertNotNull(lv50.dropIntervalMoves)

        assertEquals(MAX_GRID_SIZE, lv1000.gridSize)
        assertEquals(MAX_LEVEL, lvOver.level)
        assertTrue(lv500.targetLines > lv50.targetLines)
        assertTrue(lv1000.targetLines >= lv500.targetLines)
        assertTrue(lv1000.prefillRatio >= 0.35f)
        assertTrue(lv1000.hardShapeWeight >= 0.90f)
    }

    @Test
    fun armoredBlockCracksOnFirstClearAndClearsOnSecond() {
        val grid = emptyGrid(8).map { it.toMutableList() }
        for (c in 0 until 7) {
            grid[0][c] = if (c == 3) BoardCell(colorIndex = 2, armor = 2) else BoardCell(colorIndex = 1, armor = 1)
        }

        val single = PuzzlePiece(uid = 1L, shapeId = 0, colorIndex = 4)
        var effectSeq = 1L
        val res1 = BlockPuzzleEngine.applyPlacement(grid, single, 0, 7) { effectSeq++ }
        assertNotNull(res1)
        assertEquals(1, res1!!.totalLinesCleared)
        // Normal cells vanished, armored cell cracked down to armor = 1
        assertNull(res1.newGrid[0][0])
        assertNotNull(res1.newGrid[0][3])
        assertEquals(1, res1.newGrid[0][3]!!.armor)
        assertTrue(res1.clearedCells.any { it.col == 3 && it.crackedOnly })

        // Now complete row 0 again and verify the cracked block vanishes completely
        val g2 = res1.newGrid.map { it.toMutableList() }
        for (c in 0 until 7) {
            if (g2[0][c] == null) g2[0][c] = BoardCell(colorIndex = 5, armor = 1)
        }
        val res2 = BlockPuzzleEngine.applyPlacement(g2, single, 0, 7) { effectSeq++ }
        assertNotNull(res2)
        assertNull(res2!!.newGrid[0][3])
    }

    @Test
    fun generatedHighLevelBoardNeverStartsWithCompleteLines() {
        val cfg = BlockPuzzleEngine.buildLevelConfig(500)
        val board = BlockPuzzleEngine.generateLevelBoard(cfg, Random(42))
        assertEquals(cfg.gridSize, board.size)
        val (fullRows, fullCols) = BlockPuzzleEngine.findFullRowsAndCols(board)
        assertTrue(fullRows.isEmpty())
        assertTrue(fullCols.isEmpty())
        val filled = board.sumOf { row -> row.count { it != null } }
        assertTrue("Expected obstacles on Lv 500 board", filled > 40)
    }

    @Test
    fun randomObstacleDropRespectsNonCompletionInvariant() {
        val cfg = BlockPuzzleEngine.buildLevelConfig(200)
        val empty = emptyGrid(cfg.gridSize)
        val (next, spawned) = BlockPuzzleEngine.spawnRandomObstacles(empty, cfg, count = 4, Random(7))
        assertEquals(4, spawned.size)
        val filled = next.sumOf { row -> row.count { it != null } }
        assertEquals(4, filled)
    }

    @Test
    fun comboRowPlusColAwardsQuadraticBonusAndDeduplicatesIntersection() {
        val grid = emptyGrid(8).map { it.toMutableList() }
        for (c in 0 until 7) grid[0][c] = BoardCell(1, 1)
        for (r in 1 until 8) grid[r][7] = BoardCell(3, 1)

        val piece = PuzzlePiece(uid = 1L, shapeId = 0, colorIndex = 4)
        var seq = 1L
        val result = BlockPuzzleEngine.applyPlacement(grid, piece, 0, 7) { seq++ }
        assertNotNull(result)
        assertEquals(2, result!!.totalLinesCleared)
        assertEquals(10, result.placementPoints)
        assertEquals(400, result.bonusPoints)
        assertEquals(15, result.clearedCells.size)
    }

    @Test
    fun detectsGameOverCorrectly() {
        val grid = List(8) { r ->
            List(8) { c ->
                if ((r + c) % 2 == 0) BoardCell(0, 1) else null
            }
        }
        val bigSquare = PuzzlePiece(uid = 1L, shapeId = 10, colorIndex = 1)
        val h2 = PuzzlePiece(uid = 2L, shapeId = 1, colorIndex = 2)
        val single = PuzzlePiece(uid = 3L, shapeId = 0, colorIndex = 3)

        assertTrue(BlockPuzzleEngine.isGameOver(grid, listOf(bigSquare, h2, null)))
        assertFalse(BlockPuzzleEngine.isGameOver(grid, listOf(bigSquare, single, null)))
    }

    @Test
    fun variableSizeGridAndArmorSerializationRoundTrip() {
        val grid = emptyGrid(16).map { it.toMutableList() }
        grid[0][0] = BoardCell(colorIndex = 7, armor = 1)
        grid[15][14] = BoardCell(colorIndex = 3, armor = 2)
        grid[7][8] = BoardCell(colorIndex = 0, armor = 2)

        val encoded = BlockPuzzleEngine.encodeGrid(grid)
        assertEquals(256, encoded.length)
        val decoded = BlockPuzzleEngine.decodeGrid(encoded, expectedSize = 16)
        assertEquals(grid, decoded)
        assertNull(BlockPuzzleEngine.decodeGrid(encoded, expectedSize = 8))

        val tray = listOf(
            PuzzlePiece(uid = 10L, shapeId = 39, colorIndex = 6),
            null,
            PuzzlePiece(uid = 12L, shapeId = 0, colorIndex = 2)
        )
        assertEquals(tray, BlockPuzzleEngine.decodeTray(BlockPuzzleEngine.encodeTray(tray)))
    }
}
