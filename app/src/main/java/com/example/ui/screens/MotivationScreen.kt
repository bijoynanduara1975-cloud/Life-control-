package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BadgeEntity
import com.example.data.local.GoalEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.NightReflectionEntity
import com.example.ui.components.CategoryPill
import com.example.ui.components.ComebackModeBanner
import com.example.ui.components.DailyLogChartCard
import com.example.ui.components.MonthlyRadarCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.XpLevelBar
import com.example.ui.components.categoryColors
import com.example.notifications.ReminderScheduler
import com.example.ui.model.LifeControlUiState
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.theme.MonoFontFamily
import java.io.File
import java.util.Locale

@Composable
fun MotivationScreen(
    state: LifeControlUiState,
    initialSubTab: Int = 0,
    onSaveVision: (Long, String, String, String?) -> Unit,
    onSaveVisionPhoto: (Uri, Long, String, String) -> Unit,
    onSaveReflection: (String, String, Int) -> Unit,
    onAddGoal: (String, String, String, String) -> Unit,
    onAddMilestone: (Long, String, String) -> Unit,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onQuickLogStudy: () -> Unit,
    onQuickLogReels: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSetMorningReminder: (Boolean) -> Unit,
    onSetStudyReminder: (Boolean) -> Unit,
    onSetStreakReminder: (Boolean) -> Unit,
    onSetNightReminder: (Boolean) -> Unit,
    onSetPomodoroAlerts: (Boolean) -> Unit,
    onCycleReminderTime: (String) -> Unit,
    onSendTestNotification: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onPreviewComeback: () -> Unit,
    onCompleteComeback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalAccentPalette.current
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0=Drive, 1=Goals, 2=Reflect
    var showEditVisionDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var milestoneGoalTarget by remember { mutableStateOf<GoalEntity?>(null) }

    val primaryVision = state.visionEntries.firstOrNull()
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSaveVisionPhoto(
                uri,
                primaryVision?.id ?: 0L,
                primaryVision?.title ?: "My Why",
                primaryVision?.reasonText ?: "Every focused hour compounds into my future."
            )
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
                Column {
                    Text(
                        text = "Motivation Engine",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Your why, weekly milestones, XP badges & night reset",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Segmented Tabs
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("My Why", "Goals Radar", "Night Log").forEachIndexed { idx, label ->
                            val selected = subTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { subTab = idx }
                                    .testTag("motivation_tab_$idx"),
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

            when (subTab) {
                0 -> {
                    // Pinned "My Why" Vision Card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            val localFile = primaryVision?.localImagePath?.let { File(it) }
                            if (localFile != null && localFile.exists()) {
                                AsyncImage(
                                    model = localFile,
                                    contentDescription = "Personal inspiring vision photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(228.dp)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_vision_card_bg),
                                    contentDescription = "Vision horizon background",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(228.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(228.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x880D1117), Color(0xEC0D1117))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(228.dp)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "PINNED · MY WHY",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                        color = accents.amber
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                                .testTag("pick_vision_photo_button"),
                                            color = Color(0xCC1B2330),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                                    contentDescription = "Add local inspiring photo",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Photo", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { showEditVisionDialog = true }
                                                .testTag("edit_vision_button"),
                                            color = Color(0xCC1B2330),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit vision text",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                            }
                                        }
                                    }
                                }

                                Column {
                                    Text(
                                        text = primaryVision?.title ?: "Write the reason you won't quit",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = primaryVision?.reasonText ?: "Tap Edit to capture why your studies, health, and creative work truly matter.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFD5E0EE)
                                    )
                                }
                            }
                        }
                    }

                    // RPG Level & Stats
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                XpLevelBar(levelInfo = state.levelInfo, totalXp = state.stats.totalXp)
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatTile("Current Streak", "${state.stats.currentStreak}d", accents.amber)
                                    StatTile("Best Streak", "${state.stats.bestStreak}d", accents.teal)
                                    StatTile("Badges", "${state.badges.count { it.unlocked }}/${state.badges.size}", accents.violet)
                                }
                            }
                        }
                    }

                    // Badges Grid
                    item {
                        SectionHeader(title = "Milestone Badges", subtitle = "Earned through real consistency")
                    }

                    items(state.badges.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { badge ->
                                BadgeCard(badge = badge, modifier = Modifier.weight(1f))
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    // Comeback Mode Card
                    item {
                        if (state.stats.comebackModeActive) {
                            ComebackModeBanner(
                                mission = state.stats.comebackMission,
                                onCompleteMission = onCompleteComeback
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Comeback Mode", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Missed a day? No harsh alerts — just a gentle 1-step restart mission.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    OutlinedButton(onClick = onPreviewComeback) {
                                        Text("Preview")
                                    }
                                }
                            }
                        }
                    }

                    // Settings: Push Notifications, Theme & Sync Architecture Status
                    item {
                        SettingsAndSyncCard(
                            state = state,
                            onToggleDarkMode = onToggleDarkMode,
                            onSetMorningReminder = {
                                onRequestNotificationPermission()
                                onSetMorningReminder(it)
                            },
                            onSetStudyReminder = {
                                onRequestNotificationPermission()
                                onSetStudyReminder(it)
                            },
                            onSetStreakReminder = {
                                onRequestNotificationPermission()
                                onSetStreakReminder(it)
                            },
                            onSetNightReminder = {
                                onRequestNotificationPermission()
                                onSetNightReminder(it)
                            },
                            onSetPomodoroAlerts = {
                                onRequestNotificationPermission()
                                onSetPomodoroAlerts(it)
                            },
                            onCycleReminderTime = onCycleReminderTime,
                            onSendTestNotification = {
                                onRequestNotificationPermission()
                                onSendTestNotification(it)
                            }
                        )
                    }
                }

                1 -> {
                    // Goals & Life Radar
                    item {
                        MonthlyRadarCard(summary = state.monthlySummary)
                    }
                    item {
                        SectionHeader(
                            title = "Long-Term Goals",
                            subtitle = "Broken into weekly wins",
                            trailing = {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showAddGoalDialog = true }
                                        .testTag("add_goal_button"),
                                    color = accents.tealSoft,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = accents.teal, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Goal", style = MaterialTheme.typography.labelLarge, color = accents.teal)
                                    }
                                }
                            }
                        )
                    }

                    items(state.goals, key = { it.id }) { goal ->
                        val milestones = state.milestones.filter { it.goalId == goal.id }
                        GoalRadarCard(
                            goal = goal,
                            milestones = milestones,
                            onToggleMilestone = onToggleMilestone,
                            onAddMilestoneClick = { milestoneGoalTarget = goal }
                        )
                    }
                }

                2 -> {
                    // 7-Day Daily Log Bar Chart + Quick Loggers
                    item {
                        DailyLogChartCard(
                            dailyLogs = state.dailyLogs,
                            todayLog = state.todayDailyLog,
                            onQuickStudy30 = onQuickLogStudy,
                            onQuickReels20 = onQuickLogReels
                        )
                    }
                    // 1-Minute Night Reflection
                    item {
                        NightReflectionCard(
                            existing = state.todayReflection,
                            onSave = onSaveReflection
                        )
                    }
                    item {
                        SectionHeader(
                            title = "Past Reflections",
                            subtitle = "${state.reflections.size} logged check-ins"
                        )
                    }
                    items(state.reflections, key = { it.id }) { log ->
                        ReflectionHistoryRow(log)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showEditVisionDialog) {
        EditVisionDialog(
            initialTitle = primaryVision?.title ?: "",
            initialReason = primaryVision?.reasonText ?: "",
            onDismiss = { showEditVisionDialog = false },
            onConfirm = { t, r ->
                onSaveVision(primaryVision?.id ?: 0L, t, r, primaryVision?.localImagePath)
                showEditVisionDialog = false
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { t, c, d, m ->
                onAddGoal(t, c, d, m)
                showAddGoalDialog = false
            }
        )
    }

    milestoneGoalTarget?.let { target ->
        AddMilestoneDialog(
            goalTitle = target.title,
            onDismiss = { milestoneGoalTarget = null },
            onConfirm = { title, week ->
                onAddMilestone(target.id, title, week)
                milestoneGoalTarget = null
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BadgeCard(badge: BadgeEntity, modifier: Modifier = Modifier) {
    val accents = LocalAccentPalette.current
    val icon: ImageVector = when (badge.iconKey) {
        "bolt" -> Icons.Rounded.Bolt
        "trending" -> Icons.Rounded.TrendingUp
        "flame" -> Icons.Rounded.LocalFireDepartment
        "target" -> Icons.Rounded.TrackChanges
        "moon" -> Icons.Rounded.Bedtime
        else -> Icons.Rounded.EmojiEvents
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (badge.unlocked) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (badge.unlocked) accents.amber.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (badge.unlocked) accents.amberSoft else MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (badge.unlocked) accents.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = badge.description,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GoalRadarCard(
    goal: GoalEntity,
    milestones: List<MilestoneEntity>,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onAddMilestoneClick: () -> Unit
) {
    val accents = LocalAccentPalette.current
    val (tint, soft) = categoryColors(goal.category)
    val done = milestones.count { it.isDone }
    val progress = if (milestones.isEmpty()) 0f else done.toFloat() / milestones.size.toFloat()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryPill(label = goal.category, tint = tint, container = soft)
                Text(
                    text = goal.deadlineLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = goal.title, style = MaterialTheme.typography.titleLarge)
            if (goal.description.isNotBlank()) {
                Text(
                    text = goal.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.03f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(tint)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            milestones.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleMilestone(m) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (m.isDone) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (m.isDone) "Milestone done" else "Mark milestone done",
                        tint = if (m.isDone) accents.teal else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = m.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (m.isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (m.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = m.weekLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onAddMilestoneClick) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Weekly Milestone")
            }
        }
    }
}

@Composable
private fun NightReflectionCard(
    existing: NightReflectionEntity?,
    onSave: (String, String, Int) -> Unit
) {
    val accents = LocalAccentPalette.current
    var win by remember(existing) { mutableStateOf(existing?.winText ?: "") }
    var distraction by remember(existing) { mutableStateOf(existing?.distractionToCut ?: "") }
    var mood by remember(existing) { mutableIntStateOf(existing?.moodScore ?: 4) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accents.violet.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = accents.violet)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("1-Minute Night Check-In", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Close today cleanly so tomorrow starts light.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = win,
                onValueChange = { win = it },
                label = { Text("1. One win from today") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflection_win_input")
            )
            OutlinedTextField(
                value = distraction,
                onValueChange = { distraction = it },
                label = { Text("2. One distraction to cut tomorrow") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflection_distraction_input")
            )
            Text(
                text = "3. Today's mood score (1–5)",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                (1..5).forEach { score ->
                    val selected = mood == score
                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { mood = score }
                            .testTag("mood_score_$score"),
                        color = if (selected) accents.amber else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$score",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { onSave(win, distraction, mood) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_reflection_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accents.teal,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (existing == null) "Save Reflection (+35 XP)" else "Update Today's Check-In")
            }
        }
    }
}

@Composable
private fun ReflectionHistoryRow(entry: NightReflectionEntity) {
    val accents = LocalAccentPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.dateKey,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = accents.violet
                )
                Text(
                    text = "Mood ${entry.moodScore}/5",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = accents.amber
                )
            }
            Text("Win: ${entry.winText}", style = MaterialTheme.typography.bodyMedium)
            if (entry.distractionToCut.isNotBlank()) {
                Text(
                    "Cut tomorrow: ${entry.distractionToCut}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsAndSyncCard(
    state: LifeControlUiState,
    onToggleDarkMode: () -> Unit,
    onSetMorningReminder: (Boolean) -> Unit,
    onSetStudyReminder: (Boolean) -> Unit,
    onSetStreakReminder: (Boolean) -> Unit,
    onSetNightReminder: (Boolean) -> Unit,
    onSetPomodoroAlerts: (Boolean) -> Unit,
    onCycleReminderTime: (String) -> Unit,
    onSendTestNotification: (String) -> Unit
) {
    val accents = LocalAccentPalette.current
    val prefs = state.preferences
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accents.teal)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Push Notifications & Theme", style = MaterialTheme.typography.titleMedium)
            }
            ToggleRow("Dark Mode (Obsidian Slate)", prefs.isDarkMode) { onToggleDarkMode() }
            ToggleWithTimeRow(
                label = "Morning Boost",
                timeLabel = formatTime(prefs.morningHour, prefs.morningMinute),
                checked = prefs.morningReminderEnabled,
                onTimeClick = { onCycleReminderTime(ReminderScheduler.TYPE_MORNING) },
                onCheckedChange = onSetMorningReminder
            )
            ToggleWithTimeRow(
                label = "Study Focus Alert",
                timeLabel = formatTime(prefs.studyHour, prefs.studyMinute),
                checked = prefs.studyReminderEnabled,
                onTimeClick = { onCycleReminderTime(ReminderScheduler.TYPE_STUDY) },
                onCheckedChange = onSetStudyReminder
            )
            ToggleRow("Evening Streak Saver (20:00)", prefs.streakReminderEnabled, onSetStreakReminder)
            ToggleWithTimeRow(
                label = "Night Reflection",
                timeLabel = formatTime(prefs.nightHour, prefs.nightMinute),
                checked = prefs.nightReminderEnabled,
                onTimeClick = { onCycleReminderTime(ReminderScheduler.TYPE_NIGHT) },
                onCheckedChange = onSetNightReminder
            )
            ToggleRow("Pomodoro Complete Alert", prefs.pomodoroAlertsEnabled, onSetPomodoroAlerts)

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSendTestNotification(ReminderScheduler.TYPE_STUDY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_push_study_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accents.tealSoft,
                        contentColor = accents.teal
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("Test Study Push", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { onSendTestNotification(ReminderScheduler.TYPE_STREAK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_push_streak_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("Test Streak", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = accents.teal,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${state.syncStatusLabel} · Cloud sync slot ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ToggleWithTimeRow(
    label: String,
    timeLabel: String,
    checked: Boolean,
    onTimeClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val accents = LocalAccentPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTimeClick),
                color = accents.amberSoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = accents.amber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EditVisionDialog(
    initialTitle: String,
    initialReason: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var reason by remember { mutableStateOf(initialReason) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit My Why") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Why this matters to me") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, reason) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("Next 30 Days") }
    var milestone by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Study") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target timeline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = milestone, onValueChange = { milestone = it }, label = { Text("First weekly milestone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Study", "Content", "Health", "Mindset")) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title, category, deadline, milestone) }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddMilestoneDialog(
    goalTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var week by remember { mutableStateOf("This Week") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Milestone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(goalTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Weekly target") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = week, onValueChange = { week = it }, label = { Text("Week label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title, week) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
