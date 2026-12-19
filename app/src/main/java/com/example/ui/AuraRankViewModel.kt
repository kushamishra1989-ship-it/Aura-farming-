package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuraRankRepository
import com.example.data.DateUtils
import com.example.data.Habit
import com.example.data.HabitAccent
import com.example.data.HabitCategory
import com.example.data.HabitDifficulty
import com.example.data.HabitLog
import com.example.data.SeasonRecord
import com.example.data.StarterHabitTemplate
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AuraDashboardData(
    val profile: UserProfile?,
    val habits: List<Habit>,
    val logs: List<HabitLog>,
    val seasons: List<SeasonRecord>,
) {
    val completedLogKeys: Set<String>
        get() = logs.asSequence()
            .filter { it.completed }
            .map { "${it.habitId}_${it.dateKey}" }
            .toSet()

    val completedDates: Set<String>
        get() = logs.asSequence()
            .filter { it.completed }
            .map { it.dateKey }
            .toSet()

    fun isCompleted(habitId: String, dateKey: String): Boolean =
        completedLogKeys.contains("${habitId}_$dateKey")

    fun completedCountForDate(dateKey: String): Int {
        val activeIds = habits.map { it.id }.toSet()
        return logs.count { it.completed && it.dateKey == dateKey && (activeIds.isEmpty() || it.habitId in activeIds) }
    }

    fun xpForDate(dateKey: String): Long =
        logs.filter { it.completed && it.dateKey == dateKey }.sumOf { it.xpEarned }
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false,
)

class AuraRankViewModel(
    private val repository: AuraRankRepository,
    private val currentUserId: String,
    private val displayName: String?,
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(DateUtils.currentSeasonKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _selectedHistoryDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedHistoryDateKey: StateFlow<String> = _selectedHistoryDateKey.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _togglingHabitIds = MutableStateFlow<Set<String>>(emptySet())
    val togglingHabitIds: StateFlow<Set<String>> = _togglingHabitIds.asStateFlow()

    val dashboardState: StateFlow<UiState<AuraDashboardData>> = combine(
        repository.observeProfile(currentUserId),
        repository.observeHabits(currentUserId),
        repository.observeLogs(currentUserId),
        repository.observeSeasons(currentUserId),
    ) { profile, habits, logs, seasons ->
        UiState.Success(
            AuraDashboardData(
                profile = profile,
                habits = habits,
                logs = logs,
                seasons = seasons,
            )
        ) as UiState<AuraDashboardData>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing dashboard", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync your habits."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileAndSeason(currentUserId, displayName)
                .onFailure { error ->
                    _feedback.value = FeedbackBanner(
                        message = error.localizedMessage ?: "Could not initialize season profile.",
                        isError = true,
                    )
                }
        }
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftHistoryMonth(offsetMonths: Int) {
        val next = DateUtils.offsetSeasonKey(_selectedMonthKey.value, offsetMonths)
        _selectedMonthKey.value = next
        _selectedHistoryDateKey.value = "${next}-01"
    }

    fun selectHistoryDate(dateKey: String) {
        _selectedHistoryDateKey.value = dateKey
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun toggleHabit(habit: Habit, dateKey: String) {
        val currentData = (dashboardState.value as? UiState.Success)?.data ?: return
        val wasCompleted = currentData.isCompleted(habit.id, dateKey)
        val updatedDates = currentData.completedDates.toMutableSet()
        if (wasCompleted) {
            val remainingForDate = currentData.logs.count {
                it.completed && it.dateKey == dateKey && it.habitId != habit.id
            }
            if (remainingForDate == 0) updatedDates.remove(dateKey)
        } else {
            updatedDates.add(dateKey)
        }

        _togglingHabitIds.update { it + habit.id }
        viewModelScope.launch {
            repository.toggleHabitCompletion(
                userId = currentUserId,
                habit = habit,
                dateKey = dateKey,
                updatedCompletedDates = updatedDates,
            ).onSuccess {
                val deltaText = if (!wasCompleted) "+${habit.xpValue} XP earned" else "Check-in removed"
                _feedback.value = FeedbackBanner(deltaText, isError = false)
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Unable to update habit.",
                    isError = true,
                )
            }
            _togglingHabitIds.update { it - habit.id }
        }
    }

    fun saveHabit(
        existingHabit: Habit?,
        title: String,
        category: HabitCategory,
        difficulty: HabitDifficulty,
        xpValue: Int,
        accent: HabitAccent,
        targetPerWeek: Int,
        onComplete: () -> Unit,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            _feedback.value = FeedbackBanner("Please enter a habit name.", isError = true)
            return
        }
        if (trimmed.length > 60) {
            _feedback.value = FeedbackBanner("Keep habit names under 60 characters.", isError = true)
            return
        }

        _isSaving.value = true
        val currentCount = (dashboardState.value as? UiState.Success)?.data?.habits?.size ?: 0
        viewModelScope.launch {
            val result = if (existingHabit == null) {
                repository.createHabit(
                    userId = currentUserId,
                    title = trimmed,
                    category = category,
                    difficulty = difficulty,
                    xpValue = xpValue,
                    accent = accent,
                    targetPerWeek = targetPerWeek,
                    sortOrder = currentCount,
                )
            } else {
                repository.updateHabit(
                    userId = currentUserId,
                    habitId = existingHabit.id,
                    title = trimmed,
                    category = category,
                    difficulty = difficulty,
                    xpValue = xpValue,
                    accent = accent,
                    targetPerWeek = targetPerWeek,
                )
            }
            _isSaving.value = false
            result.onSuccess {
                _feedback.value = FeedbackBanner(
                    if (existingHabit == null) "Habit added to daily stack" else "Habit updated",
                    isError = false,
                )
                onComplete()
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Failed to save habit.",
                    isError = true,
                )
            }
        }
    }

    fun addStarterHabit(template: StarterHabitTemplate) {
        val currentCount = (dashboardState.value as? UiState.Success)?.data?.habits?.size ?: 0
        viewModelScope.launch {
            repository.createHabit(
                userId = currentUserId,
                title = template.title,
                category = template.category,
                difficulty = template.difficulty,
                xpValue = template.difficulty.defaultXp,
                accent = template.accent,
                targetPerWeek = template.targetPerWeek,
                sortOrder = currentCount,
            ).onSuccess {
                _feedback.value = FeedbackBanner("Added ${template.title}", isError = false)
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Could not add starter habit.",
                    isError = true,
                )
            }
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habit.id)
                .onSuccess {
                    _feedback.value = FeedbackBanner("Deleted ${habit.title}", isError = false)
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.localizedMessage ?: "Failed to delete habit.",
                        isError = true,
                    )
                }
        }
    }

    private companion object {
        const val TAG = "AuraRankVM"
    }
}
