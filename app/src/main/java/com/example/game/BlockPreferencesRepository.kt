package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.blockPuzzleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "block_puzzle_prefs"
)

data class PersistedData(
    val bestScore: Int = 0,
    val highestLevel: Int = 1,
    val coins: Int = 0,
    val unlockedThemeIds: Set<String> = setOf(BlockThemes.DEFAULT_THEME_ID),
    val selectedThemeId: String = BlockThemes.DEFAULT_THEME_ID,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val savedGame: SavedGameState? = null
)

class BlockPreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = intPreferencesKey("best_score")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val COINS = intPreferencesKey("coins")
        val UNLOCKED_THEMES = stringPreferencesKey("unlocked_themes")
        val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SAVED_LEVEL = intPreferencesKey("saved_level")
        val SAVED_GRID_SIZE = intPreferencesKey("saved_grid_size")
        val SAVED_GRID = stringPreferencesKey("saved_grid")
        val SAVED_TRAY = stringPreferencesKey("saved_tray")
        val SAVED_SCORE = intPreferencesKey("saved_score")
        val SAVED_LEVEL_LINES = intPreferencesKey("saved_level_lines")
        val SAVED_MOVES_NO_CLEAR = intPreferencesKey("saved_moves_no_clear")
        val SAVED_STREAK = intPreferencesKey("saved_streak")
        val SAVED_NEXT_UID = longPreferencesKey("saved_next_uid")
    }

    suspend fun loadAll(): PersistedData {
        val prefs = context.blockPuzzleDataStore.data.first()
        val bestScore = prefs[Keys.BEST_SCORE] ?: 0
        val highestLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, MAX_LEVEL)
        val coins = (prefs[Keys.COINS] ?: 0).coerceAtLeast(0)
        val rawUnlocked = prefs[Keys.UNLOCKED_THEMES]
        val parsedUnlocked = rawUnlocked
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
        val unlockedThemeIds = buildSet {
            add(BlockThemes.DEFAULT_THEME_ID)
            addAll(parsedUnlocked)
            BlockThemes.all.forEach { theme ->
                if (BlockThemes.isUnlocked(theme, parsedUnlocked, highestLevel)) {
                    add(theme.id)
                }
            }
        }
        val rawSelected = prefs[Keys.SELECTED_THEME_ID] ?: BlockThemes.DEFAULT_THEME_ID
        val selectedThemeId = if (rawSelected in unlockedThemeIds) rawSelected else BlockThemes.DEFAULT_THEME_ID
        val soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        val hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true

        val savedLevel = (prefs[Keys.SAVED_LEVEL] ?: 1).coerceIn(1, MAX_LEVEL)
        val savedGridSize = prefs[Keys.SAVED_GRID_SIZE] ?: BASE_GRID_SIZE
        val encodedGrid = prefs[Keys.SAVED_GRID]
        val encodedTray = prefs[Keys.SAVED_TRAY]

        val savedGame = if (!encodedGrid.isNullOrEmpty() && !encodedTray.isNullOrEmpty()) {
            val grid = BlockPuzzleEngine.decodeGrid(encodedGrid, savedGridSize)
            val tray = BlockPuzzleEngine.decodeTray(encodedTray)
            if (grid != null && tray != null && tray.any { it != null } && !BlockPuzzleEngine.isGameOver(grid, tray)) {
                SavedGameState(
                    level = savedLevel,
                    gridSize = savedGridSize,
                    grid = grid,
                    tray = tray,
                    score = prefs[Keys.SAVED_SCORE] ?: 0,
                    levelLinesCleared = prefs[Keys.SAVED_LEVEL_LINES] ?: 0,
                    movesWithoutClear = prefs[Keys.SAVED_MOVES_NO_CLEAR] ?: 0,
                    comboStreak = prefs[Keys.SAVED_STREAK] ?: 0,
                    nextUid = prefs[Keys.SAVED_NEXT_UID] ?: 1L
                )
            } else {
                null
            }
        } else {
            null
        }

        return PersistedData(
            bestScore = bestScore,
            highestLevel = highestLevel,
            coins = coins,
            unlockedThemeIds = unlockedThemeIds,
            selectedThemeId = selectedThemeId,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            savedGame = savedGame
        )
    }

    suspend fun saveCoins(coins: Int) {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs[Keys.COINS] = coins.coerceAtLeast(0)
        }
    }

    suspend fun saveUnlockedThemes(unlockedIds: Set<String>) {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs[Keys.UNLOCKED_THEMES] = unlockedIds.joinToString(",")
        }
    }

    suspend fun saveSelectedTheme(themeId: String) {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs[Keys.SELECTED_THEME_ID] = themeId
        }
    }

    suspend fun saveBestScore(bestScore: Int) {
        context.blockPuzzleDataStore.edit { prefs ->
            val current = prefs[Keys.BEST_SCORE] ?: 0
            if (bestScore > current) {
                prefs[Keys.BEST_SCORE] = bestScore
            }
        }
    }

    suspend fun saveHighestLevel(level: Int) {
        val clamped = level.coerceIn(1, MAX_LEVEL)
        context.blockPuzzleDataStore.edit { prefs ->
            val current = prefs[Keys.HIGHEST_LEVEL] ?: 1
            if (clamped > current) {
                prefs[Keys.HIGHEST_LEVEL] = clamped
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun saveGameState(state: SavedGameState) {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs[Keys.SAVED_LEVEL] = state.level
            prefs[Keys.SAVED_GRID_SIZE] = state.gridSize
            prefs[Keys.SAVED_GRID] = BlockPuzzleEngine.encodeGrid(state.grid)
            prefs[Keys.SAVED_TRAY] = BlockPuzzleEngine.encodeTray(state.tray)
            prefs[Keys.SAVED_SCORE] = state.score
            prefs[Keys.SAVED_LEVEL_LINES] = state.levelLinesCleared
            prefs[Keys.SAVED_MOVES_NO_CLEAR] = state.movesWithoutClear
            prefs[Keys.SAVED_STREAK] = state.comboStreak
            prefs[Keys.SAVED_NEXT_UID] = state.nextUid
        }
    }

    suspend fun clearSavedGame() {
        context.blockPuzzleDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_LEVEL)
            prefs.remove(Keys.SAVED_GRID_SIZE)
            prefs.remove(Keys.SAVED_GRID)
            prefs.remove(Keys.SAVED_TRAY)
            prefs.remove(Keys.SAVED_SCORE)
            prefs.remove(Keys.SAVED_LEVEL_LINES)
            prefs.remove(Keys.SAVED_MOVES_NO_CLEAR)
            prefs.remove(Keys.SAVED_STREAK)
            prefs.remove(Keys.SAVED_NEXT_UID)
        }
    }
}
