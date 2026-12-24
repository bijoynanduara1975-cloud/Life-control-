package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LifeControlApp
import com.example.data.local.AppPreferences
import com.example.data.local.DailyLogEntity
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DateKeys
import com.example.data.local.HabitEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.StudyExamTrack
import com.example.data.local.StudyPlanEntity
import com.example.data.local.TimeBlockEntity
import com.example.data.local.UserStatsEntity
import com.example.notifications.ReminderScheduler
import com.example.ui.model.LevelInfo
import com.example.ui.model.LifeControlUiState
import com.example.ui.model.MonthlyScoreSummary
import com.example.ui.model.PomodoroMode
import com.example.ui.model.PomodoroUiState
import com.example.ui.model.UrgeResetState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LifeControlViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LifeControlApp
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository

    private val selectedHabitCategory = MutableStateFlow("All")
    private val selectedStudyTrack = MutableStateFlow("All")
    private val pomodoroState = MutableStateFlow(PomodoroUiState())
    private val urgeResetState = MutableStateFlow(UrgeResetState())
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private var timerJob: Job? = null
    private var urgeJob: Job? = null

    private val coreDataFlow = combine(
        repository.observeUserStats(),
        repository.observeTodayTasks(),
        repository.observeMonthTasks(),
        repository.observeTodayBlocks(),
        repository.observeRecentFocusSessions()
    ) { stats, todayTasks, monthTasks, blocks, sessions ->
        CoreBundle(
            stats = stats ?: UserStatsEntity(),
            todayTasks = todayTasks,
            monthTasks = monthTasks,
            blocks = blocks,
            sessions = sessions
        )
    }

    private val studyAndLogFlow = combine(
        repository.observeAllStudyPlans(),
        repository.observeRecentDailyLogs(14),
        selectedStudyTrack
    ) { plans, logs, track ->
        StudyLogBundle(plans, logs, track)
    }

    private val habitGoalFlow = combine(
        repository.observeHabits(),
        repository.observeLast7DaysHabitLogs(),
        repository.observeGoals(),
        repository.observeMilestones()
    ) { habits, logs, goals, milestones ->
        HabitGoalBundle(habits, logs, goals, milestones)
    }

    private val motivationFlow = combine(
        repository.observeVisionEntries(),
        repository.observeReflections(),
        repository.observeBadges(),
        repository.observeUrgeCheckIns(),
        prefsRepo.preferences
    ) { visions, reflections, badges, urges, prefs ->
        MotivationBundle(visions, reflections, badges, urges, prefs)
    }

    private val transientFlow = combine(
        selectedHabitCategory,
        pomodoroState,
        urgeResetState,
        snackbarMessage
    ) { cat, pomo, urge, msg ->
        TransientBundle(cat, pomo, urge, msg)
    }

    val uiState: StateFlow<LifeControlUiState> = combine(
        coreDataFlow,
        studyAndLogFlow,
        habitGoalFlow,
        motivationFlow,
        transientFlow
    ) { core, sl, hg, mot, tr ->
        val planned = core.monthTasks.size
        val completed = core.monthTasks.count { it.isCompleted }
        fun catRate(cat: String): Float {
            val subset = core.monthTasks.filter { it.category.equals(cat, ignoreCase = true) }
            return if (subset.isEmpty()) 0f else subset.count { it.isCompleted }.toFloat() / subset.size.toFloat()
        }

        LifeControlUiState(
            stats = core.stats,
            levelInfo = LevelInfo.fromXp(core.stats.totalXp),
            todayTasks = core.todayTasks,
            todayBlocks = core.blocks,
            studyPlans = sl.plans,
            selectedStudyTrack = sl.selectedTrack,
            dailyLogs = sl.logs,
            recentSessions = core.sessions,
            habits = hg.habits,
            habitLogs = hg.logs,
            selectedHabitCategory = tr.selectedCategory,
            goals = hg.goals,
            milestones = hg.milestones,
            monthlySummary = MonthlyScoreSummary(
                plannedCount = planned,
                completedCount = completed,
                completionRate = if (planned == 0) 0f else completed.toFloat() / planned.toFloat(),
                studyRate = catRate("Study"),
                contentRate = catRate("Content"),
                healthRate = catRate("Health")
            ),
            visionEntries = mot.visions,
            reflections = mot.reflections,
            badges = mot.badges,
            urgeCheckIns = mot.urges,
            preferences = mot.prefs,
            pomodoro = tr.pomodoro,
            urgeReset = tr.urgeReset,
            snackbarMessage = tr.snackbar,
            syncStatusLabel = repository.syncAdapter.statusLabel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LifeControlUiState()
    )

    // --- Home / Tasks ---
    fun toggleTask(task: DailyTaskEntity) {
        viewModelScope.launch {
            repository.toggleTask(task)
            if (!task.isCompleted) emitMessage("+${task.xpReward} XP earned — great momentum!")
        }
    }

    fun addTask(title: String, category: String, isTopPriority: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title, category, isTopPriority)
            emitMessage("Priority added to today's plan")
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun updateNumberOneGoal(goalText: String) {
        if (goalText.isBlank()) return
        viewModelScope.launch {
            repository.updateNumberOneGoal(goalText)
            emitMessage("#1 Goal updated")
        }
    }

    fun completeComebackMission() {
        viewModelScope.launch {
            repository.completeComebackMission()
            emitMessage("Welcome back! +50 XP comeback bonus unlocked.")
        }
    }

    fun toggleComebackPreview() {
        viewModelScope.launch {
            repository.previewComebackMode()
            emitMessage("Comeback Mode preview activated (no guilt!)")
        }
    }

    // --- Study Plans ---
    fun selectStudyTrack(trackLabel: String) {
        selectedStudyTrack.value = trackLabel
    }

    fun addStudyPlan(
        subject: String,
        chapterTitle: String,
        topicFocus: String,
        examTrack: StudyExamTrack,
        targetQuestions: Int,
        plannedMinutes: Int
    ) {
        if (chapterTitle.isBlank()) return
        viewModelScope.launch {
            repository.saveStudyPlan(
                StudyPlanEntity(
                    subject = subject.ifBlank { "Study" },
                    chapterTitle = chapterTitle.trim(),
                    topicFocus = topicFocus.trim(),
                    examTrack = examTrack,
                    targetQuestions = targetQuestions.coerceAtLeast(1),
                    plannedMinutes = plannedMinutes.coerceAtLeast(15),
                    scheduledDateKey = DateKeys.today()
                )
            )
            emitMessage("Study plan saved to Room DB")
        }
    }

    fun incrementStudyQuestions(plan: StudyPlanEntity, delta: Int) {
        viewModelScope.launch {
            repository.incrementStudyPlanQuestions(plan, delta)
            if (delta > 0) emitMessage("+$delta Qs logged · keep going!")
        }
    }

    fun cycleStudyStatus(plan: StudyPlanEntity) {
        viewModelScope.launch {
            repository.cycleStudyPlanStatus(plan)
            emitMessage("Chapter status updated")
        }
    }

    fun deleteStudyPlan(id: Long) {
        viewModelScope.launch { repository.deleteStudyPlan(id) }
    }

    // --- Quick Daily Log Actions ---
    fun logQuickStudy(minutes: Int = 30) {
        viewModelScope.launch {
            repository.logQuickStudyMinutes(minutes)
            emitMessage("+${minutes}m study logged (+20 XP)")
        }
    }

    fun logQuickReels(minutes: Int = 20) {
        viewModelScope.launch {
            repository.logQuickReelsMinutes(minutes)
            emitMessage("+${minutes}m Reels creation logged (+15 XP)")
        }
    }

    // --- Planner & Time Blocks ---
    fun toggleTimeBlock(block: TimeBlockEntity) {
        viewModelScope.launch {
            repository.toggleTimeBlock(block)
            if (!block.isCompleted) emitMessage("Block finished! +25 XP")
        }
    }

    fun addTimeBlock(title: String, startHour: Int, startMinute: Int, durationMinutes: Int, category: String, notes: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTimeBlock(
                title = title,
                startMinutes = startHour * 60 + startMinute,
                durationMinutes = durationMinutes.coerceIn(15, 480),
                category = category,
                notes = notes
            )
            emitMessage("Time block scheduled")
        }
    }

    fun deleteTimeBlock(id: Long) {
        viewModelScope.launch { repository.deleteTimeBlock(id) }
    }

    // --- Pomodoro Timer ---
    fun selectPomodoroMode(mode: PomodoroMode) {
        timerJob?.cancel()
        val totalSec = mode.focusMinutes * 60
        pomodoroState.update {
            it.copy(
                mode = mode,
                isBreakPhase = false,
                isRunning = false,
                remainingSeconds = totalSec,
                totalSeconds = totalSec,
                showCheckInPrompt = false
            )
        }
    }

    fun setPomodoroLabel(label: String) {
        pomodoroState.update { it.copy(sessionLabel = label) }
    }

    fun togglePomodoroRunning() {
        val current = pomodoroState.value
        if (current.isRunning) {
            timerJob?.cancel()
            pomodoroState.update { it.copy(isRunning = false) }
        } else {
            pomodoroState.update { it.copy(isRunning = true, showCheckInPrompt = false) }
            startPomodoroLoop()
        }
    }

    fun resetPomodoro() {
        timerJob?.cancel()
        val current = pomodoroState.value
        val totalSec = (if (current.isBreakPhase) current.mode.breakMinutes else current.mode.focusMinutes) * 60
        pomodoroState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = totalSec,
                totalSeconds = totalSec,
                showCheckInPrompt = false
            )
        }
    }

    fun logDistractionTap() {
        pomodoroState.update { it.copy(distractionCount = it.distractionCount + 1) }
        emitMessage("Noticed & logged. Refocus on the next 5 minutes.")
    }

    fun openEarlyCheckIn() {
        timerJob?.cancel()
        pomodoroState.update { it.copy(isRunning = false, showCheckInPrompt = true) }
    }

    fun finishPomodoroCheckIn(stayedFocused: Boolean) {
        val snap = pomodoroState.value
        val elapsedMinutes = (((snap.totalSeconds - snap.remainingSeconds) / 60).coerceAtLeast(1))
            .coerceAtMost(snap.mode.focusMinutes)
        val completedMinutes = if (snap.remainingSeconds == 0) snap.mode.focusMinutes else elapsedMinutes

        viewModelScope.launch {
            repository.recordFocusSession(
                label = snap.sessionLabel,
                modeLabel = snap.mode.label,
                plannedMinutes = snap.mode.focusMinutes,
                completedMinutes = completedMinutes,
                stayedFocused = stayedFocused,
                distractionsCount = snap.distractionCount
            )
            emitMessage(if (stayedFocused) "Deep focus saved! Bonus XP earned." else "Session logged — every retry trains focus.")
        }

        val breakSec = snap.mode.breakMinutes * 60
        pomodoroState.update {
            it.copy(
                isRunning = false,
                isBreakPhase = !it.isBreakPhase,
                remainingSeconds = if (!it.isBreakPhase) breakSec else it.mode.focusMinutes * 60,
                totalSeconds = if (!it.isBreakPhase) breakSec else it.mode.focusMinutes * 60,
                distractionCount = 0,
                showCheckInPrompt = false
            )
        }
    }

    fun dismissCheckInPrompt() {
        pomodoroState.update { it.copy(showCheckInPrompt = false) }
    }

    private fun startPomodoroLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (pomodoroState.value.isRunning && pomodoroState.value.remainingSeconds > 0) {
                delay(1000L)
                pomodoroState.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(remainingSeconds = next)
                }
            }
            if (pomodoroState.value.remainingSeconds == 0 && pomodoroState.value.isRunning) {
                val finishedBreak = pomodoroState.value.isBreakPhase
                pomodoroState.update {
                    it.copy(isRunning = false, showCheckInPrompt = !finishedBreak)
                }
                if (uiState.value.preferences.pomodoroAlertsEnabled) {
                    ReminderScheduler.showImmediateNotification(
                        app,
                        type = "focus_done",
                        title = if (finishedBreak) "Break finished — back in!" else "Focus session complete!",
                        body = if (finishedBreak) "Ready for another sharp study block?"
                        else "You finished \"${pomodoroState.value.sessionLabel}\". Tap to claim your XP."
                    )
                }
                if (finishedBreak) {
                    emitMessage("Break complete! Ready for the next round.")
                    resetPomodoro()
                }
            }
        }
    }

    // --- Habits & Urge Reset ---
    fun selectHabitCategory(category: String) {
        selectedHabitCategory.value = category
    }

    fun toggleHabitToday(habit: HabitEntity) {
        viewModelScope.launch { repository.toggleHabitToday(habit) }
    }

    fun addHabit(name: String, category: String, tinyActionHint: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addHabit(name, category, tinyActionHint)
            emitMessage("Habit added to your daily tracker")
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    fun openUrgeReset() {
        urgeJob?.cancel()
        urgeResetState.value = UrgeResetState(isOpen = true, secondsLeft = 60, isRunning = true)
        urgeJob = viewModelScope.launch {
            while (urgeResetState.value.isOpen && urgeResetState.value.secondsLeft > 0) {
                delay(1000L)
                urgeResetState.update { s ->
                    val next = (s.secondsLeft - 1).coerceAtLeast(0)
                    s.copy(secondsLeft = next, isRunning = next > 0, completedOnce = next == 0)
                }
            }
        }
    }

    fun closeUrgeReset() {
        urgeJob?.cancel()
        urgeResetState.value = UrgeResetState(isOpen = false)
    }

    fun completeUrgeReset(chosenAction: String) {
        urgeJob?.cancel()
        viewModelScope.launch {
            repository.recordUrgeCheckIn(chosenAction, stayedStrong = true)
            emitMessage("Urge conquered! +30 XP willpower boost.")
        }
        urgeResetState.value = UrgeResetState(isOpen = false)
    }

    // --- Goals & Milestones ---
    fun addGoal(title: String, category: String, deadline: String, firstMilestone: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addGoal(title, category, deadline, firstMilestone)
            emitMessage("New goal added to your Life Radar")
        }
    }

    fun addMilestone(goalId: Long, title: String, weekLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addMilestone(goalId, title, weekLabel)
            emitMessage("Weekly milestone added")
        }
    }

    fun toggleMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            repository.toggleMilestone(milestone)
            if (!milestone.isDone) emitMessage("Milestone hit! +50 XP")
        }
    }

    // --- Motivation, Vision & Reflection ---
    fun saveVision(id: Long, title: String, reason: String, existingImagePath: String?) {
        viewModelScope.launch {
            repository.saveVisionEntry(title, reason, existingId = id, localImagePath = existingImagePath)
            emitMessage("Vision card saved")
        }
    }

    fun saveVisionPhoto(uri: Uri, entryId: Long, title: String, reason: String) {
        viewModelScope.launch {
            val savedPath = repository.copyPickedPhotoToInternal(uri)
            if (savedPath != null) {
                repository.saveVisionEntry(title, reason, existingId = entryId, localImagePath = savedPath)
                emitMessage("Inspiring photo saved offline")
            } else {
                emitMessage("Couldn't save that photo — please try another")
            }
        }
    }

    fun saveNightReflection(win: String, distractionToCut: String, moodScore: Int) {
        if (win.isBlank() && distractionToCut.isBlank()) return
        viewModelScope.launch {
            repository.saveNightReflection(win, distractionToCut, moodScore)
            emitMessage("Night check-in logged! +35 XP. Rest well.")
        }
    }

    // --- Preferences & Push Notifications ---
    fun toggleDarkMode() {
        viewModelScope.launch { prefsRepo.setDarkMode(!uiState.value.preferences.isDarkMode) }
    }

    fun setMorningReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMorningReminder(enabled)
            ReminderScheduler.syncReminders(app, uiState.value.preferences.copy(morningReminderEnabled = enabled))
        }
    }

    fun setStudyReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setStudyReminder(enabled)
            ReminderScheduler.syncReminders(app, uiState.value.preferences.copy(studyReminderEnabled = enabled))
        }
    }

    fun setStreakReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setStreakReminder(enabled)
            ReminderScheduler.syncReminders(app, uiState.value.preferences.copy(streakReminderEnabled = enabled))
        }
    }

    fun setNightReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNightReminder(enabled)
            ReminderScheduler.syncReminders(app, uiState.value.preferences.copy(nightReminderEnabled = enabled))
        }
    }

    fun setPomodoroAlerts(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPomodoroAlerts(enabled) }
    }

    fun cycleReminderTime(type: String) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val updated = when (type) {
                ReminderScheduler.TYPE_MORNING -> {
                    val nextHour = when (prefs.morningHour) { 5 -> 6; 6 -> 7; 7 -> 8; else -> 5 }
                    prefsRepo.setMorningTime(nextHour, 30)
                    prefs.copy(morningHour = nextHour, morningMinute = 30)
                }
                ReminderScheduler.TYPE_STUDY -> {
                    val nextHour = when (prefs.studyHour) { 14 -> 15; 15 -> 16; 16 -> 17; 17 -> 18; else -> 14 }
                    prefsRepo.setStudyTime(nextHour, 30)
                    prefs.copy(studyHour = nextHour, studyMinute = 30)
                }
                else -> {
                    val nextHour = when (prefs.nightHour) { 21 -> 22; 22 -> 20; else -> 21 }
                    prefsRepo.setNightTime(nextHour, 30)
                    prefs.copy(nightHour = nextHour, nightMinute = 30)
                }
            }
            ReminderScheduler.syncReminders(app, updated)
            emitMessage("Reminder time updated")
        }
    }

    fun sendTestNotification(type: String) {
        val posted = ReminderScheduler.showImmediateNotification(app, type)
        emitMessage(
            if (posted) "Push notification sent! Pull down your notification shade."
            else "Enable notification permission to preview push alerts."
        )
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    private fun emitMessage(message: String) {
        snackbarMessage.value = message
    }

    override fun onCleared() {
        timerJob?.cancel()
        urgeJob?.cancel()
        super.onCleared()
    }

    private data class CoreBundle(
        val stats: UserStatsEntity,
        val todayTasks: List<DailyTaskEntity>,
        val monthTasks: List<DailyTaskEntity>,
        val blocks: List<TimeBlockEntity>,
        val sessions: List<com.example.data.local.FocusSessionEntity>
    )

    private data class StudyLogBundle(
        val plans: List<StudyPlanEntity>,
        val logs: List<DailyLogEntity>,
        val selectedTrack: String
    )

    private data class HabitGoalBundle(
        val habits: List<HabitEntity>,
        val logs: List<com.example.data.local.HabitLogEntity>,
        val goals: List<com.example.data.local.GoalEntity>,
        val milestones: List<MilestoneEntity>
    )

    private data class MotivationBundle(
        val visions: List<com.example.data.local.VisionEntryEntity>,
        val reflections: List<com.example.data.local.NightReflectionEntity>,
        val badges: List<com.example.data.local.BadgeEntity>,
        val urges: List<com.example.data.local.UrgeCheckInEntity>,
        val prefs: AppPreferences
    )

    private data class TransientBundle(
        val selectedCategory: String,
        val pomodoro: PomodoroUiState,
        val urgeReset: UrgeResetState,
        val snackbar: String?
    )
}
