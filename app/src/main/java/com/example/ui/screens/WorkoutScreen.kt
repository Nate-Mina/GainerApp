package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutSetLogEntity
import com.example.domain.FitnessCalculations
import com.example.ui.components.ExerciseFormGuideCanvas
import com.example.ui.components.FgCard
import com.example.ui.components.FgEyebrow
import com.example.ui.components.FgPill
import com.example.ui.theme.FloorGainTokens
import com.example.ui.theme.MetricStyleSmall
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    profile: UserProfileEntity,
    exercises: List<ExerciseEntity>,
    setLogs: List<WorkoutSetLogEntity>,
    onSelectWeek: (Int) -> Unit,
    onSelectSession: (String) -> Unit,
    onToggleSet: (ExerciseEntity, Int, Int, Double, Double, Int) -> Unit,
    onResetSession: () -> Unit,
    onHoldTimerComplete: () -> Unit
) {
    val ext = FloorGainTokens.colors
    val wk = FitnessCalculations.weekFor(profile.activeWeek)
    val sessionExercises = remember(exercises, profile.activeSession) {
        exercises.filter { it.sessionTag == profile.activeSession }.sortedBy { it.sortOrder }
    }
    var expandedExerciseId by remember(profile.activeSession) {
        mutableStateOf(sessionExercises.firstOrNull()?.id)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Card: Week chips + Session A/B segmented toggle
            item {
                FgCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            FgEyebrow("4-Week Progression")
                            Text("Floor Workout Plan", style = MaterialTheme.typography.headlineSmall)
                        }
                        TextButton(
                            onClick = onResetSession,
                            modifier = Modifier.testTag("reset_session_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Reset Sets")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitnessCalculations.WEEKS.forEach { weekDef ->
                            val selected = weekDef.week == profile.activeWeek
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectWeek(weekDef.week) }
                                    .testTag("week_chip_${weekDef.week}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ext.emeraldSoft else ext.cardSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else ext.border
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        weekDef.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) ext.emeraldGlow else ext.textMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        weekDef.shortSpec,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) ext.emeraldGlow else ext.textDim,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.cardSubtle)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("A" to "Session A · Push & Legs", "B" to "Session B · Shoulders & Hinge").forEach { (key, label) ->
                            val active = profile.activeSession == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) ext.track else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                                    .clickable { onSelectSession(key) }
                                    .padding(vertical = 10.dp, horizontal = 6.dp)
                                    .testTag("session_tab_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else ext.textMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        wk.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }

            // Exercise Cards
            items(sessionExercises, key = { it.id }) { exercise ->
                val completedForExercise = setLogs.filter {
                    it.weekNumber == profile.activeWeek &&
                        it.sessionTag == profile.activeSession &&
                        it.exerciseId == exercise.id &&
                        it.isCompleted
                }
                val isAllDone = (1..wk.sets).all { s -> completedForExercise.any { it.setIndex == s } }
                val prBestReps = setLogs.filter { it.exerciseId == exercise.id && it.isCompleted }
                    .maxOfOrNull { if (exercise.defaultHoldSeconds > 0) it.holdSeconds else it.completedReps } ?: 0
                val isExpanded = expandedExerciseId == exercise.id

                ExerciseCard(
                    exercise = exercise,
                    totalSets = wk.sets,
                    repsLabel = if (exercise.defaultHoldSeconds > 0) "20–45s" else wk.repsLabel,
                    eccentricSeconds = wk.eccentricSeconds,
                    completedSetIndices = completedForExercise.map { it.setIndex }.toSet(),
                    prBest = prBestReps,
                    allDone = isAllDone,
                    expanded = isExpanded,
                    onToggleExpand = {
                        expandedExerciseId = if (isExpanded) null else exercise.id
                    },
                    onToggleSet = { setIdx, reps, wt, rpe, holdSec ->
                        onToggleSet(exercise, setIdx, reps, wt, rpe, holdSec)
                    },
                    onHoldTimerComplete = onHoldTimerComplete
                )
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: ExerciseEntity,
    totalSets: Int,
    repsLabel: String,
    eccentricSeconds: Int,
    completedSetIndices: Set<Int>,
    prBest: Int,
    allDone: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleSet: (Int, Int, Double, Double, Int) -> Unit,
    onHoldTimerComplete: () -> Unit
) {
    val ext = FloorGainTokens.colors
    val isHold = exercise.defaultHoldSeconds > 0
    var reps by remember(exercise.id) { mutableIntStateOf(if (isHold) 0 else 10) }
    var extraWeight by remember(exercise.id) { mutableDoubleStateOf(0.0) }
    var rpe by remember(exercise.id) { mutableDoubleStateOf(8.0) }
    var holdSeconds by remember(exercise.id) { mutableIntStateOf(if (isHold) exercise.defaultHoldSeconds else 0) }
    var holdRunning by remember(exercise.id) { mutableStateOf(false) }
    var holdRemaining by remember(exercise.id) { mutableIntStateOf(if (isHold) exercise.defaultHoldSeconds else 30) }

    LaunchedEffect(holdRunning) {
        if (holdRunning) {
            while (holdRemaining > 0 && holdRunning) {
                delay(1000L)
                holdRemaining--
            }
            if (holdRemaining == 0) {
                holdRunning = false
                onHoldTimerComplete()
            }
        }
    }

    FgCard(
        containerColor = if (allDone) ext.emeraldSoft.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        borderColor = if (allDone) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else ext.border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleLarge)
                Text(exercise.muscleGroup, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FgPill(
                    text = "${totalSets}× $repsLabel",
                    containerColor = if (allDone) ext.emeraldSoft else ext.skySoft,
                    contentColor = if (allDone) ext.emeraldGlow else ext.sky
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse form guide" else "Expand form guide",
                    tint = ext.textMuted
                )
            }
        }

        if (prBest > 0) {
            Spacer(Modifier.height(6.dp))
            FgPill(
                text = if (isHold) "Best Hold: ${prBest}s" else "Best Set: $prBest reps",
                containerColor = ext.amberSoft,
                contentColor = ext.amber,
                icon = Icons.Rounded.WorkspacePremium
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(exercise.formCue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ext.cardSubtle,
            border = BorderStroke(1.dp, ext.sky.copy(alpha = 0.35f))
        ) {
            Text(
                text = exercise.progressionTip,
                style = MaterialTheme.typography.bodySmall,
                color = ext.textMuted,
                modifier = Modifier.padding(10.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                ExerciseFormGuideCanvas(
                    animationKey = exercise.animationKey,
                    eccentricSeconds = eccentricSeconds
                )

                Spacer(Modifier.height(10.dp))
                // Precision Overload Steppers (Reps or Hold Seconds, Extra Weight, RPE)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isHold) {
                        CompactStepper(
                            label = "Hold (s)",
                            value = "${holdSeconds}s",
                            onMinus = {
                                val next = (holdSeconds - 5).coerceAtLeast(10)
                                holdSeconds = next
                                if (!holdRunning) holdRemaining = next
                            },
                            onPlus = {
                                val next = (holdSeconds + 5).coerceAtMost(120)
                                holdSeconds = next
                                if (!holdRunning) holdRemaining = next
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        CompactStepper(
                            label = "Reps",
                            value = "$reps",
                            onMinus = { reps = (reps - 1).coerceAtLeast(1) },
                            onPlus = { reps = (reps + 1).coerceAtMost(50) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CompactStepper(
                        label = "+Load",
                        value = if (extraWeight == 0.0) "BW" else "${extraWeight.toInt()}lb",
                        onMinus = { extraWeight = (extraWeight - 5.0).coerceAtLeast(0.0) },
                        onPlus = { extraWeight = (extraWeight + 5.0).coerceAtMost(200.0) },
                        modifier = Modifier.weight(1f)
                    )
                    CompactStepper(
                        label = "RPE",
                        value = "%.1f".format(rpe),
                        onMinus = { rpe = (rpe - 0.5).coerceAtLeast(5.0) },
                        onPlus = { rpe = (rpe + 0.5).coerceAtMost(10.0) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Built-in Hold Countdown Timer for Hollow Body Hold
                if (isHold) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, ext.sky.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = ext.sky, modifier = Modifier.size(18.dp))
                                Text("Hold Timer", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "${holdRemaining}s",
                                    style = MetricStyleSmall,
                                    color = if (holdRemaining == 0) ext.emeraldGlow else ext.sky,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        if (holdRemaining == 0) holdRemaining = holdSeconds
                                        holdRunning = !holdRunning
                                    }
                                ) {
                                    Icon(
                                        if (holdRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (holdRunning) "Pause hold timer" else "Start hold timer",
                                        tint = ext.sky
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        holdRunning = false
                                        holdRemaining = holdSeconds
                                    }
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset hold timer", tint = ext.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        // Tappable Set Check Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..totalSets).forEach { setIdx ->
                val checked = setIdx in completedSetIndices
                FilledTonalButton(
                    onClick = { onToggleSet(setIdx, reps, extraWeight, rpe, holdSeconds) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (checked) MaterialTheme.colorScheme.primary else ext.cardSubtle,
                        contentColor = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("set_${exercise.id}_$setIdx")
                ) {
                    Text("Set $setIdx", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    if (checked) {
                        Spacer(Modifier.size(3.dp))
                        Icon(Icons.Rounded.Check, contentDescription = "Completed", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = FloorGainTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ext.textDim)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onMinus) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
                }
                Text(value, style = MetricStyleSmall, maxLines = 1)
                IconButton(onClick = onPlus) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
