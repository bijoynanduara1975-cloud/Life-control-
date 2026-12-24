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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyExamTrack
import com.example.data.local.StudyPlanEntity
import com.example.data.local.StudyPlanStatus
import com.example.ui.components.CategoryPill
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.theme.MonoFontFamily

fun LazyListScope.studyPlansItems(
    plans: List<StudyPlanEntity>,
    selectedTrack: String,
    onSelectTrack: (String) -> Unit,
    onIncrementQuestions: (StudyPlanEntity, Int) -> Unit,
    onCycleStatus: (StudyPlanEntity) -> Unit,
    onFocusChapter: (StudyPlanEntity) -> Unit,
    onDeletePlan: (Long) -> Unit,
    onOpenAddDialog: () -> Unit
) {
    val tracks = listOf("All") + StudyExamTrack.entries.map { it.label }
    val filtered = if (selectedTrack == "All") plans
    else plans.filter { it.examTrack.label == selectedTrack }

    item {
        val accents = LocalAccentPalette.current
        val totalQ = plans.sumOf { it.targetQuestions }
        val solvedQ = plans.sumOf { it.solvedQuestions }
        val masteredCount = plans.count { it.status == StudyPlanStatus.MASTERED }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Study Plan Tracker",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$solvedQ / $totalQ Qs solved · $masteredCount mastered",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        color = accents.teal
                    )
                }
                Button(
                    onClick = onOpenAddDialog,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accents.teal,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_study_plan_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chapter")
                }
            }
        }
    }

    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tracks) { label ->
                FilterChip(
                    selected = selectedTrack == label,
                    onClick = { onSelectTrack(label) },
                    label = { Text(label) }
                )
            }
        }
    }

    if (filtered.isEmpty()) {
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
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = LocalAccentPalette.current.teal,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No study chapters in this filter yet.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap + Chapter to add an NCERT or JEE target.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(filtered, key = { "study_${it.id}" }) { plan ->
            StudyPlanCard(
                plan = plan,
                onIncrement = { delta -> onIncrementQuestions(plan, delta) },
                onCycleStatus = { onCycleStatus(plan) },
                onFocus = { onFocusChapter(plan) },
                onDelete = { onDeletePlan(plan.id) }
            )
        }
    }
}

@Composable
private fun StudyPlanCard(
    plan: StudyPlanEntity,
    onIncrement: (Int) -> Unit,
    onCycleStatus: () -> Unit,
    onFocus: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalAccentPalette.current
    val (statusTint, statusSoft) = when (plan.status) {
        StudyPlanStatus.MASTERED -> accents.success to accents.success.copy(alpha = 0.16f)
        StudyPlanStatus.IN_PROGRESS -> accents.teal to accents.tealSoft
        StudyPlanStatus.NEEDS_REVISION -> accents.amber to accents.amberSoft
        StudyPlanStatus.PLANNED -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val progress = if (plan.targetQuestions == 0) 0f
    else (plan.solvedQuestions.toFloat() / plan.targetQuestions.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryPill(
                        label = plan.subject,
                        tint = accents.teal,
                        container = accents.tealSoft
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCycleStatus)
                            .testTag("study_status_pill"),
                        color = statusSoft,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = plan.status.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete study plan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = plan.chapterTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (plan.topicFocus.isNotBlank()) {
                Text(
                    text = plan.topicFocus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${plan.examTrack.label} · ${plan.completedMinutes}/${plan.plannedMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${plan.solvedQuestions}/${plan.targetQuestions} Qs",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = statusTint
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.03f))
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(statusTint)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onIncrement(1) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+1 Q", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onIncrement(5) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+5 Qs", style = MaterialTheme.typography.labelLarge)
                    }
                    if (plan.revisionCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, tint = accents.amber, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Rev ${plan.revisionCount}", style = MaterialTheme.typography.labelMedium, color = accents.amber)
                        }
                    }
                }
                Button(
                    onClick = onFocus,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accents.amberSoft,
                        contentColor = accents.amber
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Focus", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun AddStudyPlanDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, StudyExamTrack, Int, Int) -> Unit
) {
    var subject by remember { mutableStateOf("Physics") }
    var chapter by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var targetQs by remember { mutableStateOf("20") }
    var plannedMins by remember { mutableStateOf("60") }
    var track by remember { mutableStateOf(StudyExamTrack.NCERT_CLASS_9) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Study Plan Chapter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject (Physics, Maths, Chem...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic focus (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetQs,
                        onValueChange = { targetQs = it.filter(Char::isDigit).take(3) },
                        label = { Text("Target Qs") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plannedMins,
                        onValueChange = { plannedMins = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyExamTrack.entries) { itemTrack ->
                        FilterChip(
                            selected = track == itemTrack,
                            onClick = { track = itemTrack },
                            label = { Text(itemTrack.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (chapter.isNotBlank()) {
                        onConfirm(
                            subject,
                            chapter,
                            topic,
                            track,
                            targetQs.toIntOrNull() ?: 20,
                            plannedMins.toIntOrNull() ?: 60
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
