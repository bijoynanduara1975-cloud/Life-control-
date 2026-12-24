package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Daily non-negotiable priority / task entity.
 */
@Entity(tableName = "daily_tasks")
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val isTopPriority: Boolean = false,
    val priorityOrder: Int = 0,
    val isCompleted: Boolean = false,
    val dateKey: String,
    val xpReward: Int = 25,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Time-blocked daily routine entry (School, Study, Content, Rest, Sleep).
 */
@Entity(tableName = "time_blocks")
data class TimeBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val startMinutesFromMidnight: Int,
    val durationMinutes: Int,
    val category: String,
    val isCompleted: Boolean = false,
    val dateKey: String,
    val notes: String = ""
)

/**
 * Structured study plan entry covering Class 9 NCERT, JEE Foundation, chapters, and question targets.
 */
@Entity(
    tableName = "study_plans",
    indices = [
        Index(value = ["scheduledDateKey"]),
        Index(value = ["subject", "chapterTitle"])
    ]
)
data class StudyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val chapterTitle: String,
    val topicFocus: String = "",
    val examTrack: StudyExamTrack = StudyExamTrack.NCERT_CLASS_9,
    val status: StudyPlanStatus = StudyPlanStatus.PLANNED,
    val plannedMinutes: Int = 60,
    val completedMinutes: Int = 0,
    val targetQuestions: Int = 20,
    val solvedQuestions: Int = 0,
    val revisionCount: Int = 0,
    val scheduledDateKey: String,
    val notes: String = "",
    val xpReward: Int = 45,
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Pomodoro focus session record linked to distractions and earned XP.
 */
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val modeLabel: String,
    val plannedMinutes: Int,
    val completedMinutes: Int,
    val stayedFocused: Boolean,
    val distractionsCount: Int = 0,
    val xpEarned: Int = 40,
    val dateKey: String,
    val completedAt: Long = System.currentTimeMillis()
)

/**
 * Habit definition with streak tracking and 5-minute starter cue.
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val targetPerWeek: Int = 7,
    val xpReward: Int = 20,
    val tinyActionHint: String = "Do just 5 minutes right now",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Daily completion entry for a specific habit (unique per habitId + dateKey).
 */
@Entity(
    tableName = "habit_logs",
    indices = [Index(value = ["habitId", "dateKey"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateKey: String,
    val completed: Boolean
)

/**
 * Daily rollup log capturing overall progress, study time, distractions, mood, and streak snapshot.
 */
@Entity(
    tableName = "daily_logs",
    indices = [Index(value = ["dateKey"], unique = true)]
)
data class DailyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val tasksPlanned: Int = 0,
    val tasksCompleted: Int = 0,
    val habitsCompleted: Int = 0,
    val studyMinutesLogged: Int = 0,
    val reelsMinutesLogged: Int = 0,
    val focusSessionsCompleted: Int = 0,
    val distractionsLogged: Int = 0,
    val urgeResetsWon: Int = 0,
    val xpEarnedToday: Int = 0,
    val streakSnapshot: Int = 0,
    val moodScore: Int = 0, // 0 = not logged yet, 1..5 = logged
    val dailyWinSummary: String = "",
    val comebackTriggered: Boolean = false,
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Long-term goal and its weekly milestone breakdown.
 */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val deadlineLabel: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "milestones",
    indices = [Index(value = ["goalId"])],
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val weekLabel: String,
    val isDone: Boolean = false
)

/**
 * Pinned "My Why" vision entry with optional locally saved photo path.
 */
@Entity(tableName = "vision_entries")
data class VisionEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val reasonText: String,
    val localImagePath: String? = null,
    val isPinned: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 1-minute night reflection check-in entity.
 */
@Entity(
    tableName = "night_reflections",
    indices = [Index(value = ["dateKey"], unique = true)]
)
data class NightReflectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val winText: String,
    val distractionToCut: String,
    val moodScore: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "badges")
data class BadgeEntity(
    @PrimaryKey val code: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val unlocked: Boolean = false,
    val unlockedAt: Long? = null
)

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val userName: String = "Champion",
    val totalXp: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastActiveDateKey: String = "",
    val numberOneGoal: String = "Finish NCERT Motion exercises + post 1 Reel",
    val comebackModeActive: Boolean = false,
    val comebackMission: String = "Finish 1 tiny 10-minute NCERT revision block.",
    val comebackMissionDone: Boolean = false
)

@Entity(tableName = "urge_checkins")
data class UrgeCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chosenAction: String,
    val stayedStrong: Boolean,
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Local conversation message for the LifeControl Coach chatbot.
 */
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isUser: Boolean,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

// --- Room Relation & Composite Data Models ---

data class HabitWithLogs(
    @Embedded val habit: HabitEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "habitId"
    )
    val logs: List<HabitLogEntity>
)

data class GoalWithMilestones(
    @Embedded val goal: GoalEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "goalId"
    )
    val milestones: List<MilestoneEntity>
)

data class DailyOverviewModel(
    val dateKey: String,
    val dailyLog: DailyLogEntity?,
    val priorities: List<DailyTaskEntity>,
    val timeBlocks: List<TimeBlockEntity>,
    val studyPlans: List<StudyPlanEntity>,
    val reflection: NightReflectionEntity?
) {
    val taskCompletionRate: Float
        get() = if (priorities.isEmpty()) 0f
        else priorities.count { it.isCompleted }.toFloat() / priorities.size.toFloat()

    val studyQuestionProgress: Float
        get() {
            val target = studyPlans.sumOf { it.targetQuestions }
            if (target == 0) return 0f
            return (studyPlans.sumOf { it.solvedQuestions }.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
}
