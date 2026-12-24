package com.example.ui.model

import androidx.compose.runtime.Immutable
import com.example.data.local.AppPreferences
import com.example.data.local.BadgeEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DateKeys
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.NightReflectionEntity
import com.example.data.local.StudyPlanEntity
import com.example.data.local.TimeBlockEntity
import com.example.data.local.UrgeCheckInEntity
import com.example.data.local.UserStatsEntity
import com.example.data.local.VisionEntryEntity
import java.util.Calendar

enum class AppTab(val route: String, val label: String) {
    HOME("home", "Home"),
    PLANNER("planner", "Planner"),
    HABITS("habits", "Habits"),
    COACH("coach", "Coach"),
    MOTIVATION("motivation", "Drive")
}

enum class PomodoroMode(val label: String, val focusMinutes: Int, val breakMinutes: Int) {
    CLASSIC("25/5", 25, 5),
    DEEP("50/10", 50, 10)
}

@Immutable
data class PomodoroUiState(
    val mode: PomodoroMode = PomodoroMode.CLASSIC,
    val sessionLabel: String = "NCERT / JEE Focus Block",
    val isBreakPhase: Boolean = false,
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val distractionCount: Int = 0,
    val showCheckInPrompt: Boolean = false
)

@Immutable
data class LevelInfo(
    val level: Int,
    val title: String,
    val currentLevelXp: Int,
    val xpForNextLevel: Int,
    val progressFraction: Float
) {
    companion object {
        fun fromXp(totalXp: Int): LevelInfo {
            val xpPerLevel = 250
            val level = (totalXp / xpPerLevel) + 1
            val currentLevelXp = totalXp % xpPerLevel
            val title = when {
                level >= 10 -> "Master of Control"
                level >= 7 -> "Unstoppable Builder"
                level >= 5 -> "Momentum Driver"
                level >= 3 -> "Focused Challenger"
                else -> "Rising Starter"
            }
            return LevelInfo(
                level = level,
                title = title,
                currentLevelXp = currentLevelXp,
                xpForNextLevel = xpPerLevel,
                progressFraction = (currentLevelXp.toFloat() / xpPerLevel.toFloat()).coerceIn(0f, 1f)
            )
        }
    }
}

@Immutable
data class MonthlyScoreSummary(
    val plannedCount: Int = 0,
    val completedCount: Int = 0,
    val completionRate: Float = 0f,
    val studyRate: Float = 0f,
    val contentRate: Float = 0f,
    val healthRate: Float = 0f
)

@Immutable
data class UrgeResetState(
    val isOpen: Boolean = false,
    val secondsLeft: Int = 60,
    val isRunning: Boolean = false,
    val completedOnce: Boolean = false
)

@Immutable
data class LifeControlUiState(
    val todayKey: String = DateKeys.today(),
    val greeting: String = MotivationalLibrary.greeting(),
    val dailyQuote: String = MotivationalLibrary.quoteForToday(),
    val stats: UserStatsEntity = UserStatsEntity(),
    val levelInfo: LevelInfo = LevelInfo.fromXp(640),
    val todayTasks: List<DailyTaskEntity> = emptyList(),
    val todayBlocks: List<TimeBlockEntity> = emptyList(),
    val studyPlans: List<StudyPlanEntity> = emptyList(),
    val selectedStudyTrack: String = "All",
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val selectedHabitCategory: String = "All",
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val monthlySummary: MonthlyScoreSummary = MonthlyScoreSummary(),
    val visionEntries: List<VisionEntryEntity> = emptyList(),
    val reflections: List<NightReflectionEntity> = emptyList(),
    val badges: List<BadgeEntity> = emptyList(),
    val urgeCheckIns: List<UrgeCheckInEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val pomodoro: PomodoroUiState = PomodoroUiState(),
    val urgeReset: UrgeResetState = UrgeResetState(),
    val snackbarMessage: String? = null,
    val syncStatusLabel: String = "Offline (Room Local Storage)"
) {
    val todayDailyLog: DailyLogEntity?
        get() = dailyLogs.firstOrNull { it.dateKey == todayKey }
    val topThreePriorities: List<DailyTaskEntity>
        get() = todayTasks.filter { it.isTopPriority }.take(3)

    val dailyCompletionFraction: Float
        get() {
            val taskTotal = todayTasks.size
            val taskDone = todayTasks.count { it.isCompleted }
            val habitTotal = habits.size
            val habitDone = habits.count { h ->
                habitLogs.any { it.habitId == h.id && it.dateKey == todayKey && it.completed }
            }
            val blockTotal = todayBlocks.count { it.category != "Sleep" }
            val blockDone = todayBlocks.count { it.category != "Sleep" && it.isCompleted }
            val denom = (taskTotal + habitTotal + blockTotal).coerceAtLeast(1)
            return ((taskDone + habitDone + blockDone).toFloat() / denom.toFloat()).coerceIn(0f, 1f)
        }

    val dailyCompletionPercent: Int
        get() = (dailyCompletionFraction * 100f).toInt()

    val habitsCompletedToday: Int
        get() = habits.count { h ->
            habitLogs.any { it.habitId == h.id && it.dateKey == todayKey && it.completed }
        }

    val todayReflection: NightReflectionEntity?
        get() = reflections.firstOrNull { it.dateKey == todayKey }
}

object MotivationalLibrary {
    private val quotes = listOf(
        "Small honest blocks today build the life everyone calls lucky next year.",
        "You don't need perfect energy. You need the first 5 minutes.",
        "Protect your morning focus like it's your superpower.",
        "Scroll less, build more. Every page solved and Reel posted counts.",
        "One missed day is a speed bump, never a U-turn. Keep moving.",
        "Discipline is remembering what you want most when you feel lazy.",
        "Show up for future-you with quiet, steady execution today."
    )

    fun greeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            hour < 21 -> "Good evening"
            else -> "Wind-down mode"
        }
    }

    fun quoteForToday(): String {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return quotes[dayOfYear % quotes.size]
    }
}
