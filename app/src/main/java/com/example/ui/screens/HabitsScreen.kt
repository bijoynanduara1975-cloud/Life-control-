package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DateKeys
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.ui.components.CategoryPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColors
import com.example.ui.model.LifeControlUiState
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun HabitsScreen(
    state: LifeControlUiState,
    onSelectCategory: (String) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onAddHabit: (String, String, String) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenUrgeReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalAccentPalette.current
    var showAddHabitDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Study", "Health", "Creativity", "Mindset", "Digital Detox")
    val filteredHabits = remember(state.habits, state.selectedHabitCategory) {
        if (state.selectedHabitCategory == "All") state.habits
        else state.habits.filter { it.category.equals(state.selectedHabitCategory, ignoreCase = true) }
    }

    val last7Days = remember {
        (6 downTo 0).map { daysAgo ->
            DateKeys.daysAgo(daysAgo) to DateKeys.shortDayLabel(daysAgo)
        }
    }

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
                            text = "Habits & Discipline",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${state.habitsCompletedToday} of ${state.habits.size} locked in today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showAddHabitDialog = true }
                            .testTag("add_habit_button"),
                        color = accents.tealSoft,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add habit",
                                tint = accents.teal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Habit",
                                style = MaterialTheme.typography.labelLarge,
                                color = accents.teal
                            )
                        }
                    }
                }
            }

            // Urge / Distraction Check-In Panic Button Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenUrgeReset)
                        .testTag("habits_urge_panic_button"),
                    shape = RoundedCornerShape(22.dp),
                    color = accents.coralSoft,
                    border = BorderStroke(1.dp, accents.coral.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accents.coral.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = accents.coral,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Urge / Distraction Check-In",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Feeling lazy or about to scroll? Tap for a 60-sec reset.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenUrgeReset,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.coral,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            // Weekly Heatmap Calendar
            item {
                WeeklyHeatmapCard(
                    habitsCount = state.habits.size.coerceAtLeast(1),
                    logs = state.habitLogs,
                    days = last7Days,
                    urgesDefeated = state.urgeCheckIns.count { it.stayedStrong }
                )
            }

            // Category Filters
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        FilterChip(
                            selected = state.selectedHabitCategory == category,
                            onClick = { onSelectCategory(category) },
                            label = { Text(category) },
                            modifier = Modifier.testTag("habit_filter_$category")
                        )
                    }
                }
            }

            // Habit Cards
            items(filteredHabits, key = { it.id }) { habit ->
                HabitCard(
                    habit = habit,
                    logs = state.habitLogs.filter { it.habitId == habit.id },
                    last7Days = last7Days,
                    todayKey = state.todayKey,
                    onToggleToday = { onToggleHabitToday(habit) },
                    onDelete = { onDeleteHabit(habit.id) }
                )
            }

            if (filteredHabits.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = accents.teal,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No habits in this category yet.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap + Habit to start small and build consistency.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onConfirm = { name, cat, hint ->
                onAddHabit(name, cat, hint)
                showAddHabitDialog = false
            }
        )
    }
}

@Composable
private fun WeeklyHeatmapCard(
    habitsCount: Int,
    logs: List<HabitLogEntity>,
    days: List<Pair<String, String>>,
    urgesDefeated: Int
) {
    val accents = LocalAccentPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionHeader(
                title = "Weekly Heatmap",
                subtitle = "Consistency across the last 7 days",
                trailing = {
                    Surface(
                        color = accents.tealSoft,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "$urgesDefeated resets won",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = accents.teal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { (dateKey, label) ->
                    val completed = logs.count { it.dateKey == dateKey && it.completed }
                    val intensity = (completed.toFloat() / habitsCount.toFloat()).coerceIn(0f, 1f)
                    val tileColor = when {
                        intensity >= 0.8f -> accents.teal
                        intensity >= 0.5f -> accents.teal.copy(alpha = 0.65f)
                        intensity > 0f -> accents.teal.copy(alpha = 0.3f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(tileColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$completed",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (intensity >= 0.5f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitCard(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    last7Days: List<Pair<String, String>>,
    todayKey: String,
    onToggleToday: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalAccentPalette.current
    val (tint, soft) = categoryColors(habit.category)
    val doneToday = logs.any { it.dateKey == todayKey && it.completed }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggleToday)
            .testTag("habit_item_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (doneToday) accents.teal.copy(alpha = 0.38f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = if (doneToday) "Habit done today" else "Mark habit done",
                    tint = if (doneToday) accents.teal else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = habit.tinyActionHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete habit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryPill(label = habit.category, tint = tint, container = soft)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = accents.amber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${habit.streakDays}d",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = accents.amber
                        )
                    }
                }
                // Mini 7-day dots
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    last7Days.forEach { (dk, _) ->
                        val hit = logs.any { it.dateKey == dk && it.completed }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (hit) tint else MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Study") }
    val categories = listOf("Study", "Health", "Creativity", "Mindset", "Digital Detox")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Daily Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Tiny 5-minute starter step") },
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
            Button(onClick = { if (name.isNotBlank()) onConfirm(name, category, hint) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
