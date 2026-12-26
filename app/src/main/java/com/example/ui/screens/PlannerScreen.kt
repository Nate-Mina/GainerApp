package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ActivityType
import com.example.data.local.ScheduledActivityEntity
import com.example.domain.FitnessCalculations
import com.example.ui.components.FgCard
import com.example.ui.components.FgEmptyState
import com.example.ui.components.FgEyebrow
import com.example.ui.components.FgPill
import com.example.ui.theme.FloorGainTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun PlannerScreen(
    activities: List<ScheduledActivityEntity>,
    currentWeightLbs: Double,
    onAddActivity: (String, String, ActivityType, Int, Double?, String) -> Unit,
    onToggleCompleted: (ScheduledActivityEntity) -> Unit,
    onDeleteActivity: (ScheduledActivityEntity) -> Unit
) {
    val ext = FloorGainTokens.colors
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var showMonthGrid by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val selectedIso = selectedDate.toString()
    val dayActivities = remember(activities, selectedIso) {
        activities.filter { it.dateIso == selectedIso }
    }
    val weekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val scheduledDates = remember(activities) { activities.map { it.dateIso }.toSet() }
    val totalBurnOnDay = dayActivities.filter { it.isCompleted }.sumOf { it.estimatedCaloriesBurned }

    if (showAddDialog) {
        ScheduleActivityDialog(
            dateIso = selectedIso,
            currentWeightLbs = currentWeightLbs,
            onSave = { title, type, duration, distance, notes ->
                onAddActivity(selectedIso, title, type, duration, distance, notes)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FgCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            FgEyebrow("Routine & Cardio Calendar")
                            Text(
                                "${activeMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${activeMonth.year}",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        Row {
                            IconButton(onClick = { showMonthGrid = !showMonthGrid }) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = if (showMonthGrid) "Show week strip" else "Show month calendar",
                                    tint = ext.sky
                                )
                            }
                            IconButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.testTag("planner_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Schedule workout or cardio", tint = ext.emeraldGlow)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (!showMonthGrid) {
                        // 7-day rolling week strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            (0..6).forEach { offset ->
                                val d = weekStart.plusDays(offset.toLong())
                                val isSelected = d == selectedDate
                                val hasItem = d.toString() in scheduledDates
                                val isToday = d == LocalDate.now()
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedDate = d
                                            activeMonth = YearMonth.from(d)
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) ext.emeraldSoft else ext.cardSubtle,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> ext.sky.copy(alpha = 0.6f)
                                            else -> ext.border
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) ext.emeraldGlow else ext.textDim
                                        )
                                        Text(
                                            "${d.dayOfMonth}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) ext.emeraldGlow else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (hasItem) ext.sky else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Full month grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { activeMonth = activeMonth.minusMonths(1) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                            }
                            Text(
                                activeMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = { activeMonth = activeMonth.plusMonths(1) }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                            }
                        }
                        val firstDay = activeMonth.atDay(1)
                        val offset = firstDay.dayOfWeek.value - 1 // Mon=0
                        val daysInMonth = activeMonth.lengthOfMonth()
                        val totalCells = offset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (r in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (c in 0..6) {
                                        val dayNum = r * 7 + c - offset + 1
                                        if (dayNum in 1..daysInMonth) {
                                            val d = activeMonth.atDay(dayNum)
                                            val isSelected = d == selectedDate
                                            val hasItem = d.toString() in scheduledDates
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isSelected) ext.emeraldSoft else ext.cardSubtle)
                                                    .clickable { selectedDate = d }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        "$dayNum",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSelected) ext.emeraldGlow else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (hasItem) {
                                                        Box(Modifier.size(4.dp).clip(CircleShape).background(ext.sky))
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            selectedDate.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.textMuted
                        )
                        FgPill(
                            text = "Burned: $totalBurnOnDay kcal",
                            containerColor = ext.amberSoft,
                            contentColor = ext.amber,
                            icon = Icons.Rounded.LocalFireDepartment
                        )
                    }
                }
            }

            if (dayActivities.isEmpty()) {
                item {
                    FgCard {
                        FgEmptyState(
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            title = "No sessions scheduled",
                            message = "Tap + above to schedule a Floor Workout, Weight Session, or Cardio."
                        )
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Schedule Activity")
                        }
                    }
                }
            } else {
                items(dayActivities, key = { it.id }) { act ->
                    val pace = FitnessCalculations.formatPace(act.durationMinutes, act.distanceMiles)
                    FgCard(
                        containerColor = if (act.isCompleted) ext.emeraldSoft.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                        borderColor = if (act.isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onToggleCompleted(act) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (act.isCompleted) MaterialTheme.colorScheme.primary else ext.track),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (act.isCompleted) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    act.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (act.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    buildString {
                                        append(act.activityType.label)
                                        if (act.durationMinutes > 0) append(" · ${act.durationMinutes} min")
                                        if (act.distanceMiles != null && act.distanceMiles > 0) append(" · ${"%.2f".format(act.distanceMiles)} mi")
                                        if (pace != null) append(" ($pace)")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.sky
                                )
                                if (act.notes.isNotBlank()) {
                                    Text(act.notes, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (act.estimatedCaloriesBurned > 0) {
                                    FgPill(
                                        text = "${act.estimatedCaloriesBurned} kcal",
                                        containerColor = ext.amberSoft,
                                        contentColor = ext.amber
                                    )
                                }
                                IconButton(onClick = { onDeleteActivity(act) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete activity", tint = ext.textDim, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleActivityDialog(
    dateIso: String,
    currentWeightLbs: Double,
    onSave: (String, ActivityType, Int, Double?, String) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(ActivityType.RUN) }
    var title by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("30") }
    var distanceText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val duration = durationText.toIntOrNull() ?: 30
    val distance = distanceText.toDoubleOrNull()
    val estBurn = FitnessCalculations.estimateCaloriesBurned(currentWeightLbs, duration, type.defaultMet)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule · $dateIso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityType.entries.forEach { t ->
                        val active = t == type
                        FilledTonalButton(
                            onClick = { type = t },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    placeholder = { Text(type.label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Miles (opt)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Est. Burn: $estBurn kcal (MET ${type.defaultMet} @ ${"%.1f".format(currentWeightLbs)} lbs)",
                    style = MaterialTheme.typography.labelMedium,
                    color = FloorGainTokens.colors.amber
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, type, duration, distance, notes) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
