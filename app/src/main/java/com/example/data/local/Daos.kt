package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyTaskDao {
    @Query("SELECT * FROM daily_tasks WHERE dateKey = :dateKey ORDER BY isTopPriority DESC, priorityOrder ASC, id ASC")
    fun observeTasksForDate(dateKey: String): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE dateKey >= :startDateKey ORDER BY dateKey DESC")
    fun observeTasksSince(startDateKey: String): Flow<List<DailyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: DailyTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<DailyTaskEntity>)

    @Update
    suspend fun updateTask(task: DailyTaskEntity)

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("SELECT COUNT(*) FROM daily_tasks")
    suspend fun countAll(): Int
}

@Dao
interface TimeBlockDao {
    @Query("SELECT * FROM time_blocks WHERE dateKey = :dateKey ORDER BY startMinutesFromMidnight ASC")
    fun observeBlocksForDate(dateKey: String): Flow<List<TimeBlockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: TimeBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<TimeBlockEntity>)

    @Update
    suspend fun updateBlock(block: TimeBlockEntity)

    @Query("DELETE FROM time_blocks WHERE id = :id")
    suspend fun deleteBlockById(id: Long)
}

@Dao
interface StudyPlanDao {
    @Query("SELECT * FROM study_plans ORDER BY scheduledDateKey ASC, subject ASC, id ASC")
    fun observeAllStudyPlans(): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plans WHERE scheduledDateKey = :dateKey ORDER BY id ASC")
    fun observeStudyPlansForDate(dateKey: String): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plans WHERE examTrack = :track ORDER BY scheduledDateKey ASC")
    fun observeStudyPlansByTrack(track: StudyExamTrack): Flow<List<StudyPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyPlan(plan: StudyPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plans: List<StudyPlanEntity>)

    @Update
    suspend fun updateStudyPlan(plan: StudyPlanEntity)

    @Query("DELETE FROM study_plans WHERE id = :id")
    suspend fun deleteStudyPlanById(id: Long)

    @Query("SELECT COUNT(*) FROM study_plans")
    suspend fun countAll(): Int
}

@Dao
interface DailyLogDao {
    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 30): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeLogForDate(dateKey: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getLogForDateOnce(dateKey: String): DailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<DailyLogEntity>)

    @Query("SELECT COUNT(*) FROM daily_logs")
    suspend fun countAll(): Int
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC LIMIT 30")
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Transaction
    @Query("SELECT * FROM habits ORDER BY id ASC")
    fun observeHabitsWithLogs(): Flow<List<HabitWithLogs>>

    @Query("SELECT * FROM habit_logs WHERE dateKey >= :startDateKey")
    fun observeLogsSince(startDateKey: String): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHabits(habits: List<HabitEntity>): List<Long>

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllLogs(logs: List<HabitLogEntity>)

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey LIMIT 1")
    suspend fun getLog(habitId: Long, dateKey: String): HabitLogEntity?
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY id ASC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Transaction
    @Query("SELECT * FROM goals ORDER BY id ASC")
    fun observeGoalsWithMilestones(): Flow<List<GoalWithMilestones>>

    @Query("SELECT * FROM milestones ORDER BY goalId ASC, id ASC")
    fun observeMilestones(): Flow<List<MilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: MilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMilestones(milestones: List<MilestoneEntity>)

    @Update
    suspend fun updateMilestone(milestone: MilestoneEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)
}

@Dao
interface MotivationDao {
    @Query("SELECT * FROM vision_entries ORDER BY isPinned DESC, updatedAt DESC")
    fun observeVisionEntries(): Flow<List<VisionEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisionEntry(entry: VisionEntryEntity): Long

    @Query("DELETE FROM vision_entries WHERE id = :id")
    suspend fun deleteVisionEntry(id: Long)

    @Query("SELECT * FROM night_reflections ORDER BY dateKey DESC LIMIT 14")
    fun observeReflections(): Flow<List<NightReflectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflection(reflection: NightReflectionEntity)

    @Query("SELECT * FROM badges ORDER BY unlocked DESC, code ASC")
    fun observeBadges(): Flow<List<BadgeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBadges(badges: List<BadgeEntity>)

    @Query("UPDATE badges SET unlocked = 1, unlockedAt = :timestamp WHERE code = :code AND unlocked = 0")
    suspend fun unlockBadge(code: String, timestamp: Long)

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    fun observeUserStats(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    suspend fun getUserStatsOnce(): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserStats(stats: UserStatsEntity)

    @Query("SELECT * FROM urge_checkins ORDER BY createdAt DESC LIMIT 20")
    fun observeUrgeCheckIns(): Flow<List<UrgeCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUrgeCheckIn(checkIn: UrgeCheckInEntity)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM chat_messages")
    suspend fun countAll(): Int
}
