package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class HapticCue {
    PICKUP,
    SNAP,
    PLACE,
    LINE_CLEAR,
    HAZARD_DROP,
    LEVEL_UP,
    THEME_UNLOCK,
    GAME_OVER
}

class BlockPuzzleViewModel(
    private val repository: BlockPreferencesRepository,
    private val soundPlayer: SoundEffectsPlayer,
    private val random: Random = Random.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _hapticCue = MutableStateFlow<Pair<Long, HapticCue>?>(null)
    val hapticCue: StateFlow<Pair<Long, HapticCue>?> = _hapticCue.asStateFlow()

    private var nextUid = 1L
    private var nextEffectId = 1L
    private var hapticSeq = 0L

    init {
        val level1Config = BlockPuzzleEngine.buildLevelConfig(1)
        val initialGrid = BlockPuzzleEngine.generateLevelBoard(level1Config, random)
        val initialTray = generateTrayForLevel(1)
        _uiState.value = GameUiState(
            level = 1,
            highestLevel = 1,
            gridSize = level1Config.gridSize,
            targetLines = level1Config.targetLines,
            dropIntervalMoves = level1Config.dropIntervalMoves,
            grid = initialGrid,
            tray = initialTray,
            canPlaceInSlot = BlockPuzzleEngine.computeCanPlaceFlags(initialGrid, initialTray)
        )

        viewModelScope.launch {
            val persisted = repository.loadAll()
            val saved = persisted.savedGame
            if (saved != null) {
                nextUid = maxOf(nextUid, saved.nextUid)
                val cfg = BlockPuzzleEngine.buildLevelConfig(saved.level)
                _uiState.update { current ->
                    current.copy(
                        level = saved.level,
                        highestLevel = maxOf(persisted.highestLevel, saved.level),
                        gridSize = saved.gridSize,
                        targetLines = cfg.targetLines,
                        levelLinesCleared = saved.levelLinesCleared,
                        movesWithoutClear = saved.movesWithoutClear,
                        dropIntervalMoves = cfg.dropIntervalMoves,
                        grid = saved.grid,
                        tray = saved.tray,
                        canPlaceInSlot = BlockPuzzleEngine.computeCanPlaceFlags(saved.grid, saved.tray),
                        score = saved.score,
                        bestScore = maxOf(persisted.bestScore, saved.score),
                        coins = persisted.coins,
                        unlockedThemeIds = persisted.unlockedThemeIds,
                        selectedThemeId = persisted.selectedThemeId,
                        comboStreak = saved.comboStreak,
                        hasPlacedAnyPiece = saved.score > 0,
                        soundEnabled = persisted.soundEnabled,
                        hapticsEnabled = persisted.hapticsEnabled
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        bestScore = persisted.bestScore,
                        highestLevel = persisted.highestLevel,
                        coins = persisted.coins,
                        unlockedThemeIds = persisted.unlockedThemeIds,
                        selectedThemeId = persisted.selectedThemeId,
                        soundEnabled = persisted.soundEnabled,
                        hapticsEnabled = persisted.hapticsEnabled
                    )
                }
            }
        }
    }

    private fun generateTrayForLevel(level: Int): List<PuzzlePiece> {
        return List(TRAY_SIZE) {
            BlockPuzzleEngine.randomPieceForLevel(uid = nextUid++, level = level, random = random)
        }
    }

    private fun emitHaptic(cue: HapticCue) {
        if (!_uiState.value.hapticsEnabled) return
        _hapticCue.value = (++hapticSeq) to cue
    }

    fun startDrag(
        slotIndex: Int,
        fingerX: Float,
        fingerY: Float,
        liftOffsetPx: Float
    ) {
        val state = _uiState.value
        if (state.isGameOver || state.showRestartConfirm || state.pendingLevelUp != null || state.showThemeShop) return
        val piece = state.tray.getOrNull(slotIndex) ?: return

        soundPlayer.playPickup(state.soundEnabled)
        emitHaptic(HapticCue.PICKUP)

        _uiState.update {
            it.copy(
                dragState = DragState(
                    slotIndex = slotIndex,
                    piece = piece,
                    fingerX = fingerX,
                    fingerY = fingerY,
                    liftOffsetPx = liftOffsetPx,
                    preview = null
                )
            )
        }
    }

    fun updateDrag(
        fingerX: Float,
        fingerY: Float,
        anchorRow: Int?,
        anchorCol: Int?
    ) {
        val state = _uiState.value
        val drag = state.dragState ?: return
        val prevPreview = drag.preview

        val newPreview = if (anchorRow != null && anchorCol != null) {
            BlockPuzzleEngine.computePreview(
                grid = state.grid,
                slotIndex = drag.slotIndex,
                piece = drag.piece,
                anchorRow = anchorRow,
                anchorCol = anchorCol
            )
        } else {
            null
        }

        if (newPreview != null && (prevPreview?.anchorRow != newPreview.anchorRow || prevPreview.anchorCol != newPreview.anchorCol)) {
            emitHaptic(HapticCue.SNAP)
        }

        _uiState.update { current ->
            val currentDrag = current.dragState ?: return@update current
            current.copy(
                dragState = currentDrag.copy(
                    fingerX = fingerX,
                    fingerY = fingerY,
                    preview = newPreview
                )
            )
        }
    }

    fun endDrag() {
        val state = _uiState.value
        val drag = state.dragState ?: return
        val preview = drag.preview

        if (preview == null) {
            _uiState.update { it.copy(dragState = null) }
            return
        }

        val result = BlockPuzzleEngine.applyPlacement(
            grid = state.grid,
            piece = drag.piece,
            startRow = preview.anchorRow,
            startCol = preview.anchorCol,
            nextEffectId = { nextEffectId++ }
        ) ?: run {
            _uiState.update { it.copy(dragState = null) }
            return
        }

        val currentConfig = BlockPuzzleEngine.buildLevelConfig(state.level)
        val linesCleared = result.totalLinesCleared
        val newLevelLines = state.levelLinesCleared + linesCleared
        val levelCompleted = newLevelLines >= currentConfig.targetLines

        val levelBonus = if (levelCompleted) state.level * 250 else 0
        val clearCoins = BlockThemes.coinRewardForClear(linesCleared)
        val levelCoins = if (levelCompleted) BlockThemes.coinRewardForLevelUp(state.level) else 0
        val totalCoinsGained = clearCoins + levelCoins
        val newCoins = state.coins + totalCoinsGained

        val newScore = state.score + result.totalPointsGained + levelBonus
        val beatBest = newScore > state.bestScore
        val newBest = maxOf(state.bestScore, newScore)
        val newStreak = if (linesCleared > 0) state.comboStreak + 1 else 0

        // Periodic random obstacle drop pressure on high levels (Lv 30+)
        var postGrid = result.newGrid
        var newMovesWithoutClear = if (linesCleared > 0) 0 else state.movesWithoutClear + 1
        var droppedHazards: List<CellPos> = emptyList()

        if (!levelCompleted && currentConfig.dropIntervalMoves != null && newMovesWithoutClear >= currentConfig.dropIntervalMoves) {
            val (hazardGrid, spawned) = BlockPuzzleEngine.spawnRandomObstacles(
                grid = postGrid,
                config = currentConfig,
                count = currentConfig.dropCountPerTrigger,
                random = random
            )
            postGrid = hazardGrid
            droppedHazards = spawned
            newMovesWithoutClear = 0
        }

        val updatedTray = state.tray.toMutableList().apply {
            this[drag.slotIndex] = null
        }
        val finalTray: List<PuzzlePiece?> = if (updatedTray.all { it == null }) {
            generateTrayForLevel(state.level)
        } else {
            updatedTray.toList()
        }

        val canPlaceFlags = BlockPuzzleEngine.computeCanPlaceFlags(postGrid, finalTray)
        val gameOverNow = !levelCompleted && BlockPuzzleEngine.isGameOver(postGrid, finalTray)

        val newPopup = if (linesCleared > 0) {
            FloatingPopup(
                id = nextEffectId++,
                linesCleared = linesCleared,
                bonusPoints = result.bonusPoints,
                coinsEarned = clearCoins,
                isNewBest = beatBest && !state.isNewBestThisGame && state.bestScore > 0
            )
        } else null

        val newHighestLevel = maxOf(
            state.highestLevel,
            if (levelCompleted && state.level < MAX_LEVEL) state.level + 1 else state.level
        )

        // Check for newly unlocked level-based themes
        val newlyUnlockedThemes = BlockThemes.all.filter { theme ->
            theme.unlockType == UnlockType.LEVEL &&
                theme.id !in state.unlockedThemeIds &&
                newHighestLevel >= theme.requiredLevel
        }
        val updatedUnlockedIds = if (newlyUnlockedThemes.isNotEmpty()) {
            state.unlockedThemeIds + newlyUnlockedThemes.map { it.id }
        } else {
            state.unlockedThemeIds
        }

        val levelUpBanner = if (levelCompleted) {
            val isVictory1000 = state.level >= MAX_LEVEL
            val nextLevel = (state.level + 1).coerceAtMost(MAX_LEVEL)
            val nextCfg = BlockPuzzleEngine.buildLevelConfig(nextLevel)
            LevelUpBanner(
                completedLevel = state.level,
                nextLevel = nextLevel,
                nextGridSize = nextCfg.gridSize,
                gridExpanded = !isVictory1000 && nextCfg.gridSize > currentConfig.gridSize,
                bonusPoints = levelBonus,
                coinsEarned = levelCoins,
                unlockedThemeNames = newlyUnlockedThemes.map { it.displayName },
                unlockedNewShapes = !isVictory1000 && nextCfg.unlockedTier > currentConfig.unlockedTier,
                introducedArmor = !isVictory1000 && currentConfig.armorRatio <= 0f && nextCfg.armorRatio > 0f,
                introducedDrops = !isVictory1000 && currentConfig.dropIntervalMoves == null && nextCfg.dropIntervalMoves != null,
                dropInterval = nextCfg.dropIntervalMoves,
                isVictory1000 = isVictory1000
            )
        } else null

        when {
            levelCompleted -> {
                soundPlayer.playLevelUp(state.soundEnabled)
                emitHaptic(HapticCue.LEVEL_UP)
            }
            linesCleared > 0 -> {
                soundPlayer.playLineClear(state.soundEnabled, linesCleared)
                emitHaptic(HapticCue.LINE_CLEAR)
            }
            else -> {
                soundPlayer.playPlace(state.soundEnabled)
                emitHaptic(HapticCue.PLACE)
            }
        }

        if (droppedHazards.isNotEmpty()) {
            soundPlayer.playHazardSpawn(state.soundEnabled)
            emitHaptic(HapticCue.HAZARD_DROP)
        } else if (beatBest && !state.isNewBestThisGame && state.bestScore > 0 && !levelCompleted) {
            soundPlayer.playNewBest(state.soundEnabled)
        }

        _uiState.update { current ->
            current.copy(
                grid = postGrid,
                tray = finalTray,
                canPlaceInSlot = canPlaceFlags,
                score = newScore,
                bestScore = newBest,
                coins = newCoins,
                unlockedThemeIds = updatedUnlockedIds,
                highestLevel = newHighestLevel,
                levelLinesCleared = newLevelLines,
                movesWithoutClear = newMovesWithoutClear,
                isNewBestThisGame = current.isNewBestThisGame || (beatBest && current.bestScore > 0),
                comboStreak = newStreak,
                hasPlacedAnyPiece = true,
                isGameOver = gameOverNow,
                pendingLevelUp = levelUpBanner,
                dragState = null,
                clearingCells = if (result.clearedCells.isNotEmpty()) current.clearingCells + result.clearedCells else current.clearingCells,
                droppedHazardCells = droppedHazards,
                popups = if (newPopup != null) current.popups + newPopup else current.popups,
                clearBatchId = if (result.clearedCells.isNotEmpty()) current.clearBatchId + 1 else current.clearBatchId,
                scoreBumpToken = current.scoreBumpToken + 1
            )
        }

        // Persist best score, highest level, coins, unlocked themes, and active game state
        viewModelScope.launch {
            if (beatBest) repository.saveBestScore(newBest)
            if (totalCoinsGained > 0) repository.saveCoins(newCoins)
            if (newHighestLevel > state.highestLevel) repository.saveHighestLevel(newHighestLevel)
            if (newlyUnlockedThemes.isNotEmpty()) repository.saveUnlockedThemes(updatedUnlockedIds)
            if (gameOverNow) {
                repository.clearSavedGame()
            } else if (!levelCompleted) {
                repository.saveGameState(
                    SavedGameState(
                        level = state.level,
                        gridSize = state.gridSize,
                        grid = postGrid,
                        tray = finalTray,
                        score = newScore,
                        levelLinesCleared = newLevelLines,
                        movesWithoutClear = newMovesWithoutClear,
                        comboStreak = newStreak,
                        nextUid = nextUid
                    )
                )
            }
        }

        // Clean up clearing animations
        if (result.clearedCells.isNotEmpty()) {
            val idsToRemove = result.clearedCells.map { it.id }.toSet()
            viewModelScope.launch {
                delay(CLEAR_ANIMATION_MS)
                _uiState.update { current ->
                    current.copy(
                        clearingCells = current.clearingCells.filterNot { it.id in idsToRemove }
                    )
                }
            }
        }

        // Clean up dropped hazard flash ring
        if (droppedHazards.isNotEmpty()) {
            viewModelScope.launch {
                delay(550L)
                _uiState.update { current ->
                    if (current.droppedHazardCells == droppedHazards) {
                        current.copy(droppedHazardCells = emptyList())
                    } else {
                        current
                    }
                }
            }
        }

        // Clean up floating combo popup
        if (newPopup != null) {
            val popupId = newPopup.id
            viewModelScope.launch {
                delay(POPUP_DURATION_MS)
                _uiState.update { current ->
                    current.copy(
                        popups = current.popups.filterNot { it.id == popupId }
                    )
                }
            }
        }

        // Show Game Over modal after settling
        if (gameOverNow) {
            viewModelScope.launch {
                delay(if (linesCleared > 0) 500L else 350L)
                if (_uiState.value.isGameOver) {
                    soundPlayer.playGameOver(_uiState.value.soundEnabled)
                    emitHaptic(HapticCue.GAME_OVER)
                    _uiState.update { it.copy(showGameOverModal = true) }
                }
            }
        }
    }

    fun advanceToNextLevel() {
        val state = _uiState.value
        val banner = state.pendingLevelUp ?: return
        if (banner.isVictory1000) {
            restartGame()
            return
        }

        val nextLevel = banner.nextLevel
        val nextConfig = BlockPuzzleEngine.buildLevelConfig(nextLevel)
        val nextGrid = BlockPuzzleEngine.generateLevelBoard(nextConfig, random)
        val nextTray = generateTrayForLevel(nextLevel)
        val flags = BlockPuzzleEngine.computeCanPlaceFlags(nextGrid, nextTray)
        val newHighest = maxOf(state.highestLevel, nextLevel)

        soundPlayer.playPickup(state.soundEnabled)
        emitHaptic(HapticCue.PICKUP)

        _uiState.update { current ->
            current.copy(
                level = nextLevel,
                highestLevel = newHighest,
                gridSize = nextConfig.gridSize,
                targetLines = nextConfig.targetLines,
                levelLinesCleared = 0,
                movesWithoutClear = 0,
                dropIntervalMoves = nextConfig.dropIntervalMoves,
                grid = nextGrid,
                tray = nextTray,
                canPlaceInSlot = flags,
                pendingLevelUp = null,
                dragState = null,
                clearingCells = emptyList(),
                droppedHazardCells = emptyList(),
                popups = emptyList()
            )
        }

        viewModelScope.launch {
            repository.saveHighestLevel(newHighest)
            repository.saveGameState(
                SavedGameState(
                    level = nextLevel,
                    gridSize = nextConfig.gridSize,
                    grid = nextGrid,
                    tray = nextTray,
                    score = state.score,
                    levelLinesCleared = 0,
                    movesWithoutClear = 0,
                    comboStreak = state.comboStreak,
                    nextUid = nextUid
                )
            )
        }
    }

    fun cancelDrag() {
        _uiState.update { it.copy(dragState = null) }
    }

    fun openThemeShop() {
        soundPlayer.playPickup(_uiState.value.soundEnabled)
        emitHaptic(HapticCue.PICKUP)
        _uiState.update { it.copy(showThemeShop = true, dragState = null) }
    }

    fun closeThemeShop() {
        _uiState.update { it.copy(showThemeShop = false, themeUnlockFlashId = null) }
    }

    fun selectOrUnlockTheme(themeId: String) {
        val state = _uiState.value
        val theme = BlockThemes.byId(themeId)
        val alreadyUnlocked = BlockThemes.isUnlocked(theme, state.unlockedThemeIds, state.highestLevel)

        if (alreadyUnlocked) {
            if (state.selectedThemeId != theme.id) {
                soundPlayer.playPickup(state.soundEnabled)
                emitHaptic(HapticCue.SNAP)
                _uiState.update { it.copy(selectedThemeId = theme.id) }
                viewModelScope.launch { repository.saveSelectedTheme(theme.id) }
            }
            return
        }

        if (theme.unlockType == UnlockType.COINS && state.coins >= theme.coinCost) {
            val remainingCoins = state.coins - theme.coinCost
            val updatedUnlocked = state.unlockedThemeIds + theme.id
            soundPlayer.playThemeUnlock(state.soundEnabled)
            emitHaptic(HapticCue.THEME_UNLOCK)

            _uiState.update { current ->
                current.copy(
                    coins = remainingCoins,
                    unlockedThemeIds = updatedUnlocked,
                    selectedThemeId = theme.id,
                    themeUnlockFlashId = theme.id
                )
            }

            viewModelScope.launch {
                repository.saveCoins(remainingCoins)
                repository.saveUnlockedThemes(updatedUnlocked)
                repository.saveSelectedTheme(theme.id)
                delay(900L)
                _uiState.update { current ->
                    if (current.themeUnlockFlashId == theme.id) {
                        current.copy(themeUnlockFlashId = null)
                    } else {
                        current
                    }
                }
            }
        } else {
            // Subtle feedback when locked / insufficient coins
            emitHaptic(HapticCue.HAZARD_DROP)
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundPlayer.playPickup(true)
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) emitHaptic(HapticCue.SNAP)
        viewModelScope.launch { repository.setHapticsEnabled(next) }
    }

    fun requestRestart() {
        val state = _uiState.value
        if ((state.score > 0 || state.level > 1) && !state.isGameOver) {
            _uiState.update { it.copy(showRestartConfirm = true) }
        } else {
            restartGame()
        }
    }

    fun dismissRestartConfirm() {
        _uiState.update { it.copy(showRestartConfirm = false) }
    }

    fun restartGame() {
        val level1Config = BlockPuzzleEngine.buildLevelConfig(1)
        val freshGrid = BlockPuzzleEngine.generateLevelBoard(level1Config, random)
        val newTray = generateTrayForLevel(1)
        val flags = BlockPuzzleEngine.computeCanPlaceFlags(freshGrid, newTray)

        soundPlayer.playPickup(_uiState.value.soundEnabled)
        emitHaptic(HapticCue.PICKUP)

        _uiState.update { current ->
            current.copy(
                level = 1,
                gridSize = level1Config.gridSize,
                targetLines = level1Config.targetLines,
                levelLinesCleared = 0,
                movesWithoutClear = 0,
                dropIntervalMoves = level1Config.dropIntervalMoves,
                grid = freshGrid,
                tray = newTray,
                canPlaceInSlot = flags,
                score = 0,
                isNewBestThisGame = false,
                comboStreak = 0,
                hasPlacedAnyPiece = false,
                isGameOver = false,
                showGameOverModal = false,
                showRestartConfirm = false,
                pendingLevelUp = null,
                dragState = null,
                clearingCells = emptyList(),
                droppedHazardCells = emptyList(),
                popups = emptyList()
            )
        }

        viewModelScope.launch {
            repository.clearSavedGame()
        }
    }

    override fun onCleared() {
        soundPlayer.release()
        super.onCleared()
    }

    class Factory(
        private val repository: BlockPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BlockPuzzleViewModel(
                repository = repository,
                soundPlayer = SoundEffectsPlayer()
            ) as T
        }
    }
}
