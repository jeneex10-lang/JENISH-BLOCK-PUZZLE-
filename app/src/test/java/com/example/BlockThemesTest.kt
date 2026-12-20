package com.example

import com.example.game.BlockThemes
import com.example.game.UnlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockThemesTest {

    @Test
    fun definesExactlyTenThemesWithBalancedUnlockMix() {
        assertEquals(10, BlockThemes.all.size)
        assertEquals(10, BlockThemes.all.map { it.id }.distinct().size)
        assertEquals(1, BlockThemes.all.count { it.unlockType == UnlockType.FREE })
        assertEquals(4, BlockThemes.all.count { it.unlockType == UnlockType.LEVEL })
        assertEquals(5, BlockThemes.all.count { it.unlockType == UnlockType.COINS })
        assertTrue(BlockThemes.all.all { it.palette.size == 8 })
    }

    @Test
    fun includesNeonGoldenAndBlackThemes() {
        val ids = BlockThemes.all.map { it.id }.toSet()
        assertTrue("neon" in ids)
        assertTrue("golden" in ids)
        assertTrue("black" in ids)
    }

    @Test
    fun levelUnlockAndCoinAffordabilityRulesWorkCorrectly() {
        val neon = BlockThemes.byId("neon")       // Level 3
        val golden = BlockThemes.byId("golden")   // Level 25
        val ocean = BlockThemes.byId("ocean")     // Coins 150

        assertTrue(BlockThemes.isUnlocked(BlockThemes.byId("classic"), emptySet(), highestLevel = 1))
        assertFalse(BlockThemes.isUnlocked(neon, emptySet(), highestLevel = 2))
        assertTrue(BlockThemes.isUnlocked(neon, emptySet(), highestLevel = 3))
        assertFalse(BlockThemes.isUnlocked(golden, emptySet(), highestLevel = 10))
        assertTrue(BlockThemes.isUnlocked(golden, emptySet(), highestLevel = 25))

        assertFalse(BlockThemes.isUnlocked(ocean, emptySet(), highestLevel = 100))
        assertTrue(BlockThemes.isUnlocked(ocean, setOf("ocean"), highestLevel = 1))

        assertFalse(BlockThemes.canAffordAnyLocked(emptySet(), highestLevel = 1, coins = 100))
        assertTrue(BlockThemes.canAffordAnyLocked(emptySet(), highestLevel = 1, coins = 150))
    }

    @Test
    fun coinRewardsScaleWithCombosAndLevels() {
        assertEquals(0, BlockThemes.coinRewardForClear(0))
        assertEquals(10, BlockThemes.coinRewardForClear(1))
        assertEquals(35, BlockThemes.coinRewardForClear(2))
        assertEquals(65, BlockThemes.coinRewardForClear(3))
        assertEquals(100, BlockThemes.coinRewardForClear(4))
        assertTrue(BlockThemes.coinRewardForLevelUp(10) > BlockThemes.coinRewardForLevelUp(1))
    }
}
