package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FocusSessionEntity
import com.example.data.local.StudyExamTrack
import com.example.data.local.StudyPlanEntity
import com.example.data.local.TimeBlockEntity
import com.example.ui.components.CategoryPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColors
import com.example.ui.model.LifeControlUiState
import com.example.ui.model.PomodoroMode
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun PlannerScreen(
    state: LifeControlUiState,
    showTimerInitially: Boolean,
    onSelectMode: (PomodoroMode) -> Unit,
    onSetSessionLabel: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onDistractionTap: () -> Unit,
    onFinishEarly: () -> Unit,
    onCheckInChoice: (Boolean) -> Unit,
    onDismissCheckIn: () -> Unit,
    onToggleBlock: (TimeBlockEntity) -> Unit,
    onAddBlock: (String, Int, Int, Int, String, String) -> Unit,
    onDeleteBlock: (Long) -> Unit,
    onSelectStudyTrack: (String) -> Unit,
    onAddStudyPlan: (String, String, String, StudyExamTrack, Int, Int) -> Unit,
    onIncrementStudyQuestions: (StudyPlanEntity, Int) -> Unit,
    onCycleStudyStatus: (StudyPlanEntity) -> Unit,
    onDeleteStudyPlan: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalAccentPalette.current
    var activeSubTab by remember(showTimerInitially) { mutableIntStateOf(if (showTimerInitially) 2 else 0) }
    var showAddBlockDialog by remember { mutableStateOf(false) }
    var showAddStudyPlanDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Planner & Focus",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Time-blocked routine + Pomodoro engine",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (activeSubTab == 0) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAddBlockDialog = true }
                                .testTag("add_timeblock_button"),
                            color = accents.tealSoft,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add time block",
                                    tint = accents.teal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Block",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accents.teal
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Switcher
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("Schedule", "Study Plan", "Timer").forEachIndexed { idx, label ->
                            val selected = activeSubTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeSubTab = idx }
                                    .testTag("planner_tab_$idx"),
                                color = if (selected) accents.teal else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeSubTab == 0) {
                // Quick Focus banner while viewing schedule
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { activeSubTab = 2 },
                        color = accents.amberSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accents.amber.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = accents.amber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (state.pomodoro.isRunning) {
                                    "Focus timer running: ${formatClock(state.pomodoro.remainingSeconds)}"
                                } else {
                                    "Tap any block's timer icon or switch to Pomodoro (25/5 & 50/10)"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                items(state.todayBlocks, key = { it.id }) { block ->
                    TimeBlockCard(
                        block = block,
                        onToggle = { onToggleBlock(block) },
                        onFocusThis = {
                            onSetSessionLabel(block.title)
                            activeSubTab = 2
                        },
                        onDelete = { onDeleteBlock(block.id) }
                    )
                }
            } else if (activeSubTab == 1) {
                studyPlansItems(
                    plans = state.studyPlans,
                    selectedTrack = state.selectedStudyTrack,
                    onSelectTrack = onSelectStudyTrack,
                    onIncrementQuestions = onIncrementStudyQuestions,
                    onCycleStatus = onCycleStudyStatus,
                    onFocusChapter = { plan ->
                        onSetSessionLabel("${plan.subject}: ${plan.chapterTitle}")
                        activeSubTab = 2
                    },
                    onDeletePlan = onDeleteStudyPlan,
                    onOpenAddDialog = { showAddStudyPlanDialog = true }
                )
            } else {
                // Pomodoro Timer Section
                item {
                    PomodoroTimerCard(
                        state = state,
                        onSelectMode = onSelectMode,
                        onToggleTimer = onToggleTimer,
                        onResetTimer = onResetTimer,
                        onDistractionTap = onDistractionTap,
                        onFinishEarly = onFinishEarly
                    )
                }

                // Quick focus session preset chips
                item {
                    SectionHeader(title = "Quick Focus Label")
                    Spacer(modifier = Modifier.height(8.dp))
                    val presets = listOf(
                        "Class 9 NCERT Physics",
                        "JEE Maths Practice",
                        "Reels Script & Shoot",
                        "Chemistry Flashcards"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { preset ->
                            FilterChip(
                                selected = state.pomodoro.sessionLabel == preset,
                                onClick = { onSetSessionLabel(preset) },
                                label = { Text(preset) }
                            )
                        }
                    }
                }

                // Recent Session History
                item {
                    SectionHeader(
                        title = "Session History",
                        subtitle = "${state.recentSessions.count { it.stayedFocused }} focused sessions logged"
                    )
                }

                items(state.recentSessions, key = { it.id }) { session ->
                    FocusSessionRow(session)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (state.pomodoro.showCheckInPrompt) {
        AlertDialog(
            onDismissRequest = onDismissCheckIn,
            title = { Text("Focus Check-In") },
            text = {
                Text(
                    "Honest check-in: how did \"${state.pomodoro.sessionLabel}\" go? " +
                        "Distractions tapped: ${state.pomodoro.distractionCount}."
                )
            },
            confirmButton = {
                Button(
                    onClick = { onCheckInChoice(true) },
                    modifier = Modifier.testTag("checkin_stayed_focused")
                ) {
                    Text("I Stayed Focused")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { onCheckInChoice(false) },
                    modifier = Modifier.testTag("checkin_got_distracted")
                ) {
                    Text("I Got Distracted")
                }
            }
        )
    }

    if (showAddBlockDialog) {
        AddTimeBlockDialog(
            onDismiss = { showAddBlockDialog = false },
            onConfirm = { title, hour, min, dur, cat, notes ->
                onAddBlock(title, hour, min, dur, cat, notes)
                showAddBlockDialog = false
            }
        )
    }

    if (showAddStudyPlanDialog) {
        AddStudyPlanDialog(
            onDismiss = { showAddStudyPlanDialog = false },
            onConfirm = { subj, chap, topic, track, qs, mins ->
                onAddStudyPlan(subj, chap, topic, track, qs, mins)
                showAddStudyPlanDialog = false
            }
        )
    }
}

@Composable
private fun TimeBlockCard(
    block: TimeBlockEntity,
    onToggle: () -> Unit,
    onFocusThis: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalAccentPalette.current
    val (tint, soft) = categoryColors(block.category)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (block.isCompleted) accents.teal.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = block.startTimeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = if (block.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else tint
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tint)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${block.durationMinutes}m",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.35f))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (block.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                if (block.notes.isNotBlank()) {
                    Text(
                        text = block.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                CategoryPill(label = block.category, tint = tint, container = soft)
            }
            IconButton(onClick = onFocusThis) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Start Pomodoro for this block",
                    tint = accents.amber,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (block.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = "Toggle block complete",
                    tint = if (block.isCompleted) accents.teal else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete block",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PomodoroTimerCard(
    state: LifeControlUiState,
    onSelectMode: (PomodoroMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onDistractionTap: () -> Unit,
    onFinishEarly: () -> Unit
) {
    val accents = LocalAccentPalette.current
    val pomo = state.pomodoro
    val rawProgress = if (pomo.totalSeconds == 0) 0f else pomo.remainingSeconds.toFloat() / pomo.totalSeconds.toFloat()
    val animatedSweep by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "pomo_arc"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mode pills
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PomodoroMode.entries.forEach { mode ->
                    val selected = pomo.mode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                        label = { Text("${mode.label} Mode") },
                        modifier = Modifier.testTag("pomo_mode_${mode.focusMinutes}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (pomo.isBreakPhase) "RECOVERY BREAK" else pomo.sessionLabel,
                style = MaterialTheme.typography.titleMedium,
                color = if (pomo.isBreakPhase) accents.amber else MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(210.dp)) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            if (pomo.isBreakPhase) listOf(accents.amber, accents.success, accents.amber)
                            else listOf(accents.teal, accents.amber, accents.teal)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatClock(pomo.remainingSeconds),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (pomo.isRunning) "LOCKED IN" else "READY",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = if (pomo.isBreakPhase) accents.amber else accents.teal
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onResetTimer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("pomo_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                }

                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .height(54.dp)
                        .widthIn(min = 152.dp)
                        .testTag("pomo_play_pause_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pomo.isBreakPhase) accents.amber else accents.teal,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (pomo.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pomo.isRunning) "Pause" else "Start Session",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                IconButton(
                    onClick = onFinishEarly,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("pomo_finish_button")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Finish and check in")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(visible = true) {
                OutlinedButton(
                    onClick = onDistractionTap,
                    modifier = Modifier.testTag("pomo_distraction_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accents.coral.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = accents.coral,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "I Got Distracted (${pomo.distractionCount})",
                        color = accents.coral
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusSessionRow(session: FocusSessionEntity) {
    val accents = LocalAccentPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (session.stayedFocused) accents.teal else accents.amber)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${session.modeLabel} · ${session.completedMinutes} min · ${
                        if (session.stayedFocused) "Stayed focused" else "Distracted (${session.distractionsCount})"
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "+${session.xpEarned} XP",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                color = accents.amber
            )
        }
    }
}

@Composable
private fun AddTimeBlockDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, Int, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var hourText by remember { mutableStateOf("16") }
    var durText by remember { mutableStateOf("45") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Study") }
    val categories = listOf("School", "Study", "Content", "Rest", "Sleep")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Routine Block") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Block title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durText,
                        onValueChange = { durText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Quick note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hourText.toIntOrNull() ?: 16).coerceIn(0, 23)
                    val d = (durText.toIntOrNull() ?: 45).coerceIn(15, 480)
                    if (title.isNotBlank()) onConfirm(title, h, 0, d, category, notes)
                }
            ) { Text("Add Block") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatClock(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
