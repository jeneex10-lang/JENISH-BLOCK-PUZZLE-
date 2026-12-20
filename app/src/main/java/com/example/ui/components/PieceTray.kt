package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BlockThemeSpec
import com.example.game.PuzzlePiece

@Composable
fun PieceTray(
    tray: List<PuzzlePiece?>,
    theme: BlockThemeSpec,
    canPlaceFlags: List<Boolean>,
    draggingSlotIndex: Int?,
    onDragStart: (slotIndex: Int, fingerInRoot: Offset) -> Unit,
    onDragMove: (fingerInRoot: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(124.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (slotIndex in 0 until 3) {
            val piece = tray.getOrNull(slotIndex)
            val canPlace = canPlaceFlags.getOrNull(slotIndex) ?: false
            val isBeingDragged = draggingSlotIndex == slotIndex

            PieceSlot(
                slotIndex = slotIndex,
                piece = piece,
                theme = theme,
                canPlace = canPlace,
                isHiddenDuringDrag = isBeingDragged,
                onDragStart = { pos -> onDragStart(slotIndex, pos) },
                onDragMove = onDragMove,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("piece_slot_$slotIndex")
            )
        }
    }
}

@Composable
private fun PieceSlot(
    slotIndex: Int,
    piece: PuzzlePiece?,
    theme: BlockThemeSpec,
    canPlace: Boolean,
    isHiddenDuringDrag: Boolean,
    onDragStart: (fingerInRoot: Offset) -> Unit,
    onDragMove: (fingerInRoot: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var slotTopLeftInRoot by remember { mutableStateOf(Offset.Zero) }
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val slotCd = stringResource(R.string.cd_piece_slot, slotIndex + 1)

    val targetAlpha = when {
        piece == null || isHiddenDuringDrag -> 0f
        !canPlace -> 0.30f
        else -> 1f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = spring(stiffness = 500f),
        label = "slotAlpha"
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                slotTopLeftInRoot = coords.positionInRoot()
            }
            .semantics { contentDescription = slotCd }
            .then(
                if (piece != null) {
                    Modifier.pointerInput(piece.uid) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startPos = slotTopLeftInRoot + down.position
                            currentOnDragStart(startPos)

                            var finishedNaturally = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val activeChange = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (activeChange == null || !activeChange.pressed) {
                                        finishedNaturally = true
                                        break
                                    }
                                    activeChange.consume()
                                    currentOnDragMove(slotTopLeftInRoot + activeChange.position)
                                }
                            } finally {
                                if (finishedNaturally) {
                                    currentOnDragEnd()
                                } else {
                                    currentOnDragCancel()
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (piece != null) {
            val shape = piece.shape
            val maxDim = maxOf(shape.rows, shape.cols)
            val cellDp: Dp = when {
                maxDim >= 6 -> 13.5.dp
                maxDim == 5 -> 16.dp
                maxDim == 4 -> 18.5.dp
                maxDim == 3 -> 20.dp
                else -> 22.dp
            }
            val gapDp = if (maxDim >= 6) 2.dp else 3.dp

            MiniPieceCanvas(
                piece = piece,
                theme = theme,
                cellSizeDp = cellDp,
                gapDp = gapDp,
                modifier = Modifier.alpha(alpha)
            )
        }
    }
}

@Composable
fun MiniPieceCanvas(
    piece: PuzzlePiece,
    theme: BlockThemeSpec,
    cellSizeDp: Dp,
    gapDp: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val shape = piece.shape
    val totalWidth = cellSizeDp * shape.cols + gapDp * (shape.cols - 1)
    val totalHeight = cellSizeDp * shape.rows + gapDp * (shape.rows - 1)
    val cellPx = with(density) { cellSizeDp.toPx() }
    val gapPx = with(density) { gapDp.toPx() }
    val cornerPx = with(density) { 4.5.dp.toPx() }
    val baseColor = theme.palette[piece.colorIndex % theme.palette.size]

    Canvas(
        modifier = modifier.size(width = totalWidth, height = totalHeight)
    ) {
        for (r in 0 until shape.rows) {
            for (c in 0 until shape.cols) {
                if (shape.matrix[r][c] == 1) {
                    drawGlossyBlock(
                        topLeft = Offset(
                            x = c * (cellPx + gapPx),
                            y = r * (cellPx + gapPx)
                        ),
                        sizePx = cellPx,
                        baseColor = baseColor,
                        cornerRadiusPx = cornerPx,
                        isNeonStyle = theme.isNeonStyle,
                        isMetallicStyle = theme.isMetallicStyle
                    )
                }
            }
        }
    }
}

@Composable
fun DragGhostCanvas(
    piece: PuzzlePiece,
    theme: BlockThemeSpec,
    cellSizePx: Float,
    gapPx: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val shape = piece.shape
    val widthPx = shape.cols * cellSizePx + (shape.cols - 1) * gapPx
    val heightPx = shape.rows * cellSizePx + (shape.rows - 1) * gapPx
    val widthDp = with(density) { widthPx.toDp() }
    val heightDp = with(density) { heightPx.toDp() }
    val cornerPx = with(density) { 6.dp.toPx() }
    val baseColor = theme.palette[piece.colorIndex % theme.palette.size]

    Box(modifier = modifier.size(width = widthDp, height = heightDp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until shape.rows) {
                for (c in 0 until shape.cols) {
                    if (shape.matrix[r][c] == 1) {
                        val topLeft = Offset(
                            x = c * (cellSizePx + gapPx),
                            y = r * (cellSizePx + gapPx)
                        )
                        drawRoundRect(
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.42f),
                            topLeft = Offset(topLeft.x + 2f, topLeft.y + 10f),
                            size = androidx.compose.ui.geometry.Size(cellSizePx, cellSizePx),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                        )
                        drawGlossyBlock(
                            topLeft = topLeft,
                            sizePx = cellSizePx,
                            baseColor = baseColor,
                            cornerRadiusPx = cornerPx,
                            isNeonStyle = theme.isNeonStyle,
                            isMetallicStyle = theme.isMetallicStyle
                        )
                    }
                }
            }
        }
    }
}
