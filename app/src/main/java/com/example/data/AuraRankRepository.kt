package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuraRankRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun habitsCol(uid: String) = userDoc(uid).collection("habits")
    private fun logsCol(uid: String) = userDoc(uid).collection("logs")
    private fun seasonsCol(uid: String) = userDoc(uid).collection("seasons")

    fun observeProfile(userId: String): Flow<UserProfile?> =
        userDoc(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logAndRethrow(error, OperationType.GET, "users/$userId", userId)
            }

    fun observeHabits(userId: String): Flow<List<Habit>> =
        habitsCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Habit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.archived }
                    .sortedWith(compareBy<Habit> { it.sortOrder }.thenBy { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                logAndRethrow(error, OperationType.LIST, "users/$userId/habits", userId)
            }

    fun observeLogs(userId: String): Flow<List<HabitLog>> =
        logsCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(HabitLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logAndRethrow(error, OperationType.LIST, "users/$userId/logs", userId)
            }

    fun observeSeasons(userId: String): Flow<List<SeasonRecord>> =
        seasonsCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SeasonRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.seasonKey }
            }
            .catch { error ->
                logAndRethrow(error, OperationType.LIST, "users/$userId/seasons", userId)
            }

    private fun logAndRethrow(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureProfileAndSeason(userId: String, rawDisplayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = rawDisplayName?.trim()?.take(60)?.takeIf { it.isNotEmpty() } ?: "Aura Member"
            val currentSeason = DateUtils.currentSeasonKey()

            db.runTransaction { tx ->
                val profileRef = userDoc(uid)
                val profileSnap = tx.get(profileRef)
                val newSeasonRef = seasonsCol(uid).document(currentSeason)
                val newSeasonSnap = tx.get(newSeasonRef)

                if (!profileSnap.exists()) {
                    val startTier = RankTier.OBSIDIAN
                    val profilePayload = mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "currentRank" to startTier.name,
                        "highestRank" to startTier.name,
                        "currentSeasonKey" to currentSeason,
                        "monthlyXp" to 0L,
                        "totalCompletions" to 0L,
                        "currentStreak" to 0L,
                        "bestStreak" to 0L,
                        "lastSeasonOutcome" to SeasonOutcome.NONE.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    tx.set(profileRef, profilePayload)

                    if (!newSeasonSnap.exists()) {
                        tx.set(
                            newSeasonRef,
                            mapOf(
                                "userId" to uid,
                                "seasonKey" to currentSeason,
                                "startingRank" to startTier.name,
                                "endingRank" to startTier.name,
                                "outcome" to SeasonOutcome.ACTIVE.name,
                                "xpEarned" to 0L,
                                "completions" to 0L,
                                "targetXp" to startTier.maintainXp.toLong(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                } else {
                    val profileSeason = profileSnap.getString("currentSeasonKey") ?: currentSeason
                    val currentRank = RankTier.fromRaw(profileSnap.getString("currentRank"))
                    val highestRank = RankTier.fromRaw(profileSnap.getString("highestRank"))
                    val earnedXp = profileSnap.getLong("monthlyXp") ?: 0L

                    if (profileSeason < currentSeason) {
                        val oldSeasonRef = seasonsCol(uid).document(profileSeason)
                        val oldSeasonSnap = tx.get(oldSeasonRef)
                        val evaluation = RankEngine.evaluateMonthEnd(currentRank, earnedXp)
                        val newHighest = if (evaluation.newRank.ordinal > highestRank.ordinal) {
                            evaluation.newRank
                        } else {
                            highestRank
                        }

                        if (!oldSeasonSnap.exists()) {
                            tx.set(
                                oldSeasonRef,
                                mapOf(
                                    "userId" to uid,
                                    "seasonKey" to profileSeason,
                                    "startingRank" to currentRank.name,
                                    "endingRank" to evaluation.newRank.name,
                                    "outcome" to evaluation.outcome.name,
                                    "xpEarned" to earnedXp,
                                    "completions" to 0L,
                                    "targetXp" to currentRank.maintainXp.toLong(),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        } else if (oldSeasonSnap.getString("outcome") == SeasonOutcome.ACTIVE.name) {
                            tx.update(
                                oldSeasonRef,
                                mapOf(
                                    "endingRank" to evaluation.newRank.name,
                                    "outcome" to evaluation.outcome.name,
                                    "xpEarned" to earnedXp,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }

                        tx.update(
                            profileRef,
                            mapOf(
                                "currentRank" to evaluation.newRank.name,
                                "highestRank" to newHighest.name,
                                "currentSeasonKey" to currentSeason,
                                "monthlyXp" to 0L,
                                "lastSeasonOutcome" to evaluation.outcome.name,
                                "lastSeasonKey" to profileSeason,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )

                        if (!newSeasonSnap.exists()) {
                            tx.set(
                                newSeasonRef,
                                mapOf(
                                    "userId" to uid,
                                    "seasonKey" to currentSeason,
                                    "startingRank" to evaluation.newRank.name,
                                    "endingRank" to evaluation.newRank.name,
                                    "outcome" to SeasonOutcome.ACTIVE.name,
                                    "xpEarned" to 0L,
                                    "completions" to 0L,
                                    "targetXp" to evaluation.newRank.maintainXp.toLong(),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                    } else if (!newSeasonSnap.exists()) {
                        tx.set(
                            newSeasonRef,
                            mapOf(
                                "userId" to uid,
                                "seasonKey" to currentSeason,
                                "startingRank" to currentRank.name,
                                "endingRank" to currentRank.name,
                                "outcome" to SeasonOutcome.ACTIVE.name,
                                "xpEarned" to earnedXp,
                                "completions" to 0L,
                                "targetXp" to currentRank.maintainXp.toLong(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createHabit(
        userId: String,
        title: String,
        category: HabitCategory,
        difficulty: HabitDifficulty,
        xpValue: Int,
        accent: HabitAccent,
        targetPerWeek: Int,
        sortOrder: Int,
    ): Result<Unit> {
        var docPath = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 60) {
                "Habit name must be between 1 and 60 characters."
            }
            val boundedXp = xpValue.coerceIn(1, 100).toLong()
            val boundedTarget = targetPerWeek.coerceIn(1, 7).toLong()
            val boundedSort = sortOrder.coerceIn(0, 1000).toLong()
            val docRef = habitsCol(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "category" to category.name,
                    "difficulty" to difficulty.name,
                    "xpValue" to boundedXp,
                    "accentKey" to accent.name,
                    "targetPerWeek" to boundedTarget,
                    "archived" to false,
                    "sortOrder" to boundedSort,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(
        userId: String,
        habitId: String,
        title: String,
        category: HabitCategory,
        difficulty: HabitDifficulty,
        xpValue: Int,
        accent: HabitAccent,
        targetPerWeek: Int,
    ): Result<Unit> {
        val docPath = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            require(habitId.isNotBlank()) { "Habit ID cannot be blank." }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 60) {
                "Habit name must be between 1 and 60 characters."
            }
            habitsCol(uid).document(habitId).update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "difficulty" to difficulty.name,
                    "xpValue" to xpValue.coerceIn(1, 100).toLong(),
                    "accentKey" to accent.name,
                    "targetPerWeek" to targetPerWeek.coerceIn(1, 7).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val docPath = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID cannot be blank." }
            habitsCol(uid).document(habitId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitCompletion(
        userId: String,
        habit: Habit,
        dateKey: String,
        updatedCompletedDates: Set<String>,
    ): Result<Unit> {
        val logId = DateUtils.logDocId(habit.id, dateKey)
        val docPath = "users/$userId/logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(habit.id.isNotBlank()) { "Habit ID cannot be blank." }
            val seasonKey = DateUtils.seasonKeyForDate(dateKey)
            val xp = habit.xpValue.coerceIn(1L, 100L)

            db.runTransaction { tx ->
                val profileRef = userDoc(uid)
                val logRef = logsCol(uid).document(logId)
                val seasonRef = seasonsCol(uid).document(seasonKey)

                val profileSnap = tx.get(profileRef)
                val logSnap = tx.get(logRef)
                val seasonSnap = tx.get(seasonRef)

                val wasCompleted = logSnap.exists() && (logSnap.getBoolean("completed") == true)
                val nowCompleted = !wasCompleted
                val xpDelta = if (nowCompleted) xp else -xp
                val compDelta = if (nowCompleted) 1L else -1L

                if (!logSnap.exists()) {
                    tx.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "habitId" to habit.id,
                            "dateKey" to dateKey,
                            "seasonKey" to seasonKey,
                            "xpEarned" to xp,
                            "completed" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.update(
                        logRef,
                        mapOf(
                            "xpEarned" to xp,
                            "completed" to nowCompleted,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                if (profileSnap.exists()) {
                    val activeSeason = profileSnap.getString("currentSeasonKey") ?: DateUtils.currentSeasonKey()
                    val currentRank = RankTier.fromRaw(profileSnap.getString("currentRank"))
                    val highestRank = RankTier.fromRaw(profileSnap.getString("highestRank"))
                    val prevMonthlyXp = profileSnap.getLong("monthlyXp") ?: 0L
                    val prevTotalComp = profileSnap.getLong("totalCompletions") ?: 0L
                    val prevBestStreak = profileSnap.getLong("bestStreak") ?: 0L

                    val newMonthlyXp = if (seasonKey == activeSeason) {
                        (prevMonthlyXp + xpDelta).coerceAtLeast(0L)
                    } else {
                        prevMonthlyXp
                    }
                    val newTotalComp = (prevTotalComp + compDelta).coerceAtLeast(0L)
                    val newStreak = RankEngine.calculateStreak(updatedCompletedDates).toLong()
                    val newBestStreak = maxOf(prevBestStreak, newStreak)

                    // Live promotion inside the active month when crossing the next tier threshold!
                    var updatedRank = currentRank
                    val nextTier = currentRank.nextTier()
                    val promoteTarget = currentRank.promoteXp
                    if (seasonKey == activeSeason && nextTier != null && promoteTarget != null && newMonthlyXp >= promoteTarget) {
                        updatedRank = nextTier
                    }
                    val updatedHighest = if (updatedRank.ordinal > highestRank.ordinal) updatedRank else highestRank

                    val profileUpdate = mutableMapOf<String, Any>(
                        "currentRank" to updatedRank.name,
                        "highestRank" to updatedHighest.name,
                        "monthlyXp" to newMonthlyXp,
                        "totalCompletions" to newTotalComp,
                        "currentStreak" to newStreak,
                        "bestStreak" to newBestStreak,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (nowCompleted) {
                        profileUpdate["lastActiveDate"] = dateKey
                    }
                    tx.update(profileRef, profileUpdate)

                    if (!seasonSnap.exists()) {
                        tx.set(
                            seasonRef,
                            mapOf(
                                "userId" to uid,
                                "seasonKey" to seasonKey,
                                "startingRank" to currentRank.name,
                                "endingRank" to updatedRank.name,
                                "outcome" to SeasonOutcome.ACTIVE.name,
                                "xpEarned" to if (nowCompleted) xp else 0L,
                                "completions" to if (nowCompleted) 1L else 0L,
                                "targetXp" to currentRank.maintainXp.toLong(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    } else if (seasonSnap.getString("outcome") == SeasonOutcome.ACTIVE.name) {
                        val prevSeasonXp = seasonSnap.getLong("xpEarned") ?: 0L
                        val prevSeasonComp = seasonSnap.getLong("completions") ?: 0L
                        tx.update(
                            seasonRef,
                            mapOf(
                                "endingRank" to updatedRank.name,
                                "xpEarned" to (prevSeasonXp + xpDelta).coerceAtLeast(0L),
                                "completions" to (prevSeasonComp + compDelta).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
