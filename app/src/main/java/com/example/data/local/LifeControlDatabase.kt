package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Database(
    entities = [
        DailyTaskEntity::class,
        TimeBlockEntity::class,
        StudyPlanEntity::class,
        FocusSessionEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        DailyLogEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        VisionEntryEntity::class,
        NightReflectionEntity::class,
        BadgeEntity::class,
        UserStatsEntity::class,
        UrgeCheckInEntity::class,
        ChatMessageEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(LifeControlConverters::class)
abstract class LifeControlDatabase : RoomDatabase() {
    abstract fun dailyTaskDao(): DailyTaskDao
    abstract fun timeBlockDao(): TimeBlockDao
    abstract fun studyPlanDao(): StudyPlanDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun habitDao(): HabitDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun goalDao(): GoalDao
    abstract fun motivationDao(): MotivationDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: LifeControlDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_plans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `chapterTitle` TEXT NOT NULL,
                        `topicFocus` TEXT NOT NULL,
                        `examTrack` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `plannedMinutes` INTEGER NOT NULL,
                        `completedMinutes` INTEGER NOT NULL,
                        `targetQuestions` INTEGER NOT NULL,
                        `solvedQuestions` INTEGER NOT NULL,
                        `revisionCount` INTEGER NOT NULL,
                        `scheduledDateKey` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `xpReward` INTEGER NOT NULL,
                        `syncState` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_plans_scheduledDateKey` ON `study_plans` (`scheduledDateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_plans_subject_chapterTitle` ON `study_plans` (`subject`, `chapterTitle`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `tasksPlanned` INTEGER NOT NULL,
                        `tasksCompleted` INTEGER NOT NULL,
                        `habitsCompleted` INTEGER NOT NULL,
                        `studyMinutesLogged` INTEGER NOT NULL,
                        `reelsMinutesLogged` INTEGER NOT NULL,
                        `focusSessionsCompleted` INTEGER NOT NULL,
                        `distractionsLogged` INTEGER NOT NULL,
                        `urgeResetsWon` INTEGER NOT NULL,
                        `xpEarnedToday` INTEGER NOT NULL,
                        `streakSnapshot` INTEGER NOT NULL,
                        `moodScore` INTEGER NOT NULL,
                        `dailyWinSummary` TEXT NOT NULL,
                        `comebackTriggered` INTEGER NOT NULL,
                        `syncState` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_logs_dateKey` ON `daily_logs` (`dateKey`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `isUser` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): LifeControlDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LifeControlDatabase::class.java,
                    "lifecontrol.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(SeedCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    seedInitialData(database)
                }
            }
        }
    }
}

object DateKeys {
    private fun formatter(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun today(): String = daysAgo(0)

    fun daysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return formatter().format(cal.time)
    }

    fun shortDayLabel(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return SimpleDateFormat("EEE", Locale.US).format(cal.time).take(1)
    }

    fun monthStart(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return formatter().format(cal.time)
    }
}

suspend fun seedInitialData(db: LifeControlDatabase) {
    val taskDao = db.dailyTaskDao()
    val today = DateKeys.today()
    val yesterday = DateKeys.daysAgo(1)

    if (taskDao.countAll() == 0) {
        // User Stats — alive starter progress
        db.motivationDao().upsertUserStats(
            UserStatsEntity(
                id = 1,
                userName = "Achiever",
                totalXp = 640,
                currentStreak = 6,
                bestStreak = 11,
                lastActiveDateKey = yesterday,
                numberOneGoal = "Finish NCERT Motion problems & edit 1 Reel",
                comebackModeActive = false,
                comebackMission = "Complete one 10-minute NCERT formula recap.",
                comebackMissionDone = false
            )
        )

        // Today's Top 3 Non-Negotiables + historical tasks for monthly score summary
        val tasks = mutableListOf(
            DailyTaskEntity(
                title = "Solve 20 NCERT + JEE Foundation Motion numericals",
                category = "Study",
                isTopPriority = true,
                priorityOrder = 1,
                isCompleted = true,
                dateKey = today,
                xpReward = 45
            ),
            DailyTaskEntity(
                title = "Script, shoot & cut 1 high-value study Reel",
                category = "Content",
                isTopPriority = true,
                priorityOrder = 2,
                isCompleted = false,
                dateKey = today,
                xpReward = 40
            ),
            DailyTaskEntity(
                title = "Complete 45 min evening workout & stretch",
                category = "Health",
                isTopPriority = true,
                priorityOrder = 3,
                isCompleted = false,
                dateKey = today,
                xpReward = 30
            )
        )
        for (d in 1..10) {
            val dk = DateKeys.daysAgo(d)
            tasks.add(DailyTaskEntity(title = "Core Study Session #$d", category = "Study", isTopPriority = true, priorityOrder = 1, isCompleted = true, dateKey = dk, xpReward = 30))
            tasks.add(DailyTaskEntity(title = "Content Creation Sprint #$d", category = "Content", isTopPriority = true, priorityOrder = 2, isCompleted = d % 4 != 0, dateKey = dk, xpReward = 30))
            tasks.add(DailyTaskEntity(title = "Daily Movement #$d", category = "Health", isTopPriority = true, priorityOrder = 3, isCompleted = d % 3 != 0, dateKey = dk, xpReward = 25))
        }
        taskDao.insertAll(tasks)

        // Today's Time-Blocked Daily Routine
        db.timeBlockDao().insertAll(
            listOf(
                TimeBlockEntity(title = "Morning Sunlight, Water & Stretch", startTimeLabel = "06:15", endTimeLabel = "06:45", startMinutesFromMidnight = 6 * 60 + 15, durationMinutes = 30, category = "Rest", isCompleted = true, dateKey = today, notes = "Zero phone for first 30 minutes."),
                TimeBlockEntity(title = "Class 9 NCERT Physics — Revision Sprint", startTimeLabel = "06:45", endTimeLabel = "07:45", startMinutesFromMidnight = 6 * 60 + 45, durationMinutes = 60, category = "Study", isCompleted = true, dateKey = today, notes = "Motion graphs & derivations."),
                TimeBlockEntity(title = "School Classes & Active Notes", startTimeLabel = "08:15", endTimeLabel = "14:15", startMinutesFromMidnight = 8 * 60 + 15, durationMinutes = 360, category = "School", isCompleted = true, dateKey = today, notes = "Sit front row, mark tricky doubts immediately."),
                TimeBlockEntity(title = "Power Lunch & Screen-Free Reset", startTimeLabel = "14:30", endTimeLabel = "15:30", startMinutesFromMidnight = 14 * 60 + 30, durationMinutes = 60, category = "Rest", isCompleted = false, dateKey = today, notes = "Hydrate and take a 20-min power nap."),
                TimeBlockEntity(title = "JEE Foundation — Maths Problem Solving", startTimeLabel = "15:30", endTimeLabel = "17:10", startMinutesFromMidnight = 15 * 60 + 30, durationMinutes = 100, category = "Study", isCompleted = false, dateKey = today, notes = "Two 50/10 deep focus blocks. Phone in another room."),
                TimeBlockEntity(title = "Reels Creation: Script, Shoot & Edit", startTimeLabel = "17:30", endTimeLabel = "19:00", startMinutesFromMidnight = 17 * 60 + 30, durationMinutes = 90, category = "Content", isCompleted = false, dateKey = today, notes = "Hook in first 2s. Post before dinner."),
                TimeBlockEntity(title = "Workout, Walk & Dinner", startTimeLabel = "19:00", endTimeLabel = "20:30", startMinutesFromMidnight = 19 * 60, durationMinutes = 90, category = "Rest", isCompleted = false, dateKey = today, notes = "Move your body and disconnect."),
                TimeBlockEntity(title = "NCERT Chemistry Recap & Flashcards", startTimeLabel = "20:30", endTimeLabel = "21:30", startMinutesFromMidnight = 20 * 60 + 30, durationMinutes = 60, category = "Study", isCompleted = false, dateKey = today, notes = "Active recall without looking at notes."),
                TimeBlockEntity(title = "Night Reflection & Lights Out", startTimeLabel = "22:00", endTimeLabel = "06:00", startMinutesFromMidnight = 22 * 60, durationMinutes = 480, category = "Sleep", isCompleted = false, dateKey = today, notes = "Full 8 hours for sharper memory consolidation.")
            )
        )

        // Focus Sessions History
        db.focusSessionDao().insertAll(
            listOf(
                FocusSessionEntity(label = "NCERT Motion Graphs", modeLabel = "50/10", plannedMinutes = 50, completedMinutes = 50, stayedFocused = true, distractionsCount = 0, xpEarned = 65, dateKey = today, completedAt = System.currentTimeMillis() - 3_600_000L * 4),
                FocusSessionEntity(label = "JEE Quadratic Basics", modeLabel = "25/5", plannedMinutes = 25, completedMinutes = 25, stayedFocused = true, distractionsCount = 1, xpEarned = 35, dateKey = yesterday, completedAt = System.currentTimeMillis() - 86_400_000L),
                FocusSessionEntity(label = "Reel Script Outline", modeLabel = "25/5", plannedMinutes = 25, completedMinutes = 25, stayedFocused = true, distractionsCount = 0, xpEarned = 40, dateKey = DateKeys.daysAgo(2), completedAt = System.currentTimeMillis() - 86_400_000L * 2)
            )
        )

        // Habits across all 5 categories + 7-day heatmap history
        val habitIds = db.habitDao().insertAllHabits(
            listOf(
                HabitEntity(name = "2h Deep NCERT / JEE Study", category = "Study", streakDays = 6, bestStreakDays = 14, tinyActionHint = "Open your notebook and solve just 2 questions."),
                HabitEntity(name = "No Scrolling Before School", category = "Digital Detox", streakDays = 5, bestStreakDays = 9, tinyActionHint = "Charge your phone outside reach tonight."),
                HabitEntity(name = "40 min Exercise / Outdoor Walk", category = "Health", streakDays = 4, bestStreakDays = 10, tinyActionHint = "Put on shoes and do 10 squats + 10 pushups."),
                HabitEntity(name = "Daily Reel Idea or Draft", category = "Creativity", streakDays = 7, bestStreakDays = 7, tinyActionHint = "Write 1 punchy 3-second hook in notes."),
                HabitEntity(name = "Night 1-Minute Reflection", category = "Mindset", streakDays = 6, bestStreakDays = 11, tinyActionHint = "Write just one single win from today."),
                HabitEntity(name = "Drink 2.5L Water", category = "Health", streakDays = 3, bestStreakDays = 8, tinyActionHint = "Drink one full glass of water right now.")
            )
        )

        val logs = mutableListOf<HabitLogEntity>()
        val completionPatterns = listOf(
            listOf(true, true, true, true, true, true, true),
            listOf(false, true, true, true, true, true, false),
            listOf(false, true, false, true, true, true, true),
            listOf(true, true, true, true, true, true, true),
            listOf(true, true, true, true, true, true, false),
            listOf(true, false, true, true, true, false, true)
        )
        habitIds.forEachIndexed { idx, hId ->
            val pattern = completionPatterns[idx]
            for (daysAgo in 0..6) {
                if (pattern[6 - daysAgo]) {
                    logs.add(HabitLogEntity(habitId = hId, dateKey = DateKeys.daysAgo(daysAgo), completed = true))
                }
            }
        }
        db.habitDao().insertAllLogs(logs)

        // Goals & Weekly Milestones
        val g1 = db.goalDao().insertGoal(GoalEntity(title = "Ace Class 9 NCERT + JEE Foundation", category = "Study", deadlineLabel = "Target: End of Term", description = "Master Physics, Chemistry & Maths fundamentals with daily problem sets."))
        val g2 = db.goalDao().insertGoal(GoalEntity(title = "Publish 20 High-Quality Study Reels", category = "Content", deadlineLabel = "Target: Next 60 Days", description = "Consistent storytelling: hook fast, teach one clear idea, edit cleanly."))
        val g3 = db.goalDao().insertGoal(GoalEntity(title = "Build Unbreakable Daily Energy", category = "Health", deadlineLabel = "Target: 30-Day Streak", description = "Sleep 8 hours, hydrate early, and train 5+ days a week."))

        db.goalDao().insertAllMilestones(
            listOf(
                MilestoneEntity(goalId = g1, title = "Complete NCERT Physics Ch. 7 (Motion)", weekLabel = "Week 1", isDone = true),
                MilestoneEntity(goalId = g1, title = "Solve 50 JEE Foundation Kinematics Qs", weekLabel = "Week 2", isDone = false),
                MilestoneEntity(goalId = g1, title = "Finish Force & Laws of Motion notes", weekLabel = "Week 3", isDone = false),
                MilestoneEntity(goalId = g2, title = "Batch script 5 relatable study hooks", weekLabel = "Week 1", isDone = true),
                MilestoneEntity(goalId = g2, title = "Shoot & edit Reels #1–#4 cleanly", weekLabel = "Week 2", isDone = true),
                MilestoneEntity(goalId = g2, title = "Post 3 Reels consistently this week", weekLabel = "Week 3", isDone = false),
                MilestoneEntity(goalId = g3, title = "7 consecutive mornings with no scrolling", weekLabel = "Week 1", isDone = false),
                MilestoneEntity(goalId = g3, title = "Hit 5 workouts this week", weekLabel = "Week 2", isDone = false)
            )
        )

        db.motivationDao().upsertVisionEntry(
            VisionEntryEntity(
                title = "Prove what disciplined consistency can build",
                reasonText = "I refuse to let random scrolling decide my future. Every focused hour compounds — for my JEE dream, my creative voice, and the person I respect most: my future self.",
                localImagePath = null,
                isPinned = true
            )
        )

        db.motivationDao().upsertReflection(
            NightReflectionEntity(
                dateKey = yesterday,
                winText = "Finished my entire Motion revision without checking Instagram once.",
                distractionToCut = "Leave phone in the hallway before evening study block.",
                moodScore = 4
            )
        )

        db.motivationDao().upsertBadges(
            listOf(
                BadgeEntity(code = "FIRST_FOCUS", title = "Spark Ignited", description = "Completed your first focused Pomodoro session.", iconKey = "bolt", unlocked = true, unlockedAt = System.currentTimeMillis() - 86_400_000L * 4),
                BadgeEntity(code = "CONSISTENCY_BUILDER", title = "Consistency Builder", description = "Checked in habits across 5+ days in a single week.", iconKey = "trending", unlocked = true, unlockedAt = System.currentTimeMillis() - 86_400_000L),
                BadgeEntity(code = "WARRIOR_7", title = "7-Day Warrior", description = "Hold a 7-day daily streak without breaking momentum.", iconKey = "flame", unlocked = false),
                BadgeEntity(code = "DEEP_FOCUS_MASTER", title = "Deep Focus Master", description = "Finish 5 distraction-free focus blocks.", iconKey = "target", unlocked = false),
                BadgeEntity(code = "REFLECTION_SAGE", title = "Clear Mind", description = "Log 3 night reflections before sleep.", iconKey = "moon", unlocked = false),
                BadgeEntity(code = "LEVEL_5_ELITE", title = "Momentum Driver", description = "Reach Level 5 (1,000+ total XP earned).", iconKey = "trophy", unlocked = false)
            )
        )
    }

    // Seed structured study plans independently so upgraded v1->v2 installs get them too
    if (db.studyPlanDao().countAll() == 0) {
        db.studyPlanDao().insertAll(
            listOf(
                StudyPlanEntity(
                    subject = "Physics",
                    chapterTitle = "Motion",
                    topicFocus = "Velocity-time graphs & 3 equations of motion",
                    examTrack = StudyExamTrack.NCERT_CLASS_9,
                    status = StudyPlanStatus.IN_PROGRESS,
                    plannedMinutes = 60,
                    completedMinutes = 40,
                    targetQuestions = 20,
                    solvedQuestions = 14,
                    revisionCount = 1,
                    scheduledDateKey = today,
                    notes = "Derive v² - u² = 2as without looking at notes."
                ),
                StudyPlanEntity(
                    subject = "Maths",
                    chapterTitle = "Quadratic Equations",
                    topicFocus = "Roots & discriminant foundation problems",
                    examTrack = StudyExamTrack.JEE_FOUNDATION,
                    status = StudyPlanStatus.PLANNED,
                    plannedMinutes = 100,
                    completedMinutes = 0,
                    targetQuestions = 25,
                    solvedQuestions = 0,
                    revisionCount = 0,
                    scheduledDateKey = today,
                    notes = "Focus on time per question."
                ),
                StudyPlanEntity(
                    subject = "Chemistry",
                    chapterTitle = "Atoms and Molecules",
                    topicFocus = "Valency & chemical formula flashcards",
                    examTrack = StudyExamTrack.NCERT_CLASS_9,
                    status = StudyPlanStatus.NEEDS_REVISION,
                    plannedMinutes = 45,
                    completedMinutes = 45,
                    targetQuestions = 15,
                    solvedQuestions = 15,
                    revisionCount = 2,
                    scheduledDateKey = today,
                    notes = "Quick active recall before sleep."
                ),
                StudyPlanEntity(
                    subject = "Creator Lab",
                    chapterTitle = "Study Tip Reel #5",
                    topicFocus = "2-second hook + visual pacing outline",
                    examTrack = StudyExamTrack.REELS_RESEARCH,
                    status = StudyPlanStatus.PLANNED,
                    plannedMinutes = 45,
                    completedMinutes = 10,
                    targetQuestions = 3,
                    solvedQuestions = 1,
                    revisionCount = 0,
                    scheduledDateKey = today,
                    notes = "Write 3 hook variations, shoot best one."
                )
            )
        )
    }

    // Seed 7 days of daily rollup logs for analytics & comeback tracking
    if (db.dailyLogDao().countAll() == 0) {
        db.dailyLogDao().insertAll(
            (0..6).map { daysAgo ->
                DailyLogEntity(
                    dateKey = DateKeys.daysAgo(daysAgo),
                    tasksPlanned = 3,
                    tasksCompleted = if (daysAgo == 0) 1 else if (daysAgo % 3 == 0) 2 else 3,
                    habitsCompleted = when (daysAgo) {
                        0 -> 4
                        1 -> 5
                        2 -> 4
                        3 -> 6
                        4 -> 4
                        5 -> 5
                        else -> 3
                    },
                    studyMinutesLogged = if (daysAgo == 0) 50 else 95 + (daysAgo % 3) * 25,
                    reelsMinutesLogged = if (daysAgo % 2 == 0) 45 else 20,
                    focusSessionsCompleted = if (daysAgo == 0) 1 else 2,
                    distractionsLogged = if (daysAgo % 2 == 0) 0 else 1,
                    urgeResetsWon = if (daysAgo <= 2) 1 else 0,
                    xpEarnedToday = if (daysAgo == 0) 90 else 110 + (daysAgo % 4) * 15,
                    streakSnapshot = (6 - daysAgo).coerceAtLeast(1),
                    moodScore = if (daysAgo == 0) 0 else 4,
                    dailyWinSummary = if (daysAgo == 1) "Finished Motion revision distraction-free." else ""
                )
            }
        )
    }

    if (db.chatMessageDao().countAll() == 0) {
        db.chatMessageDao().insertMessage(
            ChatMessageEntity(
                isUser = false,
                text = "Hey! I'm your LifeControl Coach. No API key, no token, and no in-app message limit — ask me anything about NCERT, JEE prep, Reels hooks, daily routines, or motivation whenever you need a boost."
            )
        )
    }
}
