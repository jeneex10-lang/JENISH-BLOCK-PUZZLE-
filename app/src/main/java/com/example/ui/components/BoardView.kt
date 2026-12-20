package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BASE_GRID_SIZE
import com.example.game.BlockThemeSpec
import com.example.game.BoardCell
import com.example.game.CLEAR_ANIMATION_MS
import com.example.game.CellPos
import com.example.game.ClearingCell
import com.example.game.FloatingPopup
import com.example.game.POPUP_DURATION_MS
import com.example.game.PlacementPreview
import com.example.ui.theme.BoardFrameBorder
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class BoardGeometry(
    val gridSize: Int = BASE_GRID_SIZE,
    val topLeftInRoot: Offset = Offset.Zero,
    val widthPx: Float = 0f,
    val heightPx: Float = 0f,
    val gapPx: Float = 0f
) {
    val cellSizePx: Float
        get() = if (widthPx <= 0f || gridSize <= 0) 0f else (widthPx - (gridSize - 1) * gapPx) / gridSize
}

fun gapDpForGridSize(gridSize: Int): Float = when {
    gridSize <= 9 -> 4f
    gridSize <= 11 -> 3f
    gridSize <= 13 -> 2.4f
    else -> 1.8f
}

@Composable
fun BoardView(
    gridSize: Int,
    grid: List<List<BoardCell?>>,
    theme: BlockThemeSpec,
    preview: PlacementPreview?,
    clearingCells: List<ClearingCell>,
    droppedHazardCells: List<CellPos>,
    clearBatchId: Long,
    popups: List<FloatingPopup>,
    onBoardPositioned: (BoardGeometry) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val gapPx = with(density) { gapDpForGridSize(gridSize).dp.toPx() }
    val cornerRadiusPx = with(density) {
        when {
            gridSize <= 9 -> 6.dp
            gridSize <= 12 -> 4.5.dp
            else -> 3.2.dp
        }.toPx()
    }
    val boardPadding = if (gridSize >= 13) 8.dp else 10.dp
    val boardCd = stringResource(R.string.cd_board, gridSize)

    val pulseTransition = rememberInfiniteTransition(label = "clearPulse")
    val pulseAmount by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val clearProgress = remember { Animatable(1f) }
    LaunchedEffect(clearBatchId) {
        if (clearBatchId > 0L) {
            clearProgress.snapTo(0f)
            clearProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CLEAR_ANIMATION_MS.toInt(),
                    easing = FastOutLinearInEasing
                )
            )
        }
    }

    val previewSet = remember(preview) {
        if (preview == null) emptySet<Pair<Int, Int>>() else buildSet {
            val shape = preview.piece.shape
            for (r in 0 until shape.rows) {
                for (c in 0 until shape.cols) {
                    if (shape.matrix[r][c] == 1) {
                        add((preview.anchorRow + r) to (preview.anchorCol + c))
                    }
                }
            }
        }
    }

    val hazardSet = remember(droppedHazardCells) { droppedHazardCells.toSet() }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = if (theme.isNeonStyle) theme.accentColor.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.7f),
                spotColor = if (theme.isNeonStyle) theme.accentColor.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.7f)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(theme.boardFrameTop, theme.boardFrameBottom)
                )
            )
            .border(
                width = if (theme.isNeonStyle || theme.isMetallicStyle) 1.5.dp else 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (theme.isNeonStyle || theme.isMetallicStyle) theme.accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                        BoardFrameBorder
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(boardPadding)
            .testTag("game_board")
            .semantics { contentDescription = boardCd },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    val size = coords.size
                    onBoardPositioned(
                        BoardGeometry(
                            gridSize = gridSize,
                            topLeftInRoot = pos,
                            widthPx = size.width.toFloat(),
                            heightPx = size.height.toFloat(),
                            gapPx = gapPx
                        )
                    )
                }
        ) {
            val actualSize = grid.size
            val cellSize = (size.width - (actualSize - 1) * gapPx) / actualSize
            val step = cellSize + gapPx
            val activeClearProgress = clearProgress.value

            for (r in 0 until actualSize) {
                val rowList = grid[r]
                for (c in 0 until actualSize) {
                    val topLeft = Offset(x = c * step, y = r * step)
                    val cell = rowList[c]
                    val isPreviewCell = (r to c) in previewSet
                    val willClear = preview != null &&
                        (r in preview.willClearRows || c in preview.willClearCols)
                    val isFreshHazard = CellPos(r, c) in hazardSet

                    when {
                        cell != null -> {
                            drawGlossyBlock(
                                topLeft = topLeft,
                                sizePx = cellSize,
                                baseColor = theme.palette[cell.colorIndex % theme.palette.size],
                                cornerRadiusPx = cornerRadiusPx,
                                highlightBoost = if (willClear) pulseAmount else 0f,
                                glowStroke = willClear,
                                isArmored = cell.isArmored,
                                hazardFlash = isFreshHazard,
                                isNeonStyle = theme.isNeonStyle,
                                isMetallicStyle = theme.isMetallicStyle
                            )
                        }

                        isPreviewCell && preview != null -> {
                            drawEmptyCell(
                                topLeft = topLeft,
                                sizePx = cellSize,
                                cornerRadiusPx = cornerRadiusPx,
                                emptyTop = theme.cellEmptyTop,
                                emptyBottom = theme.cellEmptyBottom
                            )
                            val inset = cellSize * 0.04f
                            val previewSize = cellSize - inset * 2f
                            drawGlossyBlock(
                                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                                sizePx = previewSize,
                                baseColor = theme.palette[preview.piece.colorIndex % theme.palette.size],
                                cornerRadiusPx = cornerRadiusPx * 0.9f,
                                alpha = if (willClear) 0.85f else 0.50f,
                                highlightBoost = if (willClear) pulseAmount * 0.7f else 0f,
                                glowStroke = willClear,
                                isNeonStyle = theme.isNeonStyle,
                                isMetallicStyle = theme.isMetallicStyle
                            )
                        }

                        else -> {
                            drawEmptyCell(
                                topLeft = topLeft,
                                sizePx = cellSize,
                                cornerRadiusPx = cornerRadiusPx,
                                emptyTop = theme.cellEmptyTop,
                                emptyBottom = theme.cellEmptyBottom
                            )
                        }
                    }
                }
            }

            if (clearingCells.isNotEmpty() && activeClearProgress < 1f) {
                val p = activeClearProgress
                val scale = if (p < 0.25f) {
                    1f + (p / 0.25f) * 0.14f
                } else {
                    (1.14f * (1f - ((p - 0.25f) / 0.75f))).coerceAtLeast(0f)
                }
                val burstAlpha = (1f - p).coerceIn(0f, 1f)

                clearingCells.forEach { cell ->
                    val baseColor = if (cell.crackedOnly) Color(0xFFE2E8F0) else theme.palette[cell.colorIndex % theme.palette.size]
                    val centerX = cell.col * step + cellSize / 2f
                    val centerY = cell.row * step + cellSize / 2f

                    if (!cell.crackedOnly) {
                        val drawSize = cellSize * scale
                        if (drawSize > 1f) {
                            drawGlossyBlock(
                                topLeft = Offset(centerX - drawSize / 2f, centerY - drawSize / 2f),
                                sizePx = drawSize,
                                baseColor = baseColor,
                                cornerRadiusPx = cornerRadiusPx * scale,
                                alpha = burstAlpha,
                                highlightBoost = 0.55f,
                                glowStroke = true,
                                isNeonStyle = theme.isNeonStyle,
                                isMetallicStyle = theme.isMetallicStyle
                            )
                        }
                    }

                    val spread = cellSize * 0.65f * p
                    val dotRadius = (cellSize * 0.085f * (1f - p)).coerceAtLeast(0.5f)
                    val seedAngle = ((cell.row * 3 + cell.col * 7) % 6) * 0.52f
                    for (k in 0 until 4) {
                        val angle = seedAngle + k * (Math.PI / 2.0).toFloat()
                        val dx = cos(angle) * spread
                        val dy = sin(angle) * spread
                        drawCircle(
                            color = if (k % 2 == 0) Color.White.copy(alpha = burstAlpha) else baseColor.copy(alpha = burstAlpha),
                            radius = dotRadius,
                            center = Offset(centerX + dx, centerY + dy)
                        )
                    }
                }
            }
        }

        popups.forEachIndexed { idx, popup ->
            FloatingComboText(
                popup = popup,
                stackOffsetDp = (idx % 3) * 32,
                accentColor = theme.accentColor,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun FloatingComboText(
    popup: FloatingPopup,
    stackOffsetDp: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = remember(popup.id) { Animatable(0f) }
    LaunchedEffect(popup.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = POPUP_DURATION_MS.toInt(),
                easing = LinearEasing
            )
        )
    }

    val p = progress.value
    val density = LocalDensity.current
    val yOffsetPx = with(density) { ((-20f - p * 86f - stackOffsetDp).dp).toPx().roundToInt() }
    val alpha = when {
        p < 0.18f -> p / 0.18f
        p < 0.65f -> 1f
        else -> (1f - (p - 0.65f) / 0.35f).coerceIn(0f, 1f)
    }
    val scale = when {
        p < 0.22f -> 0.68f + (p / 0.22f) * 0.46f
        p < 0.40f -> 1.14f - ((p - 0.22f) / 0.18f) * 0.14f
        else -> 1f
    }

    val text = if (popup.linesCleared > 1) {
        stringResource(R.string.label_combo, popup.linesCleared, popup.bonusPoints)
    } else {
        stringResource(R.string.label_bonus, popup.bonusPoints)
    }

    Column(
        modifier = modifier
            .offset { IntOffset(0, yOffsetPx) }
            .scale(scale)
            .alpha(alpha),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = if (popup.linesCleared > 1) 28.sp else 26.sp,
                color = if (popup.linesCleared >= 3) accentColor else GoldAccent,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.85f),
                    offset = Offset(0f, 6f),
                    blurRadius = 16f
                )
            )
        )
        if (popup.coinsEarned > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "+${popup.coinsEarned}",
                    style = TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = GoldAccent,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 3f),
                            blurRadius = 8f
                        )
                    )
                )
            }
        }
    }
}
