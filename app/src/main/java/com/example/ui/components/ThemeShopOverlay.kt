package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BlockThemeSpec
import com.example.game.BlockThemes
import com.example.game.UnlockType
import com.example.ui.theme.BoardFrame
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PlayGradientEnd
import com.example.ui.theme.PlayGradientStart
import com.example.ui.theme.ScrimDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ThemeShopOverlay(
    visible: Boolean,
    coins: Int,
    highestLevel: Int,
    unlockedThemeIds: Set<String>,
    selectedThemeId: String,
    flashThemeId: String?,
    onSelectOrUnlock: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (visible) {
        BackHandler(onBack = onClose)
    }

    val unlockedCount = remember(unlockedThemeIds, highestLevel) {
        BlockThemes.all.count { BlockThemes.isUnlocked(it, unlockedThemeIds, highestLevel) }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScrimDark)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = scaleOut(targetScale = 0.92f) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 28.dp)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(0.86f)
                        .shadow(28.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(BoardFrame)
                        .border(1.dp, GlassCardBorder, RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("theme_shop_modal")
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(PlayGradientStart.copy(alpha = 0.16f))
                                    .border(1.dp, PlayGradientStart.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = PlayGradientStart,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_themes_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GlassCardBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.label_themes_unlocked_count,
                                                unlockedCount,
                                                BlockThemes.all.size
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.label_themes_subtitle),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = TextSecondary
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("theme_shop_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.label_close),
                                tint = TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Balances row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(GoldAccent.copy(alpha = 0.14f))
                                .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("shop_coins_balance"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = stringResource(R.string.cd_coins),
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = coins.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = GoldAccent
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(PlayGradientStart.copy(alpha = 0.14f))
                                .border(1.dp, PlayGradientStart.copy(alpha = 0.4f), RoundedCornerShape(50.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = PlayGradientStart,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_best_level, highestLevel),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PlayGradientStart
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // 2-column grid of 10 Theme Cards
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(BlockThemes.all, key = { it.id }) { theme ->
                            val isUnlocked = BlockThemes.isUnlocked(theme, unlockedThemeIds, highestLevel)
                            val isEquipped = selectedThemeId == theme.id
                            val canAfford = theme.unlockType == UnlockType.COINS && coins >= theme.coinCost
                            val isFlashing = flashThemeId == theme.id

                            ThemeCard(
                                theme = theme,
                                isUnlocked = isUnlocked,
                                isEquipped = isEquipped,
                                canAfford = canAfford,
                                isFlashing = isFlashing,
                                coins = coins,
                                onClick = { onSelectOrUnlock(theme.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: BlockThemeSpec,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    isFlashing: Boolean,
    coins: Int,
    onClick: () -> Unit
) {
    val borderColor = when {
        isFlashing -> GoldAccent
        isEquipped -> theme.accentColor
        !isUnlocked && canAfford -> GoldAccent.copy(alpha = 0.72f)
        else -> GlassCardBorder
    }
    val borderWidth = if (isEquipped || isFlashing) 2.dp else 1.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(theme.boardFrameTop.copy(alpha = 0.85f), Color(0xFF141B2D))
                )
            )
            .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .padding(10.dp)
            .testTag("theme_card_${theme.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live mini-board swatch preview using the real block renderer
        ThemeMiniPreview(
            theme = theme,
            isLocked = !isUnlocked,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = theme.displayName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Action / Status Pill
        when {
            isFlashing -> {
                PillBadge(
                    text = stringResource(R.string.label_theme_unlocked_badge),
                    bgBrush = Brush.horizontalGradient(listOf(GoldAccent, PlayGradientStart)),
                    contentColor = Color(0xFF0A0E1A),
                    icon = Icons.Rounded.CheckCircle
                )
            }

            isEquipped -> {
                PillBadge(
                    text = stringResource(R.string.label_theme_equipped),
                    bgColor = theme.accentColor.copy(alpha = 0.22f),
                    contentColor = theme.accentColor,
                    icon = Icons.Rounded.CheckCircle
                )
            }

            isUnlocked -> {
                PillBadge(
                    text = stringResource(R.string.label_theme_equip),
                    bgBrush = Brush.horizontalGradient(listOf(PlayGradientStart, PlayGradientEnd)),
                    contentColor = TextPrimary,
                    icon = null
                )
            }

            theme.unlockType == UnlockType.LEVEL -> {
                PillBadge(
                    text = stringResource(R.string.label_theme_level_req, theme.requiredLevel),
                    bgColor = Color.White.copy(alpha = 0.10f),
                    contentColor = TextSecondary,
                    icon = Icons.Rounded.Lock
                )
            }

            else -> {
                val missing = (theme.coinCost - coins).coerceAtLeast(0)
                if (canAfford) {
                    PillBadge(
                        text = stringResource(R.string.label_theme_coins_req, theme.coinCost),
                        bgBrush = Brush.horizontalGradient(listOf(GoldAccent, Color(0xFFFF9F1C))),
                        contentColor = Color(0xFF1A1304),
                        icon = Icons.Rounded.MonetizationOn
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PillBadge(
                            text = stringResource(R.string.label_theme_coins_req, theme.coinCost),
                            bgColor = Color.White.copy(alpha = 0.08f),
                            contentColor = GoldAccent.copy(alpha = 0.72f),
                            icon = Icons.Rounded.Lock
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.label_need_more_coins, missing),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.1.sp
                            ),
                            color = TextSecondary.copy(alpha = 0.75f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillBadge(
    text: String,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    bgColor: Color? = null,
    bgBrush: Brush? = null
) {
    val bgModifier = when {
        bgBrush != null -> Modifier.background(bgBrush)
        bgColor != null -> Modifier.background(bgColor)
        else -> Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(bgModifier)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.size(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemeMiniPreview(
    theme: BlockThemeSpec,
    isLocked: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val cornerPx = with(density) { 4.dp.toPx() }
    val gapPx = with(density) { 3.dp.toPx() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(listOf(theme.bgTop, theme.bgBottom))
            )
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(6.dp)
            .alpha(if (isLocked) 0.78f else 1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw a crisp 5x2 mini sample grid showcasing theme's exact palette
            val cols = 5
            val rows = 2
            val cellW = (size.width - (cols - 1) * gapPx) / cols
            val cellH = (size.height - (rows - 1) * gapPx) / rows
            val cellSize = minOf(cellW, cellH)
            val totalW = cols * cellSize + (cols - 1) * gapPx
            val totalH = rows * cellSize + (rows - 1) * gapPx
            val startX = (size.width - totalW) / 2f
            val startY = (size.height - totalH) / 2f

            val sampleColors = listOf(
                listOf(0, 1, null, 2, 3),
                listOf(4, null, 5, 6, 7)
            )

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val topLeft = Offset(
                        x = startX + c * (cellSize + gapPx),
                        y = startY + r * (cellSize + gapPx)
                    )
                    val colorIdx = sampleColors[r][c]
                    if (colorIdx != null) {
                        drawGlossyBlock(
                            topLeft = topLeft,
                            sizePx = cellSize,
                            baseColor = theme.palette[colorIdx % theme.palette.size],
                            cornerRadiusPx = cornerPx,
                            glowStroke = theme.isNeonStyle,
                            isNeonStyle = theme.isNeonStyle,
                            isMetallicStyle = theme.isMetallicStyle,
                            emptyTop = theme.cellEmptyTop,
                            emptyBottom = theme.cellEmptyBottom
                        )
                    } else {
                        drawEmptyCell(
                            topLeft = topLeft,
                            sizePx = cellSize,
                            cornerRadiusPx = cornerPx,
                            emptyTop = theme.cellEmptyTop,
                            emptyBottom = theme.cellEmptyBottom
                        )
                    }
                }
            }
        }
    }
}
