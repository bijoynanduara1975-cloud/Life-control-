package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.BadgeEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DateKeys
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalWithMilestones
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.HabitWithLogs
import com.example.data.local.LifeControlDatabase
import com.example.data.local.MilestoneEntity
import com.example.data.local.NightReflectionEntity
import com.example.data.local.StudyPlanEntity
import com.example.data.local.StudyPlanStatus
import com.example.data.local.TimeBlockEntity
import com.example.data.local.UrgeCheckInEntity
import com.example.data.local.UserStatsEntity
import com.example.data.local.VisionEntryEntity
import com.example.data.sync.CloudSyncAdapter
import com.example.data.sync.LocalOnlySyncAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

class LifeControlRepository(
    private val context: Context,
    private val db: LifeControlDatabase,
    val syncAdapter: CloudSyncAdapter = LocalOnlySyncAdapter()
) {
    private val taskDao = db.dailyTaskDao()
    private val blockDao = db.timeBlockDao()
    private val studyPlanDao = db.studyPlanDao()
    private val focusDao = db.focusSessionDao()
    private val habitDao = db.habitDao()
    private val dailyLogDao = db.dailyLogDao()
    private val goalDao = db.goalDao()
    private val motivationDao = db.motivationDao()
    private val chatDao = db.chatMessageDao()

    val todayKey: String get() = DateKeys.today()

    fun observeChatMessages(): Flow<List<ChatMessageEntity>> = chatDao.observeMessages()
    suspend fun saveChatMessage(isUser: Boolean, text: String) =
        chatDao.insertMessage(ChatMessageEntity(isUser = isUser, text = text.trim()))
    suspend fun clearChatMessages() {
        chatDao.clearAll()
        chatDao.insertMessage(
            ChatMessageEntity(
                isUser = false,
                text = "Chat cleared! No token or message limit — start a fresh conversation anytime."
            )
        )
    }

    fun observeTodayTasks(): Flow<List<DailyTaskEntity>> = taskDao.observeTasksForDate(todayKey)
    fun observeMonthTasks(): Flow<List<DailyTaskEntity>> = taskDao.observeTasksSince(DateKeys.daysAgo(30))
    fun observeTodayBlocks(): Flow<List<TimeBlockEntity>> = blockDao.observeBlocksForDate(todayKey)
    fun observeAllStudyPlans(): Flow<List<StudyPlanEntity>> = studyPlanDao.observeAllStudyPlans()
    fun observeTodayStudyPlans(): Flow<List<StudyPlanEntity>> = studyPlanDao.observeStudyPlansForDate(todayKey)
    fun observeRecentDailyLogs(limit: Int = 30): Flow<List<DailyLogEntity>> = dailyLogDao.observeRecentLogs(limit)
    fun observeTodayDailyLog(): Flow<DailyLogEntity?> = dailyLogDao.observeLogForDate(todayKey)
    fun observeRecentFocusSessions(): Flow<List<FocusSessionEntity>> = focusDao.observeRecentSessions()
    fun observeHabits(): Flow<List<HabitEntity>> = habitDao.observeHabits()
    fun observeHabitsWithLogs(): Flow<List<HabitWithLogs>> = habitDao.observeHabitsWithLogs()
    fun observeLast7DaysHabitLogs(): Flow<List<HabitLogEntity>> = habitDao.observeLogsSince(DateKeys.daysAgo(6))
    fun observeGoals(): Flow<List<GoalEntity>> = goalDao.observeGoals()
    fun observeGoalsWithMilestones(): Flow<List<GoalWithMilestones>> = goalDao.observeGoalsWithMilestones()
    fun observeMilestones(): Flow<List<MilestoneEntity>> = goalDao.observeMilestones()
    fun observeVisionEntries(): Flow<List<VisionEntryEntity>> = motivationDao.observeVisionEntries()
    fun observeReflections(): Flow<List<NightReflectionEntity>> = motivationDao.observeReflections()
    fun observeBadges(): Flow<List<BadgeEntity>> = motivationDao.observeBadges()
    fun observeUserStats(): Flow<UserStatsEntity?> = motivationDao.observeUserStats()
    fun observeUrgeCheckIns(): Flow<List<UrgeCheckInEntity>> = motivationDao.observeUrgeCheckIns()

    suspend fun saveStudyPlan(plan: StudyPlanEntity) = studyPlanDao.insertStudyPlan(plan)
    suspend fun updateStudyPlan(plan: StudyPlanEntity) = studyPlanDao.updateStudyPlan(plan)
    suspend fun deleteStudyPlan(id: Long) = studyPlanDao.deleteStudyPlanById(id)
    suspend fun upsertDailyLog(log: DailyLogEntity) = dailyLogDao.upsertDailyLog(log)

    suspend fun incrementStudyPlanQuestions(plan: StudyPlanEntity, delta: Int) {
        val nextSolved = (plan.solvedQuestions + delta).coerceIn(0, plan.targetQuestions)
        val nextStatus = when {
            nextSolved >= plan.targetQuestions && plan.targetQuestions > 0 -> StudyPlanStatus.MASTERED
            nextSolved > 0 -> StudyPlanStatus.IN_PROGRESS
            else -> plan.status
        }
        studyPlanDao.updateStudyPlan(
            plan.copy(
                solvedQuestions = nextSolved,
                status = nextStatus,
                completedMinutes = (plan.completedMinutes + (delta * 2)).coerceAtLeast(0),
                updatedAt = System.currentTimeMillis()
            )
        )
        if (delta > 0) {
            awardXp(10 * delta.coerceAtMost(5), markActiveToday = true)
            updateTodayDailyLog { it.copy(studyMinutesLogged = it.studyMinutesLogged + (delta * 2)) }
        }
    }

    suspend fun cycleStudyPlanStatus(plan: StudyPlanEntity) {
        val next = when (plan.status) {
            StudyPlanStatus.PLANNED -> StudyPlanStatus.IN_PROGRESS
            StudyPlanStatus.IN_PROGRESS -> StudyPlanStatus.NEEDS_REVISION
            StudyPlanStatus.NEEDS_REVISION -> StudyPlanStatus.MASTERED
            StudyPlanStatus.MASTERED -> StudyPlanStatus.PLANNED
        }
        val revBoost = if (next == StudyPlanStatus.MASTERED) plan.revisionCount + 1 else plan.revisionCount
        studyPlanDao.updateStudyPlan(
            plan.copy(
                status = next,
                revisionCount = revBoost,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (next == StudyPlanStatus.MASTERED) {
            awardXp(plan.xpReward, markActiveToday = true)
        }
    }

    suspend fun logQuickStudyMinutes(minutes: Int) {
        updateTodayDailyLog {
            it.copy(
                studyMinutesLogged = it.studyMinutesLogged + minutes,
                xpEarnedToday = it.xpEarnedToday + 20
            )
        }
        awardXp(20, markActiveToday = true)
    }

    suspend fun logQuickReelsMinutes(minutes: Int) {
        updateTodayDailyLog {
            it.copy(
                reelsMinutesLogged = it.reelsMinutesLogged + minutes,
                xpEarnedToday = it.xpEarnedToday + 15
            )
        }
        awardXp(15, markActiveToday = true)
    }

    private suspend fun updateTodayDailyLog(transform: (DailyLogEntity) -> DailyLogEntity) {
        val current = dailyLogDao.getLogForDateOnce(todayKey) ?: DailyLogEntity(dateKey = todayKey)
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        dailyLogDao.upsertDailyLog(updated)
    }

    suspend fun evaluateComebackStatus() {
        val stats = motivationDao.getUserStatsOnce() ?: return
        val today = DateKeys.today()
        if (stats.lastActiveDateKey.isEmpty() || stats.lastActiveDateKey == today) return

        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val lastDate = runCatching { fmt.parse(stats.lastActiveDateKey) }.getOrNull() ?: return
        val todayDate = runCatching { fmt.parse(today) }.getOrNull() ?: return
        val gapDays = ((todayDate.time - lastDate.time) / 86_400_000L).toInt()

        if (gapDays >= 2) {
            motivationDao.upsertUserStats(
                stats.copy(
                    currentStreak = 0,
                    comebackModeActive = true,
                    comebackMissionDone = false,
                    comebackMission = "Start fresh: complete just 10 focused minutes or check off 1 tiny habit."
                )
            )
        }
    }

    suspend fun toggleTask(task: DailyTaskEntity) {
        val newCompleted = !task.isCompleted
        taskDao.updateTask(task.copy(isCompleted = newCompleted))
        if (newCompleted) {
            awardXp(task.xpReward, markActiveToday = true)
        } else {
            awardXp(-task.xpReward, markActiveToday = false)
        }
    }

    suspend fun addTask(title: String, category: String, isTopPriority: Boolean) {
        taskDao.insertTask(
            DailyTaskEntity(
                title = title.trim(),
                category = category,
                isTopPriority = isTopPriority,
                priorityOrder = if (isTopPriority) 1 else 5,
                dateKey = todayKey,
                xpReward = if (isTopPriority) 35 else 20
            )
        )
    }

    suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)

    suspend fun toggleTimeBlock(block: TimeBlockEntity) {
        val updated = !block.isCompleted
        blockDao.updateBlock(block.copy(isCompleted = updated))
        awardXp(if (updated) 25 else -25, markActiveToday = updated)
    }

    suspend fun addTimeBlock(
        title: String,
        startMinutes: Int,
        durationMinutes: Int,
        category: String,
        notes: String
    ) {
        val endMinutes = (startMinutes + durationMinutes) % (24 * 60)
        blockDao.insertBlock(
            TimeBlockEntity(
                title = title.trim(),
                startTimeLabel = formatMinutes(startMinutes),
                endTimeLabel = formatMinutes(endMinutes),
                startMinutesFromMidnight = startMinutes,
                durationMinutes = durationMinutes,
                category = category,
                dateKey = todayKey,
                notes = notes.trim()
            )
        )
    }

    suspend fun deleteTimeBlock(id: Long) = blockDao.deleteBlockById(id)

    suspend fun recordFocusSession(
        label: String,
        modeLabel: String,
        plannedMinutes: Int,
        completedMinutes: Int,
        stayedFocused: Boolean,
        distractionsCount: Int
    ) {
        val bonus = if (stayedFocused) 20 else 5
        val xp = (completedMinutes * 1.2).toInt().coerceAtLeast(15) + bonus
        focusDao.insertSession(
            FocusSessionEntity(
                label = label.ifBlank { "Deep Focus Block" },
                modeLabel = modeLabel,
                plannedMinutes = plannedMinutes,
                completedMinutes = completedMinutes,
                stayedFocused = stayedFocused,
                distractionsCount = distractionsCount,
                xpEarned = xp,
                dateKey = todayKey
            )
        )
        awardXp(xp, markActiveToday = true)
        val sessions = focusDao.observeRecentSessions().first()
        motivationDao.unlockBadge("FIRST_FOCUS", System.currentTimeMillis())
        if (sessions.count { it.stayedFocused } >= 5) {
            motivationDao.unlockBadge("DEEP_FOCUS_MASTER", System.currentTimeMillis())
        }
    }

    suspend fun toggleHabitToday(habit: HabitEntity) {
        val today = todayKey
        val existing = habitDao.getLog(habit.id, today)
        val newState = !(existing?.completed ?: false)
        habitDao.upsertLog(
            existing?.copy(completed = newState) ?: HabitLogEntity(
                habitId = habit.id,
                dateKey = today,
                completed = newState
            )
        )
        val updatedStreak = if (newState) habit.streakDays + 1 else (habit.streakDays - 1).coerceAtLeast(0)
        habitDao.updateHabit(
            habit.copy(
                streakDays = updatedStreak,
                bestStreakDays = maxOf(habit.bestStreakDays, updatedStreak)
            )
        )
        awardXp(if (newState) habit.xpReward else -habit.xpReward, markActiveToday = newState)
        if (newState) {
            val recentLogs = habitDao.observeLogsSince(DateKeys.daysAgo(6)).first()
            if (recentLogs.map { it.dateKey }.distinct().size >= 5) {
                motivationDao.unlockBadge("CONSISTENCY_BUILDER", System.currentTimeMillis())
            }
        }
    }

    suspend fun addHabit(name: String, category: String, tinyActionHint: String) {
        habitDao.insertHabit(
            HabitEntity(
                name = name.trim(),
                category = category,
                tinyActionHint = tinyActionHint.ifBlank { "Start with just 5 focused minutes." }
            )
        )
    }

    suspend fun deleteHabit(id: Long) = habitDao.deleteHabitById(id)

    suspend fun recordUrgeCheckIn(chosenAction: String, stayedStrong: Boolean) {
        motivationDao.insertUrgeCheckIn(
            UrgeCheckInEntity(
                chosenAction = chosenAction,
                stayedStrong = stayedStrong,
                dateKey = todayKey
            )
        )
        if (stayedStrong) {
            awardXp(30, markActiveToday = true)
        }
    }

    suspend fun addGoal(title: String, category: String, deadlineLabel: String, firstMilestone: String) {
        val goalId = goalDao.insertGoal(
            GoalEntity(
                title = title.trim(),
                category = category,
                deadlineLabel = deadlineLabel.ifBlank { "This Month" }
            )
        )
        if (firstMilestone.isNotBlank()) {
            goalDao.insertMilestone(
                MilestoneEntity(
                    goalId = goalId,
                    title = firstMilestone.trim(),
                    weekLabel = "Week 1"
                )
            )
        }
    }

    suspend fun addMilestone(goalId: Long, title: String, weekLabel: String) {
        goalDao.insertMilestone(
            MilestoneEntity(
                goalId = goalId,
                title = title.trim(),
                weekLabel = weekLabel.ifBlank { "Next Week" }
            )
        )
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        val newDone = !milestone.isDone
        goalDao.updateMilestone(milestone.copy(isDone = newDone))
        awardXp(if (newDone) 50 else -50, markActiveToday = newDone)
    }

    suspend fun saveVisionEntry(title: String, reasonText: String, existingId: Long = 0, localImagePath: String? = null) {
        motivationDao.upsertVisionEntry(
            VisionEntryEntity(
                id = existingId,
                title = title.trim().ifBlank { "My Why" },
                reasonText = reasonText.trim(),
                localImagePath = localImagePath,
                isPinned = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun copyPickedPhotoToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "vision_photos").apply { mkdirs() }
            val dest = File(dir, "vision_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun saveNightReflection(winText: String, distractionToCut: String, moodScore: Int) {
        motivationDao.upsertReflection(
            NightReflectionEntity(
                dateKey = todayKey,
                winText = winText.trim(),
                distractionToCut = distractionToCut.trim(),
                moodScore = moodScore.coerceIn(1, 5)
            )
        )
        awardXp(35, markActiveToday = true)
        val count = motivationDao.observeReflections().first().size
        if (count >= 3) {
            motivationDao.unlockBadge("REFLECTION_SAGE", System.currentTimeMillis())
        }
    }

    suspend fun updateNumberOneGoal(goalText: String) {
        val stats = motivationDao.getUserStatsOnce() ?: UserStatsEntity()
        motivationDao.upsertUserStats(stats.copy(numberOneGoal = goalText.trim()))
    }

    suspend fun completeComebackMission() {
        val stats = motivationDao.getUserStatsOnce() ?: return
        motivationDao.upsertUserStats(
            stats.copy(
                comebackModeActive = false,
                comebackMissionDone = true,
                currentStreak = maxOf(1, stats.currentStreak),
                totalXp = stats.totalXp + 50,
                lastActiveDateKey = todayKey
            )
        )
    }

    suspend fun previewComebackMode() {
        val stats = motivationDao.getUserStatsOnce() ?: UserStatsEntity()
        motivationDao.upsertUserStats(
            stats.copy(
                comebackModeActive = true,
                comebackMissionDone = false,
                comebackMission = "No stress about yesterday. Do 10 focused minutes right now to restart momentum."
            )
        )
    }

    private suspend fun awardXp(delta: Int, markActiveToday: Boolean) {
        val stats = motivationDao.getUserStatsOnce() ?: UserStatsEntity()
        val newXp = (stats.totalXp + delta).coerceAtLeast(0)
        val today = todayKey

        val newStreak = if (markActiveToday && stats.lastActiveDateKey != today) {
            stats.currentStreak + 1
        } else {
            stats.currentStreak
        }
        val bestStreak = maxOf(stats.bestStreak, newStreak)

        motivationDao.upsertUserStats(
            stats.copy(
                totalXp = newXp,
                currentStreak = newStreak,
                bestStreak = bestStreak,
                lastActiveDateKey = if (markActiveToday) today else stats.lastActiveDateKey,
                comebackModeActive = if (markActiveToday && stats.comebackModeActive) false else stats.comebackModeActive,
                comebackMissionDone = if (markActiveToday && stats.comebackModeActive) true else stats.comebackMissionDone
            )
        )

        val now = System.currentTimeMillis()
        if (newStreak >= 7) {
            motivationDao.unlockBadge("WARRIOR_7", now)
        }
        if (newXp >= 1000) {
            motivationDao.unlockBadge("LEVEL_5_ELITE", now)
        }
    }

    private fun formatMinutes(minutesFromMidnight: Int): String {
        val h = (minutesFromMidnight / 60) % 24
        val m = minutesFromMidnight % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }
}
