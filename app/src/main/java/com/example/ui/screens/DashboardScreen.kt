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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.data.local.FoodLogEntryEntity
import com.example.data.local.GoalMode
import com.example.data.local.GroceryItemEntity
import com.example.data.local.ScheduledActivityEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutSetLogEntity
import com.example.domain.FitnessCalculations
import com.example.ui.components.BodyCompSplitBar
import com.example.ui.components.FgCard
import com.example.ui.components.FgEyebrow
import com.example.ui.components.FgPill
import com.example.ui.components.FgProgressBar
import com.example.ui.components.WeightTrendChart
import com.example.ui.theme.FloorGainTokens
import com.example.ui.theme.MetricStyleLarge
import com.example.ui.theme.MetricStyleMedium
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.viewmodel.DailyMacroSummary
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun DashboardScreen(
    profile: UserProfileEntity,
    weightLogs: List<WeightLogEntity>,
    todayMacros: DailyMacroSummary,
    recentFoodLogs: List<FoodLogEntryEntity>,
    exercises: List<ExerciseEntity>,
    setLogs: List<WorkoutSetLogEntity>,
    groceries: List<GroceryItemEntity>,
    activities: List<ScheduledActivityEntity>,
    onLogWeight: (String) -> Unit,
    onDeleteWeight: (WeightLogEntity) -> Unit,
    onToggleMode: () -> Unit,
    onJumpWorkout: () -> Unit,
    onJumpGroceries: () -> Unit,
    onJumpCoach: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val ext = FloorGainTokens.colors
    val mode = profile.goalMode
    val isBulk = mode == GoalMode.BULK
    val accent = if (isBulk) MaterialTheme.colorScheme.primary else ext.rose

    val latestWeight = weightLogs.lastOrNull()?.weightLbs ?: profile.startWeightLbs
    val comp = remember(profile, latestWeight) {
        FitnessCalculations.calculateBodyComposition(profile, latestWeight)
    }
    val deltaFromStart = if (isBulk) (latestWeight - profile.startWeightLbs).coerceAtLeast(0.0)
    else (profile.startWeightLbs - latestWeight).coerceAtLeast(0.0)
    val totalGoalSpan = abs(profile.goalWeightLbs - profile.startWeightLbs).coerceAtLeast(0.1)
    val remaining = if (isBulk) (profile.goalWeightLbs - latestWeight).coerceAtLeast(0.0)
    else (latestWeight - profile.goalWeightLbs).coerceAtLeast(0.0)
    val pct = FitnessCalculations.progressFraction(mode, profile.startWeightLbs, latestWeight, profile.goalWeightLbs)

    val scaleRuleNote = remember(mode, weightLogs) {
        FitnessCalculations.evaluateScaleRule(mode, weightLogs)
    }

    val wk = FitnessCalculations.weekFor(profile.activeWeek)
    val sessionExercises = exercises.filter { it.sessionTag == profile.activeSession }
    val doneExercisesCount = sessionExercises.count { ex ->
        (1..wk.sets).all { setIdx ->
            setLogs.any {
                it.weekNumber == profile.activeWeek &&
                    it.sessionTag == profile.activeSession &&
                    it.exerciseId == ex.id &&
                    it.setIndex == setIdx &&
                    it.isCompleted
            }
        }
    }

    val todayIso = LocalDate.now().toString()
    val weekStartIso = LocalDate.now().minusDays(6).toString()
    val cardioBurnToday = activities.filter { it.dateIso == todayIso && it.isCompleted }.sumOf { it.estimatedCaloriesBurned }
    val weekWorkoutsDone = activities.count { it.dateIso >= weekStartIso && it.isCompleted }
    val weekCardioBurn = activities.filter { it.dateIso >= weekStartIso && it.isCompleted }.sumOf { it.estimatedCaloriesBurned }
    val weekAvgCals = remember(recentFoodLogs) {
        val grouped = recentFoodLogs.filter { it.isCompleted }.groupBy { it.dateIso }
        if (grouped.isEmpty()) 0 else grouped.values.map { day -> day.sumOf { it.calories } }.average().toInt()
    }
    val groceryDone = groceries.count { it.isChecked }
    var weightInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Weight & Goal Card
            item {
                FgCard(borderColor = accent.copy(alpha = 0.28f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            FgEyebrow(if (isBulk) "Lean Bulk Journey" else "Cut & Define Journey")
                            Text("Weight Progress", style = MaterialTheme.typography.headlineSmall)
                        }
                        FgPill(
                            text = "%.1f / %.1f lbs".format(deltaFromStart, totalGoalSpan),
                            containerColor = if (isBulk) ext.emeraldSoft else ext.roseSoft,
                            contentColor = if (isBulk) ext.emeraldGlow else ext.rose,
                            icon = if (isBulk) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroStatBox(
                            value = "%.1f".format(latestWeight),
                            label = "Current (lbs)",
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatBox(
                            value = "%.1f".format(profile.goalWeightLbs),
                            label = "Goal (lbs)",
                            valueColor = ext.sky,
                            modifier = Modifier.weight(1f)
                        )
                        HeroStatBox(
                            value = "%.1f".format(comp.bmi),
                            label = "Est. BMI",
                            valueColor = accent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    FgProgressBar(
                        progress = pct,
                        brush = Brush.horizontalGradient(
                            if (isBulk) listOf(MaterialTheme.colorScheme.primary, ext.sky)
                            else listOf(ext.rose, ext.amber)
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isBulk) "Target: +0.5 to 1 lb / wk" else "Target: -0.75 to 1.25 lb / wk",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        Text(
                            text = if (remaining < 0.05) "Goal reached!" else "%.1f lbs to go".format(remaining),
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    WeightTrendChart(
                        logs = weightLogs,
                        startWeightLbs = profile.startWeightLbs,
                        goalWeightLbs = profile.goalWeightLbs,
                        accentColor = accent
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it.filter { c -> c.isDigit() || c == '.' } },
                            placeholder = { Text("Morning weight (lbs)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            leadingIcon = { Icon(Icons.Rounded.Scale, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weight_log_input")
                        )
                        Button(
                            onClick = {
                                onLogWeight(weightInput)
                                weightInput = ""
                            },
                            enabled = weightInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("weight_log_button")
                        ) {
                            Text("Log")
                        }
                    }

                    // Recent logs
                    Spacer(Modifier.height(10.dp))
                    weightLogs.reversed().take(4).forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.cardSubtle)
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "%.1f lbs".format(entry.weightLbs),
                                    style = MetricStyleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(entry.dateIso, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                            if (weightLogs.size > 1) {
                                IconButton(onClick = { onDeleteWeight(entry) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Delete weight entry",
                                        tint = ext.textDim,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Text(
                                    "Start",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.textDim,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Today's Calories & Protein side-by-side
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FgCard(modifier = Modifier.weight(1f)) {
                        FgEyebrow("Today's Calories")
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${todayMacros.calories.toInt()}", style = MetricStyleMedium)
                            Text(
                                "/ ${profile.calorieTarget}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        FgProgressBar(
                            progress = (todayMacros.calories / profile.calorieTarget.coerceAtLeast(1)).toFloat(),
                            brush = Brush.horizontalGradient(listOf(ext.amber, MaterialTheme.colorScheme.tertiary))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Burned: $cardioBurnToday kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }

                    FgCard(modifier = Modifier.weight(1f)) {
                        FgEyebrow("Today's Protein")
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${todayMacros.proteinG.toInt()}g", style = MetricStyleMedium)
                            Text(
                                "/ ${profile.proteinTargetG}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        FgProgressBar(
                            progress = (todayMacros.proteinG / profile.proteinTargetG.coerceAtLeast(1)).toFloat(),
                            brush = Brush.horizontalGradient(listOf(ext.sky, MaterialTheme.colorScheme.primary))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "C ${todayMacros.carbsG.toInt()}g · F ${todayMacros.fatG.toInt()}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }
                }
            }

            // 3. Next Floor Workout & Mon-Fri Pattern
            item {
                FgCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FgEyebrow("Month 1 · ${wk.label} (${wk.shortSpec})")
                            Text(
                                text = if (profile.activeSession == "A") "Full Body A · Push & Legs"
                                else "Full Body B · Shoulders & Hinge",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "$doneExercisesCount of ${sessionExercises.size} exercises completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                        }
                        Button(
                            onClick = onJumpWorkout,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("jump_workout_button")
                        ) {
                            Text("Start")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wk.pattern.forEachIndexed { i, p ->
                            val isA = p == "A"
                            val isB = p == "B"
                            val borderC = when {
                                isA -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                isB -> ext.sky.copy(alpha = 0.55f)
                                else -> ext.border
                            }
                            val labelC = when {
                                isA -> ext.emeraldGlow
                                isB -> ext.sky
                                else -> ext.textMuted
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(1.dp, borderC)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(dayNames[i], style = MaterialTheme.typography.labelSmall, color = ext.textDim)
                                    Text(
                                        if (p == "Rest") "Rest" else "Body $p",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = labelC,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Calorie Surplus / Deficit Calculator & 2-Week Scale Rule
            item {
                FgCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            FgEyebrow("Energy Balance Calculator")
                            Text("Surplus / Deficit", style = MaterialTheme.typography.titleLarge)
                        }
                        FgPill(
                            text = "${FitnessCalculations.signedInt(comp.dailyDelta)} kcal/d",
                            containerColor = if (comp.dailyDelta >= 0) ext.amberSoft else ext.roseSoft,
                            contentColor = if (comp.dailyDelta >= 0) ext.amber else ext.rose,
                            icon = Icons.Rounded.LocalFireDepartment
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroStatBox("${comp.bmr}", "BMR", ext.textMuted, Modifier.weight(1f))
                        HeroStatBox("${comp.tdee}", "TDEE", ext.sky, Modifier.weight(1f))
                        HeroStatBox(
                            FitnessCalculations.signed(comp.projectedWeeklyLbs),
                            "lbs/wk",
                            accent,
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Text(
                            text = scaleRuleNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onToggleMode,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isBulk) "Switch to Cut" else "Switch to Bulk")
                        }
                        FilledTonalButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Edit Stats")
                        }
                    }
                }
            }

            // 5. Body Composition Estimator
            item {
                FgCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            FgEyebrow("U.S. Navy Formula")
                            Text("Body Composition", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            "%.1f%% BF".format(comp.bodyFatPct),
                            style = MetricStyleSmall,
                            color = ext.amber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    BodyCompSplitBar(
                        leanMassLbs = comp.leanMassLbs,
                        fatMassLbs = comp.fatMassLbs,
                        bodyFatPct = comp.bodyFatPct
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Height ${FitnessCalculations.formatHeightFeetInches(profile.heightInches)} · Neck ${profile.neckInches}\" · Waist ${profile.waistInches}\" (edit in Profile)",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }

            // 6. Weekly Progress Summary
            item {
                FgCard {
                    FgEyebrow("Past 7 Days")
                    Text("Weekly Summary", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroStatBox("$weekAvgCals", "Avg kcal", ext.amber, Modifier.weight(1f))
                        HeroStatBox("$weekWorkoutsDone", "Sessions", ext.emeraldGlow, Modifier.weight(1f))
                        HeroStatBox("$weekCardioBurn", "Burned", ext.sky, Modifier.weight(1f))
                    }
                }
            }

            // 7. Quick Links: Groceries + Gemini Coach
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FgCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onJumpGroceries)
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = ext.emeraldGlow, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("Grocery List", style = MaterialTheme.typography.titleMedium)
                        Text("$groceryDone / ${groceries.size} checked", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    FgCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onJumpCoach),
                        borderColor = ext.sky.copy(alpha = 0.35f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ext.sky, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("AI Coach", style = MaterialTheme.typography.titleMedium)
                        Text("Macro & form tips", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroStatBox(
    value: String,
    label: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val ext = FloorGainTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MetricStyleLarge.copy(fontSize = MetricStyleMedium.fontSize),
                color = valueColor,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = ext.textMuted,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
