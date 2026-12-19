package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RankTier
import com.example.ui.theme.GlassBase
import com.example.ui.theme.GlassBorderBottom
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassBorderTop
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidWhite
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color = GlassSurface,
    glowColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "glass_card_scale",
    )

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            if (isPressed) Color.White.copy(alpha = 0.55f) else GlassBorderTop,
            GlassBorderMid,
            glowColor?.copy(alpha = 0.35f) ?: GlassBorderBottom,
        ),
        start = Offset.Zero,
        end = Offset(600f, 600f),
    )

    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.11f),
            tintColor.copy(alpha = 0.78f),
            GlassBase.copy(alpha = 0.88f),
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(fillBrush)
            .then(
                if (glowColor != null) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor.copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.15f),
                                radius = size.maxDimension * 0.75f,
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                // Subtle top specular meniscus highlight (iOS liquid glass edge)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.42f),
                            Color.Transparent,
                        )
                    ),
                    start = Offset(size.width * 0.12f, 1.dp.toPx()),
                    end = Offset(size.width * 0.88f, 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .border(width = 0.9.dp, brush = rimBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White.copy(alpha = 0.18f)),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

enum class LiquidButtonStyle {
    PEARL,   // Bright glossy frosted white liquid button (primary CTA)
    GLASS,   // Dark smoked translucent glass button
    ACCENT,  // Tinted glossy liquid glass with specular sweep
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: LiquidButtonStyle = LiquidButtonStyle.GLASS,
    accentColor: Color = LiquidWhite,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    shimmer: Boolean = true,
    shape: Shape = RoundedCornerShape(999.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "liquid_btn_scale",
    )

    val shimmerTransition = rememberInfiniteTransition(label = "liquid_shimmer")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_x",
    )

    val fillBrush = when (style) {
        LiquidButtonStyle.PEARL -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.92f else 1f),
                Color(0xFFDDE5F0).copy(alpha = if (isPressed) 0.85f else 0.94f),
            )
        )
        LiquidButtonStyle.ACCENT -> Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isPressed) 0.45f else 0.34f),
                accentColor.copy(alpha = if (isPressed) 0.24f else 0.16f),
                Color(0xFF0A0D12).copy(alpha = 0.85f),
            )
        )
        LiquidButtonStyle.GLASS -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.28f else 0.18f),
                Color(0xFF1A1F29).copy(alpha = 0.72f),
                Color(0xFF0B0D12).copy(alpha = 0.88f),
            )
        )
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            when (style) {
                LiquidButtonStyle.PEARL -> Color.White
                LiquidButtonStyle.ACCENT -> accentColor.copy(alpha = 0.95f)
                LiquidButtonStyle.GLASS -> Color.White.copy(alpha = if (isPressed) 0.72f else 0.48f)
            },
            Color.White.copy(alpha = 0.14f),
            when (style) {
                LiquidButtonStyle.PEARL -> Color(0xFFB8C7D9)
                LiquidButtonStyle.ACCENT -> accentColor.copy(alpha = 0.45f)
                LiquidButtonStyle.GLASS -> Color.White.copy(alpha = 0.28f)
            },
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.5f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clip(shape)
            .background(fillBrush)
            .drawWithContent {
                drawContent()
                if (shimmer && enabled && !isLoading) {
                    val x = size.width * shimmerProgress
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (style == LiquidButtonStyle.PEARL) 0.48f else 0.20f),
                                Color.Transparent,
                            ),
                            start = Offset(x - size.height, 0f),
                            end = Offset(x + size.height * 0.4f, size.height),
                        ),
                        blendMode = BlendMode.SrcOver,
                    )
                }
                // Liquid top highlight bead
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.65f),
                            Color.Transparent,
                        )
                    ),
                    start = Offset(size.width * 0.18f, 1.dp.toPx()),
                    end = Offset(size.width * 0.82f, 1.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = ripple(color = if (style == LiquidButtonStyle.PEARL) OledBlack.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.22f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = if (style == LiquidButtonStyle.PEARL) OledBlack else TextPrimary,
            )
        } else {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    accentGlow: Color? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_icon_scale",
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(48.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        (accentGlow ?: Color.White).copy(alpha = if (isPressed) 0.30f else 0.16f),
                        Color(0xFF10131A).copy(alpha = 0.85f),
                    )
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        (accentGlow ?: Color.White).copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.12f),
                        (accentGlow ?: Color.White).copy(alpha = 0.25f),
                    )
                ),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.2f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun LiquidRankBadgePill(
    tier: RankTier,
    xp: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "badge_pill_scale",
    )

    Box(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        tier.glowColor.copy(alpha = 0.22f),
                        Color(0xFF12151D).copy(alpha = 0.88f),
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = tier.metalBrush,
                shape = RoundedCornerShape(999.dp),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = tier.glowColor.copy(alpha = 0.3f)),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(tier.metalBrush)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tier.title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    brush = tier.metalBrush,
                    letterSpacing = 1.0.sp,
                ),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${xp} XP",
                style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary.copy(alpha = 0.85f)),
            )
        }
    }
}

@Composable
fun ShinyRankMedallion(
    tier: RankTier,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    progress: Float = 0.5f,
) {
    val infinite = rememberInfiniteTransition(label = "medallion_anim")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "halo_rotation",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aura_pulse",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "ring_progress",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        // Ambient radial metallic aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tier.glowColor.copy(alpha = 0.36f),
                        tier.glowColor.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    radius = (this.size.minDimension * 0.52f) * pulse,
                )
            )
            // Outer rotating specular ring
            rotate(degrees = sweepAngle) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            tier.glowColor.copy(alpha = 0.78f),
                            Color.White.copy(alpha = 0.95f),
                            Color.Transparent,
                            Color.Transparent,
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                    size = Size(this.size.width - 8.dp.toPx(), this.size.height - 8.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // Progress track ring
            val inset = 11.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                brush = tier.metalBrush,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Generated 3D metallic medallion tinted delicately toward the active tier
        Box(
            modifier = Modifier
                .size(size * 0.74f)
                .clip(CircleShape)
                .border(1.dp, tier.glowColor.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_rank_emblem_1797641957905),
                contentDescription = "${tier.title} rank emblem",
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(tier.glowColor.copy(alpha = 0.24f), BlendMode.SrcAtop),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

data class NavDestination(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
fun LiquidGlassNavBar(
    destinations: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF212530).copy(alpha = 0.88f),
                            Color(0xFF0A0C10).copy(alpha = 0.94f),
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.08f),
                            accentColor.copy(alpha = 0.34f),
                        )
                    ),
                    shape = RoundedCornerShape(999.dp),
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, dest ->
                val selected = index == selectedIndex
                val bgAlpha by animateFloatAsState(
                    targetValue = if (selected) 0.20f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "nav_pill_alpha",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) TextPrimary else TextMuted,
                    label = "nav_content_color",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("nav_${dest.id}")
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = bgAlpha + 0.08f),
                                        accentColor.copy(alpha = bgAlpha * 0.6f),
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 0.75.dp,
                                    color = Color.White.copy(alpha = 0.34f),
                                    shape = RoundedCornerShape(999.dp),
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            indication = ripple(color = Color.White.copy(alpha = 0.16f)),
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { onSelect(index) },
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.icon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = contentColor,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.3.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassNavRail(
    destinations: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(vertical = 24.dp, horizontal = 12.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1D212B).copy(alpha = 0.88f),
                        Color(0xFF0A0C10).copy(alpha = 0.94f),
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.10f))
                ),
                shape = RoundedCornerShape(32.dp),
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 56.dp)
                    .testTag("rail_${dest.id}")
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (selected) accentColor.copy(alpha = 0.22f) else Color.Transparent
                    )
                    .then(
                        if (selected) {
                            Modifier.border(0.8.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(20.dp))
                        } else {
                            Modifier
                        }
                    )
                    .clickable(onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                        contentDescription = dest.label,
                        tint = if (selected) TextPrimary else TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (selected) TextPrimary else TextMuted,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidDualProgressBar(
    currentXp: Long,
    maintainXp: Int,
    promoteXp: Int?,
    tier: RankTier,
    modifier: Modifier = Modifier,
) {
    val maxScale = (promoteXp ?: (maintainXp * 1.4f).toInt()).coerceAtLeast(100)
    val fillFraction by animateFloatAsState(
        targetValue = (currentXp.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "xp_bar_fill",
    )
    val maintainFraction = (maintainXp.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        // Smoked glass track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            cornerRadius = radius,
        )
        // Filled metallic liquid bar
        if (fillFraction > 0.01f) {
            val fillWidth = (size.width * fillFraction).coerceAtLeast(size.height)
            drawRoundRect(
                brush = tier.metalBrush,
                size = Size(fillWidth, size.height),
                cornerRadius = radius,
            )
            // Top glossy specular strip
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(3.dp.toPx(), 2.dp.toPx()),
                size = Size((fillWidth - 6.dp.toPx()).coerceAtLeast(0f), size.height * 0.28f),
                cornerRadius = radius,
            )
        }
        // Demotion safety threshold marker
        if (maintainXp > 0) {
            val markerX = size.width * maintainFraction
            drawLine(
                color = Color(0xFFFF6B8B),
                start = Offset(markerX, -2.dp.toPx()),
                end = Offset(markerX, size.height + 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
