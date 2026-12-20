package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.CellEmpty
import com.example.ui.theme.CellEmptyHighlight

/**
 * Draws a recessed empty cell inside the variable-size puzzle board.
 */
fun DrawScope.drawEmptyCell(
    topLeft: Offset,
    sizePx: Float,
    cornerRadiusPx: Float
) {
    val radius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(CellEmpty, CellEmptyHighlight),
            startY = topLeft.y,
            endY = topLeft.y + sizePx
        ),
        topLeft = topLeft,
        size = Size(sizePx, sizePx),
        cornerRadius = radius
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = topLeft,
        size = Size(sizePx, sizePx),
        cornerRadius = radius,
        style = Stroke(width = 1.0f)
    )
}

/**
 * Draws a glossy 3D beveled block tile mirroring and elevating the original CSS bevel aesthetic.
 * When [isArmored] is true, adds a crisp metallic double-rim shield signifying it takes 2 line clears.
 */
fun DrawScope.drawGlossyBlock(
    topLeft: Offset,
    sizePx: Float,
    baseColor: Color,
    cornerRadiusPx: Float,
    alpha: Float = 1f,
    highlightBoost: Float = 0f,
    glowStroke: Boolean = false,
    isArmored: Boolean = false,
    hazardFlash: Boolean = false
) {
    if (sizePx <= 1f || alpha <= 0.01f) return

    val effectiveBase = if (highlightBoost > 0f) {
        lerp(baseColor, Color.White, highlightBoost.coerceIn(0f, 0.72f))
    } else if (isArmored) {
        lerp(baseColor, Color(0xFF1E293B), 0.22f)
    } else {
        baseColor
    }
    val topLight = lerp(effectiveBase, Color.White, if (isArmored) 0.16f else 0.22f).copy(alpha = alpha)
    val bottomDark = lerp(effectiveBase, Color.Black, if (isArmored) 0.28f else 0.20f).copy(alpha = alpha)
    val radius = CornerRadius(cornerRadiusPx, cornerRadiusPx)

    // Outer pulse ring for will-clear lines or freshly spawned hazard blocks
    if (glowStroke || hazardFlash) {
        val ringColor = if (hazardFlash) Color(0xFFFF6B6B) else Color.White
        drawRoundRect(
            color = ringColor.copy(alpha = if (hazardFlash) 0.85f else 0.55f * alpha),
            topLeft = Offset(topLeft.x - 1.5f, topLeft.y - 1.5f),
            size = Size(sizePx + 3f, sizePx + 3f),
            cornerRadius = CornerRadius(cornerRadiusPx + 1.5f, cornerRadiusPx + 1.5f)
        )
    }

    // Main body gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topLight, effectiveBase.copy(alpha = alpha), bottomDark),
            startY = topLeft.y,
            endY = topLeft.y + sizePx
        ),
        topLeft = topLeft,
        size = Size(sizePx, sizePx),
        cornerRadius = radius
    )

    // Top inner glossy bevel sheen
    val bevelHeight = (sizePx * 0.20f).coerceAtLeast(2.0f)
    val inset = (sizePx * 0.08f).coerceAtLeast(1.2f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f * alpha),
                Color.White.copy(alpha = 0.0f)
            ),
            startY = topLeft.y + inset * 0.5f,
            endY = topLeft.y + bevelHeight + inset
        ),
        topLeft = Offset(topLeft.x + inset, topLeft.y + inset * 0.5f),
        size = Size((sizePx - inset * 2f).coerceAtLeast(1f), bevelHeight),
        cornerRadius = CornerRadius(cornerRadiusPx * 0.7f, cornerRadiusPx * 0.7f)
    )

    // Bottom inner depth shade
    val shadeHeight = (sizePx * 0.14f).coerceAtLeast(1.8f)
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.24f * alpha),
        topLeft = Offset(topLeft.x + inset * 0.8f, topLeft.y + sizePx - shadeHeight - inset * 0.4f),
        size = Size((sizePx - inset * 1.6f).coerceAtLeast(1f), shadeHeight),
        cornerRadius = CornerRadius(cornerRadiusPx * 0.6f, cornerRadiusPx * 0.6f)
    )

    // Armored 2-hit steel shield bezel & diagonal X accent
    if (isArmored) {
        val steelColor = Color(0xFFE2E8F0).copy(alpha = 0.88f * alpha)
        val innerInset = (sizePx * 0.18f).coerceAtLeast(2.5f)
        val strokeW = (sizePx * 0.09f).coerceIn(1.5f, 3.4f)

        drawRoundRect(
            color = steelColor,
            topLeft = Offset(topLeft.x + strokeW * 0.5f, topLeft.y + strokeW * 0.5f),
            size = Size((sizePx - strokeW).coerceAtLeast(1f), (sizePx - strokeW).coerceAtLeast(1f)),
            cornerRadius = radius,
            style = Stroke(width = strokeW)
        )

        val diamond = Path().apply {
            val cx = topLeft.x + sizePx / 2f
            val cy = topLeft.y + sizePx / 2f
            val r = (sizePx / 2f - innerInset).coerceAtLeast(2.2f)
            moveTo(cx, cy - r * 0.72f)
            lineTo(cx + r * 0.72f, cy)
            lineTo(cx, cy + r * 0.72f)
            lineTo(cx - r * 0.72f, cy)
            close()
        }
        drawPath(
            path = diamond,
            color = Color.White.copy(alpha = 0.28f * alpha)
        )
        drawPath(
            path = diamond,
            color = steelColor.copy(alpha = 0.72f * alpha),
            style = Stroke(width = (sizePx * 0.055f).coerceIn(1.0f, 2.0f))
        )
    } else {
        // Crisp inner rim stroke for normal blocks
        drawRoundRect(
            color = if (glowStroke) {
                Color.White.copy(alpha = 0.90f * alpha)
            } else {
                Color.White.copy(alpha = 0.20f * alpha)
            },
            topLeft = Offset(topLeft.x + 0.75f, topLeft.y + 0.75f),
            size = Size((sizePx - 1.5f).coerceAtLeast(1f), (sizePx - 1.5f).coerceAtLeast(1f)),
            cornerRadius = radius,
            style = Stroke(width = if (glowStroke) 2.0f else 1.1f)
        )
    }
}
