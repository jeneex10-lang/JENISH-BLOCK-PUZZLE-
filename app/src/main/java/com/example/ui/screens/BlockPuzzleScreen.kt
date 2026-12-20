package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.BASE_GRID_SIZE
import com.example.game.BlockPuzzleViewModel
import com.example.game.BlockThemes
import com.example.game.GameUiState
import com.example.game.HapticCue
import com.example.game.MAX_LEVEL
import com.example.ui.components.BoardGeometry
import com.example.ui.components.BoardView
import com.example.ui.components.DragGhostCanvas
import com.example.ui.components.GameOverOverlay
import com.example.ui.components.LevelUpOverlay
import com.example.ui.components.PieceTray
import com.example.ui.components.RestartConfirmOverlay
import com.example.ui.components.ThemeShopOverlay
import com.example.ui.components.gapDpForGridSize
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.GlassButtonBg
import com.example.ui.theme.GlassButtonBorder
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PlayGradientEnd
import com.example.ui.theme.PlayGradientStart
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun BlockPuzzleScreen(
    viewModel: BlockPuzzleViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hapticEvent by viewModel.hapticCue.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val touchLiftPx = with(density) { 78.dp.toPx() }
    val defaultGapPx = with(density) { gapDpForGridSize(BASE_GRID_SIZE).dp.toPx() }
    val activeTheme = uiState.activeTheme
    val hasAffordableTheme = remember(uiState.unlockedThemeIds, uiState.highestLevel, uiState.coins) {
        BlockThemes.canAffordAnyLocked(uiState.unlockedThemeIds, uiState.highestLevel, uiState.coins)
    }

    var boardGeometry by remember { mutableStateOf(BoardGeometry(gapPx = defaultGapPx)) }

    LaunchedEffect(hapticEvent) {
        val cue = hapticEvent?.second ?: return@LaunchedEffect
        when (cue) {
            HapticCue.PICKUP,
            HapticCue.SNAP,
            HapticCue.PLACE -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            HapticCue.LINE_CLEAR,
            HapticCue.HAZARD_DROP,
            HapticCue.LEVEL_UP,
            HapticCue.THEME_UNLOCK,
            HapticCue.GAME_OVER -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun computeAnchorForFinger(fingerInRoot: Offset, liftPx: Float): Pair<Int?, Int?> {
        val drag = uiState.dragState ?: return null to null
        if (boardGeometry.widthPx <= 0f) return null to null

        val gridSize = uiState.gridSize
        val visualCenterX = fingerInRoot.x
        val visualCenterY = fingerInRoot.y - liftPx
        val cellSize = (boardGeometry.widthPx - (gridSize - 1) * boardGeometry.gapPx) / gridSize
        val step = cellSize + boardGeometry.gapPx
        val shape = drag.piece.shape

        val pieceWidth = shape.cols * step - boardGeometry.gapPx
        val pieceHeight = shape.rows * step - boardGeometry.gapPx
        val pieceTopLeftX = visualCenterX - pieceWidth / 2f
        val pieceTopLeftY = visualCenterY - pieceHeight / 2f

        val col = ((pieceTopLeftX - boardGeometry.topLeftInRoot.x) / step).roundToInt()
        val row = ((pieceTopLeftY - boardGeometry.topLeftInRoot.y) / step).roundToInt()

        return if (row in -1..gridSize && col in -1..gridSize) {
            row to col
        } else {
            null to null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(activeTheme.bgTop, activeTheme.bgBottom),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 2000f)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeTheme.glowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = size.minDimension * 0.72f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.minDimension * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeTheme.glowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.minDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.minDimension * 0.45f
                )
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWideLandscape = maxWidth > maxHeight + 100.dp

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        BoardView(
                            gridSize = uiState.gridSize,
                            grid = uiState.grid,
                            theme = activeTheme,
                            preview = uiState.dragState?.preview,
                            clearingCells = uiState.clearingCells,
                            droppedHazardCells = uiState.droppedHazardCells,
                            clearBatchId = uiState.clearBatchId,
                            popups = uiState.popups,
                            onBoardPositioned = { boardGeometry = it },
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 8.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .widthIn(max = 390.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeaderBar(
                            state = uiState,
                            onToggleSound = viewModel::toggleSound,
                            onToggleHaptics = viewModel::toggleHaptics,
                            onRestartClick = viewModel::requestRestart
                        )
                        LevelProgressCard(
                            state = uiState,
                            hasAffordableTheme = hasAffordableTheme,
                            onOpenThemes = viewModel::openThemeShop
                        )
                        StreakOrHintBanner(
                            comboStreak = uiState.comboStreak,
                            hasPlacedAnyPiece = uiState.hasPlacedAnyPiece
                        )
                        PieceTray(
                            tray = uiState.tray,
                            theme = activeTheme,
                            canPlaceFlags = uiState.canPlaceInSlot,
                            draggingSlotIndex = uiState.dragState?.slotIndex,
                            onDragStart = { slot, pos ->
                                viewModel.startDrag(slot, pos.x, pos.y, touchLiftPx)
                            },
                            onDragMove = { pos ->
                                val (row, col) = computeAnchorForFinger(pos, touchLiftPx)
                                viewModel.updateDrag(pos.x, pos.y, row, col)
                            },
                            onDragEnd = viewModel::endDrag,
                            onDragCancel = viewModel::cancelDrag
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp)
                        .align(Alignment.Center)
                        .padding(top = 10.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    HeaderBar(
                        state = uiState,
                        onToggleSound = viewModel::toggleSound,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onRestartClick = viewModel::requestRestart,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    LevelProgressCard(
                        state = uiState,
                        hasAffordableTheme = hasAffordableTheme,
                        onOpenThemes = viewModel::openThemeShop,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    StreakOrHintBanner(
                        comboStreak = uiState.comboStreak,
                        hasPlacedAnyPiece = uiState.hasPlacedAnyPiece
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BoardView(
                            gridSize = uiState.gridSize,
                            grid = uiState.grid,
                            theme = activeTheme,
                            preview = uiState.dragState?.preview,
                            clearingCells = uiState.clearingCells,
                            droppedHazardCells = uiState.droppedHazardCells,
                            clearBatchId = uiState.clearBatchId,
                            popups = uiState.popups,
                            onBoardPositioned = { boardGeometry = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                        )
                    }

                    PieceTray(
                        tray = uiState.tray,
                        theme = activeTheme,
                        canPlaceFlags = uiState.canPlaceInSlot,
                        draggingSlotIndex = uiState.dragState?.slotIndex,
                        onDragStart = { slot, pos ->
                            viewModel.startDrag(slot, pos.x, pos.y, touchLiftPx)
                        },
                        onDragMove = { pos ->
                            val (row, col) = computeAnchorForFinger(pos, touchLiftPx)
                            viewModel.updateDrag(pos.x, pos.y, row, col)
                        },
                        onDragEnd = viewModel::endDrag,
                        onDragCancel = viewModel::cancelDrag
                    )
                }
            }
        }

        // Full-scale floating dragged piece overlay styled in the active theme
        val activeDrag = uiState.dragState
        if (activeDrag != null && boardGeometry.widthPx > 0f) {
            val shape = activeDrag.piece.shape
            val gridSize = uiState.gridSize
            val gap = boardGeometry.gapPx
            val cellSize = (boardGeometry.widthPx - (gridSize - 1) * gap) / gridSize
            val pieceWidthPx = shape.cols * cellSize + (shape.cols - 1) * gap
            val pieceHeightPx = shape.rows * cellSize + (shape.rows - 1) * gap
            val topLeftX = activeDrag.fingerX - pieceWidthPx / 2f
            val topLeftY = (activeDrag.fingerY - activeDrag.liftOffsetPx) - pieceHeightPx / 2f

            DragGhostCanvas(
                piece = activeDrag.piece,
                theme = activeTheme,
                cellSizePx = cellSize,
                gapPx = gap,
                modifier = Modifier.offset {
                    IntOffset(topLeftX.roundToInt(), topLeftY.roundToInt())
                }
            )
        }

        ThemeShopOverlay(
            visible = uiState.showThemeShop,
            coins = uiState.coins,
            highestLevel = uiState.highestLevel,
            unlockedThemeIds = uiState.unlockedThemeIds,
            selectedThemeId = uiState.selectedThemeId,
            flashThemeId = uiState.themeUnlockFlashId,
            onSelectOrUnlock = viewModel::selectOrUnlockTheme,
            onClose = viewModel::closeThemeShop
        )

        LevelUpOverlay(
            banner = uiState.pendingLevelUp,
            onContinue = viewModel::advanceToNextLevel
        )

        GameOverOverlay(
            visible = uiState.showGameOverModal,
            levelReached = uiState.level,
            highestLevel = uiState.highestLevel,
            finalScore = uiState.score,
            bestScore = uiState.bestScore,
            isNewBest = uiState.isNewBestThisGame,
            onPlayAgain = viewModel::restartGame
        )

        RestartConfirmOverlay(
            visible = uiState.showRestartConfirm,
            currentLevel = uiState.level,
            currentScore = uiState.score,
            onConfirm = viewModel::restartGame,
            onCancel = viewModel::dismissRestartConfirm
        )
    }
}

@Composable
private fun LevelProgressCard(
    state: GameUiState,
    hasAffordableTheme: Boolean,
    onOpenThemes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTheme = state.activeTheme
    val fractionTarget = if (state.targetLines > 0) {
        (state.levelLinesCleared.toFloat() / state.targetLines.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fractionTarget,
        animationSpec = spring(stiffness = 280f),
        label = "levelProgress"
    )

    val dropMovesRemaining = state.dropIntervalMoves?.let { interval ->
        (interval - state.movesWithoutClear).coerceAtLeast(1)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCardBg)
            .border(1.dp, GlassCardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("level_progress_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_level_progress, state.level, MAX_LEVEL),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = TextPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(activeTheme.accentColor.copy(alpha = 0.18f))
                        .border(1.dp, activeTheme.accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_grid_badge, state.gridSize),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = activeTheme.accentColor
                    )
                }
            }

            // Combined Themes + Coins button with full 48dp minimum touch target
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 28.dp, color = GoldAccent.copy(alpha = 0.35f)),
                        onClick = onOpenThemes
                    )
                    .testTag("themes_button"),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(GoldAccent.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = if (hasAffordableTheme) GoldAccent else GoldAccent.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(50.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .testTag("coins_balance_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = stringResource(R.string.cd_coins),
                        tint = GoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = state.coins.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = GoldAccent
                    )
                    Box {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = stringResource(R.string.cd_themes),
                            tint = activeTheme.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        if (hasAffordableTheme) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(GoldAccent)
                            )
                        }
                    }
                }
            }
        }

        // Animated progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50.dp))
                .background(Color.Black.copy(alpha = 0.30f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = animatedFraction)
                    .clip(RoundedCornerShape(50.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(activeTheme.accentColor, PlayGradientEnd, GoldAccent)
                        )
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.label_lines_progress,
                    state.levelLinesCleared.coerceAtMost(state.targetLines),
                    state.targetLines
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = TextSecondary
            )

            if (dropMovesRemaining != null) {
                val urgent = dropMovesRemaining <= 2
                val tint = if (urgent) CoralAlert else GoldAccent
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tint.copy(alpha = 0.16f))
                        .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_drop_in, dropMovesRemaining),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = tint
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.label_best_level, state.highestLevel),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = GoldAccent
                )
            }
        }
    }
}

@Composable
private fun HeaderBar(
    state: GameUiState,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onRestartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScoreCard(
            label = stringResource(R.string.label_score),
            value = state.score,
            valueColor = TextPrimary,
            bumpToken = state.scoreBumpToken,
            showTrophy = false,
            modifier = Modifier
                .widthIn(min = 96.dp)
                .testTag("score_card")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                contentDescription = stringResource(
                    if (state.soundEnabled) R.string.label_sound_on else R.string.label_sound_off
                ),
                tint = if (state.soundEnabled) TextPrimary else TextSecondary,
                onClick = onToggleSound,
                testTag = "sound_toggle_button"
            )
            GlassIconButton(
                icon = Icons.Rounded.Vibration,
                contentDescription = stringResource(
                    if (state.hapticsEnabled) R.string.label_haptics_on else R.string.label_haptics_off
                ),
                tint = if (state.hapticsEnabled) PlayGradientStart else TextSecondary.copy(alpha = 0.6f),
                onClick = onToggleHaptics,
                testTag = "haptics_toggle_button"
            )
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.label_restart),
                tint = TextPrimary,
                onClick = onRestartClick,
                testTag = "restart_button"
            )
        }

        ScoreCard(
            label = stringResource(R.string.label_best),
            value = state.bestScore,
            valueColor = GoldAccent,
            bumpToken = 0,
            showTrophy = true,
            modifier = Modifier
                .widthIn(min = 96.dp)
                .testTag("best_card")
        )
    }
}

@Composable
private fun ScoreCard(
    label: String,
    value: Int,
    valueColor: Color,
    bumpToken: Int,
    showTrophy: Boolean,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bumpToken) {
        if (bumpToken > 0) {
            scale.snapTo(1.13f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCardBg)
            .border(1.dp, GlassCardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (showTrophy) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = stringResource(R.string.cd_trophy),
                    tint = GoldAccent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.Black
            ),
            color = valueColor,
            modifier = Modifier.scale(scale.value)
        )
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    showBadgeDot: Boolean = false
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(GlassButtonBg)
                .border(1.dp, GlassButtonBorder, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(GoldAccent)
                )
            }
        }
    }
}

@Composable
private fun StreakOrHintBanner(
    comboStreak: Int,
    hasPlacedAnyPiece: Boolean
) {
    Box(
        modifier = Modifier
            .height(26.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = comboStreak >= 2,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(GoldAccent.copy(alpha = 0.16f))
                    .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.label_streak, comboStreak),
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent
                )
            }
        }

        AnimatedVisibility(
            visible = !hasPlacedAnyPiece && comboStreak < 2,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = stringResource(R.string.label_drag_hint),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                color = TextSecondary.copy(alpha = 0.78f)
            )
        }
    }
}
