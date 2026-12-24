package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyLogEntity
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun DailyLogChartCard(
    dailyLogs: List<DailyLogEntity>,
    todayLog: DailyLogEntity?,
    onQuickStudy30: () -> Unit,
    onQuickReels20: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalAccentPalette.current
    val last7 = dailyLogs.take(7).reversed()
    val maxStudy = (last7.maxOfOrNull { it.studyMinutesLogged } ?: 60).coerceAtLeast(60)
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = accents.teal
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("7-Day Daily Log", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Study minutes + Reels tracked offline",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LogKpi("Study Today", "${todayLog?.studyMinutesLogged ?: 0}m", accents.teal)
                LogKpi("Reels Today", "${todayLog?.reelsMinutesLogged ?: 0}m", accents.amber)
                LogKpi("XP Today", "+${todayLog?.xpEarnedToday ?: 0}", accents.violet)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                if (last7.isEmpty()) return@Canvas
                val slotWidth = size.width / last7.size
                val barWidth = (slotWidth * 0.44f).coerceAtLeast(10f)
                val maxBarHeight = size.height - 10f

                last7.forEachIndexed { idx, log ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val x = centerX - barWidth / 2f

                    // Track background
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, maxBarHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )

                    val ratio = (log.studyMinutesLogged.toFloat() / maxStudy.toFloat()).coerceIn(0.05f, 1f)
                    val barH = maxBarHeight * ratio
                    val barColor = if (idx == last7.lastIndex) accents.amber else accents.teal

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, maxBarHeight - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                last7.forEach { log ->
                    Text(
                        text = log.dateKey.takeLast(2),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onQuickStudy30,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_log_study_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = accents.teal)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("30m Study", color = accents.teal)
                }
                OutlinedButton(
                    onClick = onQuickReels20,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_log_reels_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = accents.amber)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("20m Reels", color = accents.amber)
                }
            }
        }
    }
}

@Composable
private fun LogKpi(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
