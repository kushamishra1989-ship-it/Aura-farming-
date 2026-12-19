package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BronzeMetalBrush
import com.example.ui.theme.GoldMetalBrush
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidGold
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidSilver
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.MythicMetalBrush
import com.example.ui.theme.ObsidianMetalBrush
import com.example.ui.theme.PlatinumMetalBrush
import com.example.ui.theme.SilverMetalBrush
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class RankTier(
    val title: String,
    val level: Int,
    val maintainXp: Int,
    val promoteXp: Int?,
    val glowColor: Color,
    val metalBrush: Brush,
    val summary: String,
) {
    OBSIDIAN(
        title = "Obsidian",
        level = 1,
        maintainXp = 0,
        promoteXp = 250,
        glowColor = Color(0xFF94A3B8),
        metalBrush = ObsidianMetalBrush,
        summary = "Foundation tier. Floor rank — cannot demote lower.",
    ),
    BRONZE(
        title = "Bronze",
        level = 2,
        maintainXp = 180,
        promoteXp = 500,
        glowColor = Color(0xFFE6A57E),
        metalBrush = BronzeMetalBrush,
        summary = "Forged discipline. Earn 180 XP/mo to avoid dropping.",
    ),
    SILVER(
        title = "Silver",
        level = 3,
        maintainXp = 360,
        promoteXp = 800,
        glowColor = Color(0xFFE2E8F0),
        metalBrush = SilverMetalBrush,
        summary = "Liquid chrome consistency. Hold 360 XP/mo to stay.",
    ),
    GOLD(
        title = "Gold",
        level = 4,
        maintainXp = 600,
        promoteXp = 1150,
        glowColor = Color(0xFFFFD86B),
        metalBrush = GoldMetalBrush,
        summary = "Elite daily cadence. Earn 600 XP/mo or fall to Silver.",
    ),
    PLATINUM(
        title = "Platinum",
        level = 5,
        maintainXp = 900,
        promoteXp = 1550,
        glowColor = Color(0xFF8ECAE6),
        metalBrush = PlatinumMetalBrush,
        summary = "Iridescent precision. 900 XP/mo minimum each season.",
    ),
    MYTHIC(
        title = "Mythic",
        level = 6,
        maintainXp = 1250,
        promoteXp = null,
        glowColor = Color(0xFF7DF9FF),
        metalBrush = MythicMetalBrush,
        summary = "Apex mastery. Earn 1250 XP/mo to defend the crown.",
    );

    fun nextTier(): RankTier? = entries.getOrNull(ordinal + 1)
    fun previousTier(): RankTier = entries.getOrNull(ordinal - 1) ?: OBSIDIAN

    companion object {
        fun fromRaw(raw: String?): RankTier =
            entries.firstOrNull { it.name == raw } ?: OBSIDIAN
    }
}

enum class HabitCategory(val label: String) {
    MIND("Mind"),
    BODY("Body"),
    FOCUS("Focus"),
    CRAFT("Craft"),
    HEALTH("Health"),
    CUSTOM("Custom");

    companion object {
        fun fromRaw(raw: String?): HabitCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class HabitDifficulty(val label: String, val defaultXp: Int) {
    LIGHT("Light", 15),
    CORE("Core", 25),
    ELITE("Elite", 40);

    companion object {
        fun fromRaw(raw: String?): HabitDifficulty =
            entries.firstOrNull { it.name == raw } ?: CORE
    }
}

enum class HabitAccent(val label: String, val color: Color) {
    SILVER("Chrome", LiquidSilver),
    CYAN("Ice", LiquidCyan),
    GOLD("Gold", LiquidGold),
    EMERALD("Mint", LiquidEmerald),
    VIOLET("Iris", LiquidViolet),
    ROSE("Rose", LiquidRose);

    companion object {
        fun fromRaw(raw: String?): HabitAccent =
            entries.firstOrNull { it.name == raw } ?: SILVER
    }
}

enum class SeasonOutcome(val label: String) {
    NONE("New"),
    ACTIVE("Active"),
    PROMOTED("Promoted"),
    HELD("Held"),
    DEMOTED("Demoted");

    companion object {
        fun fromRaw(raw: String?): SeasonOutcome =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val currentRank: String = RankTier.OBSIDIAN.name,
    val highestRank: String = RankTier.OBSIDIAN.name,
    val currentSeasonKey: String = DateUtils.currentSeasonKey(),
    val monthlyXp: Long = 0L,
    val totalCompletions: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val lastActiveDate: String? = null,
    val lastSeasonOutcome: String = SeasonOutcome.NONE.name,
    val lastSeasonKey: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val rankTier: RankTier get() = RankTier.fromRaw(currentRank)
    val highestRankTier: RankTier get() = RankTier.fromRaw(highestRank)
    val lastOutcome: SeasonOutcome get() = SeasonOutcome.fromRaw(lastSeasonOutcome)
}

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = HabitCategory.FOCUS.name,
    val difficulty: String = HabitDifficulty.CORE.name,
    val xpValue: Long = 25L,
    val accentKey: String = HabitAccent.CYAN.name,
    val targetPerWeek: Long = 7L,
    val archived: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: HabitCategory get() = HabitCategory.fromRaw(category)
    val difficultyEnum: HabitDifficulty get() = HabitDifficulty.fromRaw(difficulty)
    val accentEnum: HabitAccent get() = HabitAccent.fromRaw(accentKey)
}

@Keep
@IgnoreExtraProperties
data class HabitLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dateKey: String = "",
    val seasonKey: String = "",
    val xpEarned: Long = 25L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SeasonRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seasonKey: String = "",
    val startingRank: String = RankTier.OBSIDIAN.name,
    val endingRank: String = RankTier.OBSIDIAN.name,
    val outcome: String = SeasonOutcome.ACTIVE.name,
    val xpEarned: Long = 0L,
    val completions: Long = 0L,
    val targetXp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val startTier: RankTier get() = RankTier.fromRaw(startingRank)
    val endTier: RankTier get() = RankTier.fromRaw(endingRank)
    val outcomeEnum: SeasonOutcome get() = SeasonOutcome.fromRaw(outcome)
}

data class StarterHabitTemplate(
    val title: String,
    val category: HabitCategory,
    val difficulty: HabitDifficulty,
    val accent: HabitAccent,
    val targetPerWeek: Int = 7,
)

val StarterHabitTemplates = listOf(
    StarterHabitTemplate("Deep Focus 60m", HabitCategory.FOCUS, HabitDifficulty.ELITE, HabitAccent.CYAN, 6),
    StarterHabitTemplate("Morning Movement", HabitCategory.BODY, HabitDifficulty.CORE, HabitAccent.EMERALD, 6),
    StarterHabitTemplate("Read 20 Pages", HabitCategory.MIND, HabitDifficulty.CORE, HabitAccent.GOLD, 7),
    StarterHabitTemplate("Hydrate 2.5L", HabitCategory.HEALTH, HabitDifficulty.LIGHT, HabitAccent.SILVER, 7),
)

data class DayChip(
    val dateKey: String,
    val seasonKey: String,
    val dayShort: String,
    val dayNumber: String,
    val isToday: Boolean,
)

data class SeasonEvaluation(
    val newRank: RankTier,
    val outcome: SeasonOutcome,
)

object RankEngine {
    fun evaluateMonthEnd(startingRank: RankTier, earnedXp: Long): SeasonEvaluation {
        val next = startingRank.nextTier()
        val promoteTarget = startingRank.promoteXp
        return when {
            next != null && promoteTarget != null && earnedXp >= promoteTarget ->
                SeasonEvaluation(newRank = next, outcome = SeasonOutcome.PROMOTED)
            earnedXp >= startingRank.maintainXp ->
                SeasonEvaluation(newRank = startingRank, outcome = SeasonOutcome.HELD)
            startingRank == RankTier.OBSIDIAN ->
                SeasonEvaluation(newRank = RankTier.OBSIDIAN, outcome = SeasonOutcome.HELD)
            else ->
                SeasonEvaluation(newRank = startingRank.previousTier(), outcome = SeasonOutcome.DEMOTED)
        }
    }

    fun calculateStreak(completedDateKeys: Set<String>, todayKey: String = DateUtils.todayKey()): Int {
        if (completedDateKeys.isEmpty()) return 0
        val yesterdayKey = DateUtils.offsetDateKey(todayKey, -1)
        var cursor = when {
            completedDateKeys.contains(todayKey) -> todayKey
            completedDateKeys.contains(yesterdayKey) -> yesterdayKey
            else -> return 0
        }
        var streak = 0
        while (completedDateKeys.contains(cursor)) {
            streak++
            cursor = DateUtils.offsetDateKey(cursor, -1)
        }
        return streak
    }
}

object DateUtils {
    private val dateFmt: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val seasonFmt: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM", Locale.US)

    private val monthTitleFmt: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.US)

    private val shortMonthFmt: SimpleDateFormat
        get() = SimpleDateFormat("MMM yyyy", Locale.US)

    private val headerDateFmt: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.US)

    private val dayLetterFmt: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    fun todayKey(): String = dateFmt.format(Calendar.getInstance().time)

    fun currentSeasonKey(): String = seasonFmt.format(Calendar.getInstance().time)

    fun seasonKeyForDate(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else currentSeasonKey()

    fun logDocId(habitId: String, dateKey: String): String = "${habitId}_$dateKey"

    fun offsetDateKey(dateKey: String, offsetDays: Int): String {
        val cal = Calendar.getInstance()
        val parsed = runCatching { dateFmt.parse(dateKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return dateFmt.format(cal.time)
    }

    fun offsetSeasonKey(seasonKey: String, offsetMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = runCatching { seasonFmt.parse(seasonKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, offsetMonths)
        return seasonFmt.format(cal.time)
    }

    fun formatHeaderDate(dateKey: String): String {
        val parsed = runCatching { dateFmt.parse(dateKey) }.getOrNull() ?: return dateKey
        return headerDateFmt.format(parsed)
    }

    fun formatMonthTitle(seasonKey: String): String {
        val parsed = runCatching { seasonFmt.parse(seasonKey) }.getOrNull() ?: return seasonKey
        return monthTitleFmt.format(parsed)
    }

    fun formatShortMonth(seasonKey: String): String {
        val parsed = runCatching { seasonFmt.parse(seasonKey) }.getOrNull() ?: return seasonKey
        return shortMonthFmt.format(parsed)
    }

    fun daysRemainingInMonth(): Int {
        val cal = Calendar.getInstance()
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - today + 1).coerceAtLeast(1)
    }

    fun buildRollingWeek(): List<DayChip> {
        val today = todayKey()
        return (-5..1).map { offset ->
            val key = offsetDateKey(today, offset)
            val cal = Calendar.getInstance()
            val parsed = runCatching { dateFmt.parse(key) }.getOrNull()
            if (parsed != null) cal.time = parsed
            DayChip(
                dateKey = key,
                seasonKey = seasonFmt.format(cal.time),
                dayShort = dayLetterFmt.format(cal.time).take(3).uppercase(Locale.US),
                dayNumber = cal.get(Calendar.DAY_OF_MONTH).toString(),
                isToday = offset == 0,
            )
        }
    }

    fun buildMonthDays(seasonKey: String): Pair<Int, List<String>> {
        val cal = Calendar.getInstance()
        val parsed = runCatching { seasonFmt.parse(seasonKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val leadingEmpty = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val keys = (1..totalDays).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            dateFmt.format(cal.time)
        }
        return leadingEmpty to keys
    }
}
