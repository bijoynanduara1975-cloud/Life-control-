package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.CoachContextSnapshot
import com.example.ui.components.UrgeResetDialog
import com.example.ui.model.AppTab
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MotivationScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.LifeControlViewModel

private data class NavEntry(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navEntries = listOf(
    NavEntry(AppTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavEntry(AppTab.PLANNER, Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    NavEntry(AppTab.HABITS, Icons.Rounded.CheckBox, Icons.Outlined.CheckBox),
    NavEntry(AppTab.COACH, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NavEntry(AppTab.MOTIVATION, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
)

@Composable
fun LifeControlShell(
    viewModel: LifeControlViewModel,
    chatViewModel: ChatViewModel,
    deepLinkTarget: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
    val accents = LocalAccentPalette.current
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var openTimerDirectly by rememberSaveable { mutableStateOf(false) }
    var motivationInitialTab by rememberSaveable { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(deepLinkTarget) {
        when (deepLinkTarget) {
            com.example.notifications.ReminderScheduler.TARGET_HOME -> {
                currentTab = AppTab.HOME
                openTimerDirectly = false
                onConsumeDeepLink()
            }
            com.example.notifications.ReminderScheduler.TARGET_TIMER -> {
                openTimerDirectly = true
                currentTab = AppTab.PLANNER
                onConsumeDeepLink()
            }
            com.example.notifications.ReminderScheduler.TARGET_HABITS -> {
                currentTab = AppTab.HABITS
                openTimerDirectly = false
                onConsumeDeepLink()
            }
            com.example.notifications.ReminderScheduler.TARGET_REFLECT -> {
                motivationInitialTab = 2
                currentTab = AppTab.MOTIVATION
                openTimerDirectly = false
                onConsumeDeepLink()
            }
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (currentTab != AppTab.HOME) {
        BackHandler {
            openTimerDirectly = false
            currentTab = AppTab.HOME
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navEntries.forEach { entry ->
                            val selected = currentTab == entry.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (entry.tab != AppTab.PLANNER) openTimerDirectly = false
                                    if (entry.tab == AppTab.MOTIVATION) motivationInitialTab = 0
                                    currentTab = entry.tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = entry.tab.label
                                    )
                                },
                                label = { Text(entry.tab.label) },
                                modifier = Modifier.testTag("nav_${entry.tab.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accents.teal,
                                    selectedTextColor = accents.teal,
                                    indicatorColor = accents.tealSoft,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navEntries.forEach { entry ->
                            val selected = currentTab == entry.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (entry.tab != AppTab.PLANNER) openTimerDirectly = false
                                    if (entry.tab == AppTab.MOTIVATION) motivationInitialTab = 0
                                    currentTab = entry.tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = entry.tab.label
                                    )
                                },
                                label = { Text(entry.tab.label) },
                                modifier = Modifier.testTag("nav_rail_${entry.tab.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = accents.teal,
                                    selectedTextColor = accents.teal,
                                    indicatorColor = accents.tealSoft,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Crossfade(
                    targetState = currentTab,
                    label = "tab_crossfade",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            onToggleTask = viewModel::toggleTask,
                            onAddTask = viewModel::addTask,
                            onDeleteTask = viewModel::deleteTask,
                            onStartFocus = {
                                openTimerDirectly = true
                                currentTab = AppTab.PLANNER
                                if (!state.pomodoro.isRunning) {
                                    viewModel.togglePomodoroRunning()
                                }
                            },
                            onOpenUrgeReset = viewModel::openUrgeReset,
                            onToggleTheme = viewModel::toggleDarkMode,
                            onUpdateMainGoal = viewModel::updateNumberOneGoal,
                            onCompleteComeback = viewModel::completeComebackMission,
                            onOpenPlanner = {
                                openTimerDirectly = false
                                currentTab = AppTab.PLANNER
                            }
                        )

                        AppTab.PLANNER -> PlannerScreen(
                            state = state,
                            showTimerInitially = openTimerDirectly,
                            onSelectMode = viewModel::selectPomodoroMode,
                            onSetSessionLabel = viewModel::setPomodoroLabel,
                            onToggleTimer = viewModel::togglePomodoroRunning,
                            onResetTimer = viewModel::resetPomodoro,
                            onDistractionTap = viewModel::logDistractionTap,
                            onFinishEarly = viewModel::openEarlyCheckIn,
                            onCheckInChoice = viewModel::finishPomodoroCheckIn,
                            onDismissCheckIn = viewModel::dismissCheckInPrompt,
                            onToggleBlock = viewModel::toggleTimeBlock,
                            onAddBlock = viewModel::addTimeBlock,
                            onDeleteBlock = viewModel::deleteTimeBlock,
                            onSelectStudyTrack = viewModel::selectStudyTrack,
                            onAddStudyPlan = viewModel::addStudyPlan,
                            onIncrementStudyQuestions = viewModel::incrementStudyQuestions,
                            onCycleStudyStatus = viewModel::cycleStudyStatus,
                            onDeleteStudyPlan = viewModel::deleteStudyPlan
                        )

                        AppTab.HABITS -> HabitsScreen(
                            state = state,
                            onSelectCategory = viewModel::selectHabitCategory,
                            onToggleHabitToday = viewModel::toggleHabitToday,
                            onAddHabit = viewModel::addHabit,
                            onDeleteHabit = viewModel::deleteHabit,
                            onOpenUrgeReset = viewModel::openUrgeReset
                        )

                        AppTab.COACH -> {
                            val snapshot = CoachContextSnapshot(
                                streakDays = state.stats.currentStreak,
                                completionPercent = state.dailyCompletionPercent,
                                numberOneGoal = state.stats.numberOneGoal,
                                totalXp = state.stats.totalXp
                            )
                            ChatScreen(
                                chatState = chatState,
                                onSendMessage = { text -> chatViewModel.sendMessage(text, snapshot) },
                                onRetryLast = { chatViewModel.retryLast(snapshot) },
                                onDismissError = chatViewModel::dismissError,
                                onClearChat = chatViewModel::clearChat
                            )
                        }

                        AppTab.MOTIVATION -> MotivationScreen(
                            state = state,
                            initialSubTab = motivationInitialTab,
                            onSaveVision = viewModel::saveVision,
                            onSaveVisionPhoto = viewModel::saveVisionPhoto,
                            onSaveReflection = viewModel::saveNightReflection,
                            onAddGoal = viewModel::addGoal,
                            onAddMilestone = viewModel::addMilestone,
                            onToggleMilestone = viewModel::toggleMilestone,
                            onQuickLogStudy = { viewModel.logQuickStudy(30) },
                            onQuickLogReels = { viewModel.logQuickReels(20) },
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onSetMorningReminder = viewModel::setMorningReminder,
                            onSetStudyReminder = viewModel::setStudyReminder,
                            onSetStreakReminder = viewModel::setStreakReminder,
                            onSetNightReminder = viewModel::setNightReminder,
                            onSetPomodoroAlerts = viewModel::setPomodoroAlerts,
                            onCycleReminderTime = viewModel::cycleReminderTime,
                            onSendTestNotification = viewModel::sendTestNotification,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onPreviewComeback = viewModel::toggleComebackPreview,
                            onCompleteComeback = viewModel::completeComebackMission
                        )
                    }
                }
            }
        }
    }

    UrgeResetDialog(
        state = state.urgeReset,
        numberOneGoal = state.stats.numberOneGoal,
        onDismiss = viewModel::closeUrgeReset,
        onPickAction = viewModel::completeUrgeReset
    )
}
