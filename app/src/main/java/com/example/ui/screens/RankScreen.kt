package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.RankTier
import com.example.data.SeasonOutcome
import com.example.data.SeasonRecord
import com.example.ui.AuraDashboardData
import com.example.ui.components.LiquidDualProgressBar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ShinyRankMedallion
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RankScreen(
    data: AuraDashboardData,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val profile = data.profile
    val currentTier = profile?.rankTier ?: RankTier.OBSIDIAN
    val highestTier = profile?.highestRankTier ?: currentTier
    val monthlyXp = profile?.monthlyXp ?: 0L
    val daysLeft = remember { DateUtils.daysRemainingInMonth() }
    val nextTier = currentTier.nextTier()
    val maxScale = (currentTier.promoteXp ?: (currentTier.maintainXp * 1.4f).toInt()).coerceAtLeast(100)
    val ringProgress = (monthlyXp.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f)
    val isSafe = monthlyXp >= currentTier.maintainXp

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Shiny Rank Showcase Header
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "SEASON · ${DateUtils.formatMonthTitle(DateUtils.currentSeasonKey()).uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextMuted,
                        letterSpacing = 1.6.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(14.dp))

                ShinyRankMedallion(
                    tier = currentTier,
                    size = 212.dp,
                    progress = ringProgress,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = currentTier.title.uppercase(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        brush = currentTier.metalBrush,
                        letterSpacing = 2.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$monthlyXp XP this month  ·  Peak: ${highestTier.title}",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary),
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Monthly Demotion & Promotion Stakes Card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                glowColor = if (isSafe) currentTier.glowColor else DangerRed,
                contentPadding = PaddingValues(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Monthly Stakes",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "$daysLeft days left",
                        style = MaterialTheme.typography.labelMedium.copy(color = LiquidAmber),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LiquidDualProgressBar(
                    currentXp = monthlyXp,
                    maintainXp = currentTier.maintainXp,
                    promoteXp = currentTier.promoteXp,
                    tier = currentTier,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StakeMetricBox(
                        label = "HOLD LINE",
                        value = "${currentTier.maintainXp} XP",
                        icon = if (isSafe) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                        accent = if (isSafe) LiquidEmerald else DangerRed,
                        modifier = Modifier.weight(1f),
                    )
                    StakeMetricBox(
                        label = if (nextTier != null) "NEXT: ${nextTier.title.uppercase()}" else "CROWN",
                        value = currentTier.promoteXp?.let { "$it XP" } ?: "MAX",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = currentTier.glowColor,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (currentTier == RankTier.OBSIDIAN) {
                        "Obsidian is the foundation rank. Earn 250 XP this month to ignite Bronze."
                    } else if (isSafe) {
                        "Protected! You've cleared ${currentTier.title}'s monthly requirement and won't demote when the month ends."
                    } else {
                        "At risk of dropping to ${currentTier.previousTier().title} on the 1st. Earn ${(currentTier.maintainXp - monthlyXp).coerceAtLeast(0)} more XP to hold."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isSafe) TextSecondary else Color(0xFFFFB4C2),
                        lineHeight = 18.sp,
                    ),
                )
            }
        }

        // All 6 Tiers Metallic Ladder
        item {
            Text(
                text = "Rank Ladder",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        items(RankTier.entries.reversed(), key = { it.name }) { tier ->
            val isCurrent = tier == currentTier
            val isUnlocked = tier.ordinal <= currentTier.ordinal
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                glowColor = if (isCurrent) tier.glowColor else null,
                tintColor = if (isCurrent) tier.glowColor.copy(alpha = 0.14f) else Color(0xFF11141B),
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tier.metalBrush)
                            .border(
                                width = if (isCurrent) 2.dp else 1.dp,
                                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isUnlocked) {
                            Text(
                                text = "${tier.level}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color(0xFF0A0C10),
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked tier",
                                tint = Color(0xFF0A0C10).copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tier.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    brush = tier.metalBrush,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tier.glowColor.copy(alpha = 0.22f))
                                        .border(0.75.dp, tier.glowColor, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "CURRENT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = TextPrimary,
                                            fontSize = 9.sp,
                                        ),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tier.summary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        // Season Archive
        if (data.seasons.isNotEmpty()) {
            item {
                Text(
                    text = "Season Archive",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(data.seasons, key = { it.seasonKey }) { season ->
                SeasonHistoryRow(season)
            }
        }
    }
}

@Composable
private fun StakeMetricBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = accent),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
        )
    }
}

@Composable
private fun SeasonHistoryRow(season: SeasonRecord) {
    val outcomeColor = when (season.outcomeEnum) {
        SeasonOutcome.PROMOTED -> LiquidEmerald
        SeasonOutcome.DEMOTED -> DangerRed
        SeasonOutcome.HELD -> TextSecondary
        else -> LiquidAmber
    }
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = DateUtils.formatMonthTitle(season.seasonKey),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${season.startTier.title} → ${season.endTier.title}  ·  ${season.xpEarned} XP",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(outcomeColor.copy(alpha = 0.16f))
                    .border(0.75.dp, outcomeColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = when (season.outcomeEnum) {
                        SeasonOutcome.PROMOTED -> Icons.Rounded.TrendingUp
                        SeasonOutcome.DEMOTED -> Icons.Rounded.TrendingDown
                        else -> Icons.Rounded.Shield
                    },
                    contentDescription = season.outcomeEnum.label,
                    tint = outcomeColor,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = season.outcomeEnum.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(color = outcomeColor),
                )
            }
        }
    }
}
