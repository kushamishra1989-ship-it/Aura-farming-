package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DayChip
import com.example.data.Habit
import com.example.data.RankTier
import com.example.data.SeasonOutcome
import com.example.data.StarterHabitTemplate
import com.example.data.StarterHabitTemplates
import com.example.ui.AuraDashboardData
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidDualProgressBar
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidRankBadgePill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidGold
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TodayScreen(
    data: AuraDashboardData,
    selectedDateKey: String,
    togglingHabitIds: Set<String>,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (Habit, String) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    onDeleteHabit: (Habit) -> Unit,
    onAddStarter: (StarterHabitTemplate) -> Unit,
    onOpenRank: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val week = remember { DateUtils.buildRollingWeek() }
    val profile = data.profile
    val tier = profile?.rankTier ?: RankTier.OBSIDIAN
    val monthlyXp = profile?.monthlyXp ?: 0L
    val currentStreak = profile?.currentStreak ?: 0L
    val daysLeft = remember { DateUtils.daysRemainingInMonth() }

    val activeCount = data.habits.size
    val doneTodayCount = data.completedCountForDate(selectedDateKey)
    val dayCompletionFraction = if (activeCount > 0) doneTodayCount.toFloat() / activeCount.toFloat() else 0f

    val safeFromDemotion = monthlyXp >= tier.maintainXp
    val nextTier = tier.nextTier()
    val xpToHold = (tier.maintainXp - monthlyXp).coerceAtLeast(0L)
    val xpToPromote = tier.promoteXp?.let { (it - monthlyXp).coerceAtLeast(0L) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateUtils.formatMonthTitle(DateUtils.currentSeasonKey()).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextMuted,
                            letterSpacing = 1.6.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (selectedDateKey == DateUtils.todayKey()) "Today" else DateUtils.formatHeaderDate(selectedDateKey),
                        style = MaterialTheme.typography.displayMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LiquidRankBadgePill(
                    tier = tier,
                    xp = monthlyXp,
                    onClick = onOpenRank,
                    modifier = Modifier.testTag("today_rank_pill"),
                )
            }
        }

        // Last-month rollover banner (shown only if real previous season closed)
        if (profile?.lastOutcome == SeasonOutcome.DEMOTED || profile?.lastOutcome == SeasonOutcome.PROMOTED) {
            item {
                val isDemoted = profile.lastOutcome == SeasonOutcome.DEMOTED
                val accent = if (isDemoted) DangerRed else LiquidEmerald
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    tintColor = accent.copy(alpha = 0.14f),
                    glowColor = accent,
                    onClick = onOpenRank,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isDemoted) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                            contentDescription = profile.lastOutcome.label,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDemoted) "Season Reset · Rank Demoted" else "Season Reset · Promoted!",
                                style = MaterialTheme.typography.titleSmall.copy(color = accent),
                            )
                            Text(
                                text = if (isDemoted) {
                                    "You fell short last month. Rebuild XP now to reclaim your tier."
                                } else {
                                    "You climbed into ${tier.title}! Defend your target this month."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary.copy(alpha = 0.85f)),
                            )
                        }
                    }
                }
            }
        }

        // Day-wise rolling capsule strip
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(week, key = { it.dateKey }) { chip ->
                    DayGlassCapsule(
                        chip = chip,
                        isSelected = chip.dateKey == selectedDateKey,
                        completedCount = data.completedCountForDate(chip.dateKey),
                        totalHabits = activeCount,
                        accentColor = tier.glowColor,
                        onClick = { onSelectDate(chip.dateKey) },
                    )
                }
            }
        }

        // Hero Progress & Demotion Risk Glass Card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_hero_card"),
                cornerRadius = 28.dp,
                glowColor = tier.glowColor,
                contentPadding = PaddingValues(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Completion progress ring
                    Box(
                        modifier = Modifier.size(86.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val animProgress by animateFloatAsState(
                            targetValue = dayCompletionFraction,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
                            label = "day_ring",
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.12f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                            )
                            if (animProgress > 0.01f) {
                                drawArc(
                                    brush = tier.metalBrush,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animProgress,
                                    useCenter = false,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$doneTodayCount/$activeCount",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                ),
                            )
                            Text(
                                text = "DONE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatusChip(
                                icon = if (safeFromDemotion) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                                label = if (safeFromDemotion) "RANK SAFE" else "DROP RISK",
                                color = if (safeFromDemotion) LiquidEmerald else DangerRed,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = LiquidAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${currentStreak}d",
                                    style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = when {
                                !safeFromDemotion -> "$xpToHold XP to hold ${tier.title}"
                                nextTier != null && xpToPromote != null -> "$xpToPromote XP to ${nextTier.title}"
                                else -> "Defending ${tier.title} Crown"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                            ),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$daysLeft days left in season · +${data.xpForDate(selectedDateKey)} XP today",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LiquidDualProgressBar(
                    currentXp = monthlyXp,
                    maintainXp = tier.maintainXp,
                    promoteXp = tier.promoteXp,
                    tier = tier,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (tier.maintainXp > 0) "Hold line: ${tier.maintainXp} XP" else "Floor rank (no demotion)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (safeFromDemotion) TextMuted else DangerRed,
                        ),
                    )
                    Text(
                        text = tier.promoteXp?.let { "Promote: $it XP" } ?: "Max tier",
                        style = MaterialTheme.typography.labelSmall.copy(color = tier.glowColor),
                    )
                }
            }
        }

        // Section Header + Add Habit Glass Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Daily Habits",
                    style = MaterialTheme.typography.headlineMedium,
                )
                LiquidGlassButton(
                    onClick = onAddHabit,
                    style = LiquidButtonStyle.GLASS,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("add_habit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add habit",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (data.habits.isEmpty()) {
            item {
                EmptyHabitsState(
                    onCreateCustom = onAddHabit,
                    onPickStarter = onAddStarter,
                )
            }
        } else {
            items(data.habits, key = { it.id }) { habit ->
                val isCompleted = data.isCompleted(habit.id, selectedDateKey)
                val isBusy = habit.id in togglingHabitIds
                HabitGlassRow(
                    habit = habit,
                    isCompleted = isCompleted,
                    isBusy = isBusy,
                    week = week,
                    completedLogKeys = data.completedLogKeys,
                    onToggle = { onToggleHabit(habit, selectedDateKey) },
                    onEdit = { onEditHabit(habit) },
                    onDelete = { onDeleteHabit(habit) },
                )
            }
        }
    }
}

@Composable
private fun DayGlassCapsule(
    chip: DayChip,
    isSelected: Boolean,
    completedCount: Int,
    totalHabits: Int,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val allDone = totalHabits > 0 && completedCount >= totalHabits
    val someDone = completedCount > 0

    Column(
        modifier = Modifier
            .width(52.dp)
            .height(74.dp)
            .testTag("day_chip_${chip.dateKey}")
            .clip(RoundedCornerShape(20.dp))
            .background(
                when {
                    isSelected -> Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.24f), accentColor.copy(alpha = 0.22f))
                    )
                    else -> Brush.verticalGradient(
                        colors = listOf(Color(0xFF14171F).copy(alpha = 0.8f), Color(0xFF0A0C10).copy(alpha = 0.9f))
                    )
                }
            )
            .border(
                width = if (isSelected) 1.2.dp else 0.75.dp,
                color = when {
                    isSelected -> Color.White.copy(alpha = 0.72f)
                    chip.isToday -> accentColor.copy(alpha = 0.55f)
                    else -> Color.White.copy(alpha = 0.14f)
                },
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White.copy(alpha = 0.18f)),
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = chip.dayShort,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isSelected) TextPrimary else TextMuted,
                fontSize = 10.sp,
            ),
        )
        Text(
            text = chip.dayNumber,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isSelected || chip.isToday) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else TextSecondary,
            ),
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    when {
                        allDone -> LiquidEmerald
                        someDone -> accentColor
                        else -> Color.White.copy(alpha = 0.15f)
                    }
                )
        )
    }
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.16f))
            .border(0.75.dp, color.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
            ),
        )
    }
}

@Composable
private fun HabitGlassRow(
    habit: Habit,
    isCompleted: Boolean,
    isBusy: Boolean,
    week: List<DayChip>,
    completedLogKeys: Set<String>,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val accent = habit.accentEnum.color
    var menuExpanded by remember { mutableStateOf(false) }

    val checkInteraction = remember { MutableInteractionSource() }
    val checkPressed by checkInteraction.collectIsPressedAsState()
    val orbScale by animateFloatAsState(
        targetValue = if (checkPressed) 0.86f else if (isCompleted) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "check_orb_scale",
    )

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_${habit.id}"),
        cornerRadius = 22.dp,
        glowColor = if (isCompleted) accent else null,
        tintColor = if (isCompleted) accent.copy(alpha = 0.10f) else Color(0xFF141720),
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        onClick = {
            if (!isBusy) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Tactile Liquid Glass Check Orb (48dp touch target)
            Box(
                modifier = Modifier
                    .scale(orbScale)
                    .size(48.dp)
                    .testTag("habit_toggle_${habit.id}")
                    .clip(CircleShape)
                    .clickable(
                        enabled = !isBusy,
                        interactionSource = checkInteraction,
                        indication = ripple(bounded = false, color = accent),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggle()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCompleted) {
                                Brush.linearGradient(listOf(accent, Color.White.copy(alpha = 0.85f)))
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.12f), Color(0xFF0E1117))
                                )
                            }
                        )
                        .border(
                            width = if (isCompleted) 1.2.dp else 1.dp,
                            color = if (isCompleted) Color.White else accent.copy(alpha = 0.65f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isBusy -> CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = if (isCompleted) OledBlack else TextPrimary,
                        )
                        isCompleted -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = OledBlack,
                            modifier = Modifier.size(20.dp),
                        )
                        else -> Icon(
                            imageVector = Icons.Outlined.Circle,
                            contentDescription = "Mark complete",
                            tint = Color.Transparent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (isCompleted) TextSecondary else TextPrimary,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${habit.categoryEnum.label} · +${habit.xpValue} XP",
                        style = MaterialTheme.typography.labelSmall.copy(color = accent.copy(alpha = 0.92f)),
                    )
                    // 7-day mini completion dots
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.take(6).forEach { chip ->
                            val done = completedLogKeys.contains("${habit.id}_${chip.dateKey}")
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (done) accent else Color.White.copy(alpha = 0.16f))
                            )
                        }
                    }
                }
            }

            Box {
                LiquidGlassIconButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = "Habit options",
                    onClick = { menuExpanded = true },
                    tint = TextSecondary,
                    modifier = Modifier.testTag("habit_menu_${habit.id}"),
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = GlassElevated,
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit habit", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = TextPrimary) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = DangerRed) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = DangerRed) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHabitsState(
    onCreateCustom: () -> Unit,
    onPickStarter: (StarterHabitTemplate) -> Unit,
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        glowColor = LiquidGold,
        contentPadding = PaddingValues(22.dp),
    ) {
        Text(
            text = "Start your daily stack",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add custom habits or tap a quick template below to begin earning monthly Rank XP.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StarterHabitTemplates.forEach { template ->
                LiquidGlassButton(
                    onClick = { onPickStarter(template) },
                    style = LiquidButtonStyle.ACCENT,
                    accentColor = template.accent.color,
                    shimmer = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("starter_${template.title.lowercase().replace(' ', '_')}"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = template.title,
                            style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                        )
                        Text(
                            text = "+${template.difficulty.defaultXp} XP",
                            style = MaterialTheme.typography.labelMedium.copy(color = template.accent.color),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        LiquidGlassButton(
            onClick = onCreateCustom,
            style = LiquidButtonStyle.PEARL,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("empty_create_habit_button"),
        ) {
            Icon(Icons.Rounded.Add, null, tint = OledBlack, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Create Custom Habit",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = OledBlack,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}
