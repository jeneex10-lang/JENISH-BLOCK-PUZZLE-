package com.example.game

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class UnlockType {
    FREE,
    LEVEL,
    COINS
}

@Immutable
data class BlockThemeSpec(
    val id: String,
    val nameResName: String,
    val displayName: String,
    val unlockType: UnlockType,
    val requiredLevel: Int = 1,
    val coinCost: Int = 0,
    val bgTop: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val boardFrameTop: Color,
    val boardFrameBottom: Color,
    val cellEmptyTop: Color,
    val cellEmptyBottom: Color,
    val accentColor: Color,
    val palette: List<Color>,
    val isNeonStyle: Boolean = false,
    val isMetallicStyle: Boolean = false
)

/**
 * 10 handcrafted unlockable block themes:
 * - 1 free starter theme (Classic)
 * - 4 themes unlocked by reaching target levels
 * - 5 themes unlocked by spending earned in-game coins
 */
object BlockThemes {
    const val DEFAULT_THEME_ID = "classic"

    val all: List<BlockThemeSpec> = listOf(
        // 1. Classic (FREE)
        BlockThemeSpec(
            id = "classic",
            nameResName = "theme_classic",
            displayName = "Classic",
            unlockType = UnlockType.FREE,
            bgTop = Color(0xFF1B2238),
            bgBottom = Color(0xFF0F1424),
            glowPrimary = Color(0x281982C4),
            glowSecondary = Color(0x1606D6A0),
            boardFrameTop = Color(0xFF283252),
            boardFrameBottom = Color(0xFF232C47),
            cellEmptyTop = Color(0xFF171E31),
            cellEmptyBottom = Color(0xFF1F2840),
            accentColor = Color(0xFF06D6A0),
            palette = listOf(
                Color(0xFFFF595E),
                Color(0xFFFFCA3A),
                Color(0xFF8AC926),
                Color(0xFF1982C4),
                Color(0xFF9B5DE5),
                Color(0xFFF15BB5),
                Color(0xFF00BBF9),
                Color(0xFFFF924C)
            )
        ),

        // 2. Ocean (COINS: 150)
        BlockThemeSpec(
            id = "ocean",
            nameResName = "theme_ocean",
            displayName = "Ocean",
            unlockType = UnlockType.COINS,
            coinCost = 150,
            bgTop = Color(0xFF0B3045),
            bgBottom = Color(0xFF061622),
            glowPrimary = Color(0x2B00D2D3),
            glowSecondary = Color(0x1A48DBFB),
            boardFrameTop = Color(0xFF113F58),
            boardFrameBottom = Color(0xFF0D2F44),
            cellEmptyTop = Color(0xFF092232),
            cellEmptyBottom = Color(0xFF0E2E42),
            accentColor = Color(0xFF00E5FF),
            palette = listOf(
                Color(0xFF00B4D8),
                Color(0xFF48CAE4),
                Color(0xFF0096C7),
                Color(0xFF2EC4B6),
                Color(0xFF72EFDD),
                Color(0xFFFF758F),
                Color(0xFF4361EE),
                Color(0xFF90E0EF)
            )
        ),

        // 3. Neon (LEVEL: 3)
        BlockThemeSpec(
            id = "neon",
            nameResName = "theme_neon",
            displayName = "Neon",
            unlockType = UnlockType.LEVEL,
            requiredLevel = 3,
            bgTop = Color(0xFF150A2B),
            bgBottom = Color(0xFF070412),
            glowPrimary = Color(0x33FF00A8),
            glowSecondary = Color(0x2800F5FF),
            boardFrameTop = Color(0xFF20103F),
            boardFrameBottom = Color(0xFF150A2D),
            cellEmptyTop = Color(0xFF0D071E),
            cellEmptyBottom = Color(0xFF160B2E),
            accentColor = Color(0xFF00F5FF),
            isNeonStyle = true,
            palette = listOf(
                Color(0xFFFF0080),
                Color(0xFF00F5FF),
                Color(0xFF39FF14),
                Color(0xFFBF00FF),
                Color(0xFFFFFF00),
                Color(0xFFFF5E00),
                Color(0xFF00BFFF),
                Color(0xFFFF2E93)
            )
        ),

        // 4. Forest (COINS: 350)
        BlockThemeSpec(
            id = "forest",
            nameResName = "theme_forest",
            displayName = "Forest",
            unlockType = UnlockType.COINS,
            coinCost = 350,
            bgTop = Color(0xFF112A22),
            bgBottom = Color(0xFF081410),
            glowPrimary = Color(0x2A52B788),
            glowSecondary = Color(0x18D8F3DC),
            boardFrameTop = Color(0xFF193C30),
            boardFrameBottom = Color(0xFF132E25),
            cellEmptyTop = Color(0xFF0C2019),
            cellEmptyBottom = Color(0xFF122C23),
            accentColor = Color(0xFF74C69D),
            palette = listOf(
                Color(0xFF52B788),
                Color(0xFF95D5B2),
                Color(0xFF2D6A4F),
                Color(0xFFE9C46A),
                Color(0xFFF4A261),
                Color(0xFF8AB17D),
                Color(0xFFB5E48C),
                Color(0xFF76C893)
            )
        ),

        // 5. Sunset (LEVEL: 8)
        BlockThemeSpec(
            id = "sunset",
            nameResName = "theme_sunset",
            displayName = "Sunset",
            unlockType = UnlockType.LEVEL,
            requiredLevel = 8,
            bgTop = Color(0xFF331B3B),
            bgBottom = Color(0xFF150C22),
            glowPrimary = Color(0x2EFF6B6B),
            glowSecondary = Color(0x22FFB703),
            boardFrameTop = Color(0xFF42224B),
            boardFrameBottom = Color(0xFF2F1838),
            cellEmptyTop = Color(0xFF211129),
            cellEmptyBottom = Color(0xFF2C1736),
            accentColor = Color(0xFFFF9F1C),
            palette = listOf(
                Color(0xFFFF595E),
                Color(0xFFFF9F1C),
                Color(0xFFFFD166),
                Color(0xFFEF476F),
                Color(0xFFB5179E),
                Color(0xFF7209B7),
                Color(0xFFFF7B54),
                Color(0xFFFFB4A2)
            )
        ),

        // 6. Black / Obsidian (COINS: 700)
        BlockThemeSpec(
            id = "black",
            nameResName = "theme_black",
            displayName = "Obsidian Black",
            unlockType = UnlockType.COINS,
            coinCost = 700,
            bgTop = Color(0xFF161618),
            bgBottom = Color(0xFF050506),
            glowPrimary = Color(0x20FFFFFF),
            glowSecondary = Color(0x18E63946),
            boardFrameTop = Color(0xFF222226),
            boardFrameBottom = Color(0xFF151518),
            cellEmptyTop = Color(0xFF0C0C0E),
            cellEmptyBottom = Color(0xFF131316),
            accentColor = Color(0xFFE5E7EB),
            isMetallicStyle = true,
            palette = listOf(
                Color(0xFF2B2D42),
                Color(0xFF4A4E69),
                Color(0xFF343A40),
                Color(0xFF6C757D),
                Color(0xFF1F2421),
                Color(0xFFD62828),
                Color(0xFFB0BEC5),
                Color(0xFF8D99AE)
            )
        ),

        // 7. Candy (LEVEL: 15)
        BlockThemeSpec(
            id = "candy",
            nameResName = "theme_candy",
            displayName = "Candy",
            unlockType = UnlockType.LEVEL,
            requiredLevel = 15,
            bgTop = Color(0xFF341E3E),
            bgBottom = Color(0xFF1B0F26),
            glowPrimary = Color(0x2CFF85C0),
            glowSecondary = Color(0x229BF6FF),
            boardFrameTop = Color(0xFF452A54),
            boardFrameBottom = Color(0xFF331E3E),
            cellEmptyTop = Color(0xFF241430),
            cellEmptyBottom = Color(0xFF2F1C3D),
            accentColor = Color(0xFFFF85C0),
            palette = listOf(
                Color(0xFFFFADAD),
                Color(0xFFFFD6A5),
                Color(0xFFFDFFB6),
                Color(0xFFCAFFBF),
                Color(0xFF9BF6FF),
                Color(0xFFA0C4FF),
                Color(0xFFBDB2FF),
                Color(0xFFFFC6FF)
            )
        ),

        // 8. Lava (COINS: 1200)
        BlockThemeSpec(
            id = "lava",
            nameResName = "theme_lava",
            displayName = "Lava",
            unlockType = UnlockType.COINS,
            coinCost = 1200,
            bgTop = Color(0xFF2E1210),
            bgBottom = Color(0xFF120706),
            glowPrimary = Color(0x32FF4500),
            glowSecondary = Color(0x20FFBA08),
            boardFrameTop = Color(0xFF3F1916),
            boardFrameBottom = Color(0xFF2A100E),
            cellEmptyTop = Color(0xFF1B0B09),
            cellEmptyBottom = Color(0xFF26100E),
            accentColor = Color(0xFFFF5400),
            isNeonStyle = true,
            palette = listOf(
                Color(0xFFD00000),
                Color(0xFFDC2F02),
                Color(0xFFE85D04),
                Color(0xFFF48C06),
                Color(0xFFFAA307),
                Color(0xFFFFBA08),
                Color(0xFF9D0208),
                Color(0xFFFF6D00)
            )
        ),

        // 9. Golden (LEVEL: 25)
        BlockThemeSpec(
            id = "golden",
            nameResName = "theme_golden",
            displayName = "Golden",
            unlockType = UnlockType.LEVEL,
            requiredLevel = 25,
            bgTop = Color(0xFF2C2311),
            bgBottom = Color(0xFF100C05),
            glowPrimary = Color(0x30FFD166),
            glowSecondary = Color(0x20F59E0B),
            boardFrameTop = Color(0xFF3C2F16),
            boardFrameBottom = Color(0xFF281F0E),
            cellEmptyTop = Color(0xFF1B150A),
            cellEmptyBottom = Color(0xFF241C0E),
            accentColor = Color(0xFFFFD700),
            isMetallicStyle = true,
            palette = listOf(
                Color(0xFFFFD700),
                Color(0xFFF5B700),
                Color(0xFFFFE066),
                Color(0xFFD4AF37),
                Color(0xFFE6BE8A),
                Color(0xFFC59B27),
                Color(0xFFFFB703),
                Color(0xFFFCF6BA)
            )
        ),

        // 10. Diamond (COINS: 2500)
        BlockThemeSpec(
            id = "diamond",
            nameResName = "theme_diamond",
            displayName = "Diamond",
            unlockType = UnlockType.COINS,
            coinCost = 2500,
            bgTop = Color(0xFF14213D),
            bgBottom = Color(0xFF070B18),
            glowPrimary = Color(0x3290E0EF),
            glowSecondary = Color(0x26C77DFF),
            boardFrameTop = Color(0xFF1E325C),
            boardFrameBottom = Color(0xFF142240),
            cellEmptyTop = Color(0xFF0D172B),
            cellEmptyBottom = Color(0xFF142240),
            accentColor = Color(0xFFB8F2FF),
            isMetallicStyle = true,
            isNeonStyle = true,
            palette = listOf(
                Color(0xFFB8F2FF),
                Color(0xFF80FFDB),
                Color(0xFF64DFDF),
                Color(0xFF72EFDD),
                Color(0xFFE0AAFF),
                Color(0xFFC77DFF),
                Color(0xFFE2ECF5),
                Color(0xFF48BFE3)
            )
        )
    )

    fun byId(id: String): BlockThemeSpec =
        all.firstOrNull { it.id == id } ?: all.first()

    fun isUnlocked(
        theme: BlockThemeSpec,
        unlockedIds: Set<String>,
        highestLevel: Int
    ): Boolean = when (theme.unlockType) {
        UnlockType.FREE -> true
        UnlockType.LEVEL -> highestLevel >= theme.requiredLevel || theme.id in unlockedIds
        UnlockType.COINS -> theme.id in unlockedIds
    }

    fun canAffordAnyLocked(
        unlockedIds: Set<String>,
        highestLevel: Int,
        coins: Int
    ): Boolean = all.any { theme ->
        theme.unlockType == UnlockType.COINS &&
            !isUnlocked(theme, unlockedIds, highestLevel) &&
            coins >= theme.coinCost
    }

    fun coinRewardForClear(linesCleared: Int): Int {
        if (linesCleared <= 0) return 0
        val comboBonus = when {
            linesCleared == 1 -> 0
            linesCleared == 2 -> 15
            linesCleared == 3 -> 35
            else -> 60
        }
        return linesCleared * 10 + comboBonus
    }

    fun coinRewardForLevelUp(completedLevel: Int): Int {
        return 50 + (completedLevel * 10).coerceAtMost(500)
    }
}
