package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.RankTier
import com.example.ui.AuraDashboardData
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HistoryScreen(
    data: AuraDashboardData,
    selectedMonthKey: String,
    selectedDateKey: String,
    userEmail: String?,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tier = data.profile?.rankTier ?: RankTier.OBSIDIAN
    val (leadingEmpty, monthDays) = remember(selectedMonthKey) {
        DateUtils.buildMonthDays(selectedMonthKey)
    }
    val monthLogs = remember(data.logs, selectedMonthKey) {
        data.logs.filter { it.completed && it.seasonKey == selectedMonthKey }
    }
    val monthXp = remember(monthLogs) { monthLogs.sumOf { it.xpEarned } }
    val selectedDayLogs = remember(data.logs, selectedDateKey) {
        data.logs.filter { it.completed && it.dateKey == selectedDateKey }
    }
    val habitTitleById = remember(data.habits) {
        data.habits.associateBy { it.id }
    }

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
        // Header + Month Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "MONTHLY LOG",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    )
                    Text(
                        text = DateUtils.formatMonthTitle(selectedMonthKey),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        onClick = { onShiftMonth(-1) },
                        modifier = Modifier.testTag("history_prev_month"),
                    )
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month",
                        onClick = { onShiftMonth(1) },
                        modifier = Modifier.testTag("history_next_month"),
                    )
                }
            }
        }

        // Day-Wise Heatmap Calendar Card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                glowColor = tier.glowColor,
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${monthLogs.size} check-ins",
                        style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                    )
                    Text(
                        text = "+$monthXp XP earned",
                        style = MaterialTheme.typography.labelMedium.copy(color = tier.glowColor),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { letter ->
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                val cells: List<String?> = List(leadingEmpty) { null } + monthDays
                val rows = cells.chunked(7)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            row.forEach { dateKey ->
                                if (dateKey == null) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val count = monthLogs.count { it.dateKey == dateKey }
                                    val total = data.habits.size.coerceAtLeast(1)
                                    val intensity = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    val isSelected = dateKey == selectedDateKey
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    count == 0 -> Color.White.copy(alpha = 0.05f)
                                                    else -> tier.glowColor.copy(alpha = 0.22f + intensity * 0.58f)
                                                }
                                            )
                                            .border(
                                                width = if (isSelected) 1.5.dp else 0.6.dp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .clickable { onSelectDate(dateKey) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = dateKey.takeLast(2).trimStart('0').ifEmpty { "0" },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (count > 0 && intensity > 0.5f) Color(0xFF0A0C10) else TextPrimary.copy(alpha = 0.85f),
                                                fontWeight = if (isSelected || count > 0) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                        )
                                    }
                                }
                            }
                            if (row.size < 7) {
                                repeat(7 - row.size) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Breakdown
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                Text(
                    text = DateUtils.formatHeaderDate(selectedDateKey),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (selectedDayLogs.isEmpty()) {
                    Text(
                        text = "No completed habits logged on this day.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedDayLogs.forEach { log ->
                            val habit = habitTitleById[log.habitId]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Done",
                                        tint = habit?.accentEnum?.color ?: LiquidEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = habit?.title ?: "Completed habit",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                    )
                                }
                                Text(
                                    text = "+${log.xpEarned} XP",
                                    style = MaterialTheme.typography.labelSmall.copy(color = LiquidEmerald),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Per-Habit Consistency Breakdown
        if (data.habits.isNotEmpty()) {
            item {
                Text(
                    text = "Habit Consistency",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(data.habits, key = { it.id }) { habit ->
                val count = monthLogs.count { it.habitId == habit.id }
                val pct = (count.toFloat() / monthDays.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(habit.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "$count days · ${(pct * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(color = habit.accentEnum.color),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(pct)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(habit.accentEnum.color)
                        )
                    }
                }
            }
        }

        // Account & Sign Out
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Account", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = data.profile?.displayName ?: "Aura Member",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = userEmail ?: "Google Account",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                LiquidGlassButton(
                    onClick = onSignOut,
                    style = LiquidButtonStyle.ACCENT,
                    accentColor = DangerRed,
                    shimmer = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = Color(0xFFFFB4C2), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFFFFB4C2)),
                    )
                }
            }
        }
    }
}
