package com.example.domain

import com.example.data.local.GoalMode
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

data class WeekPrescription(
    val week: Int,
    val label: String,
    val shortSpec: String,
    val sets: Int,
    val repsLabel: String,
    val note: String,
    val eccentricSeconds: Int,
    val pattern: List<String> // Mon..Fri
)

data class QuickBooster(
    val id: String,
    val label: String,
    val name: String,
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val potassiumMg: Double = 0.0,
    val calciumMg: Double = 0.0
)

data class SwapCategory(
    val title: String,
    val items: String
)

data class BodyCompositionResult(
    val bmi: Double,
    val bodyFatPct: Double,
    val leanMassLbs: Double,
    val fatMassLbs: Double,
    val bmr: Int,
    val tdee: Int,
    val dailyDelta: Int, // positive surplus, negative deficit
    val projectedWeeklyLbs: Double
)

object FitnessCalculations {

    val WEEKS: List<WeekPrescription> = listOf(
        WeekPrescription(
            week = 1,
            label = "Week 1",
            shortSpec = "3×8–10",
            sets = 3,
            repsLabel = "8–10 reps",
            note = "3 sets × 8–10 reps · Learn clean floor form · Rest 90–120s.",
            eccentricSeconds = 2,
            pattern = listOf("A", "Rest", "B", "Rest", "A")
        ),
        WeekPrescription(
            week = 2,
            label = "Week 2",
            shortSpec = "3×10–12",
            sets = 3,
            repsLabel = "10–12 reps",
            note = "3 sets × 10–12 reps · Push closer to failure · Rest 90–120s.",
            eccentricSeconds = 2,
            pattern = listOf("B", "Rest", "A", "Rest", "B")
        ),
        WeekPrescription(
            week = 3,
            label = "Week 3",
            shortSpec = "4×10–12",
            sets = 4,
            repsLabel = "10–12 reps",
            note = "4 sets × 10–12 reps · Added volume week · Rest 90–120s.",
            eccentricSeconds = 2,
            pattern = listOf("A", "Rest", "B", "Rest", "A")
        ),
        WeekPrescription(
            week = 4,
            label = "Week 4",
            shortSpec = "4×12+3s",
            sets = 4,
            repsLabel = "12 reps (3s down)",
            note = "4 sets × 12 reps with a 3-second slow lowering phase on every rep.",
            eccentricSeconds = 3,
            pattern = listOf("B", "Rest", "A", "Rest", "B")
        )
    )

    val QUICK_BOOSTERS: List<QuickBooster> = listOf(
        QuickBooster("pb_toast", "+250 · PB Toast", "PB Toast Booster", 250.0, 8.0, 22.0, 14.0, potassiumMg = 200.0),
        QuickBooster("whole_milk", "+150 · Whole Milk", "Cup Whole Milk", 150.0, 8.0, 12.0, 8.0, potassiumMg = 322.0, calciumMg = 276.0),
        QuickBooster("half_shake", "+300 · Half Shake", "Half Weight-Gainer Shake", 300.0, 11.0, 37.0, 12.5, potassiumMg = 495.0, calciumMg = 170.0)
    )

    val CALORIE_SWAPS: List<SwapCategory> = listOf(
        SwapCategory("Proteins", "Whole eggs, chicken thighs, salmon, 85/15 ground beef, Greek yogurt, cottage cheese, tofu/tempeh."),
        SwapCategory("Carbs", "White rice, pasta, potatoes, oats, sourdough/whole-grain bread, tortillas, bananas."),
        SwapCategory("Fats & Boosters", "Olive oil, butter, peanut/almond butter, avocado, cheese, trail mix, whole milk (+1 tbsp oil/butter = ~100–120 kcal)."),
        SwapCategory("Dairy/Nut-Free", "Swap whole milk for soy milk and peanut butter for sunflower seed butter or avocado.")
    )

    // Daily Reference Values for Cronometer-style Micronutrient tracking
    data class MicroTarget(
        val label: String,
        val unit: String,
        val target: Double,
        val isUpperLimit: Boolean = false
    )

    val MICRO_TARGETS = mapOf(
        "fiber" to MicroTarget("Dietary Fiber", "g", 30.0),
        "sugar" to MicroTarget("Total Sugar", "g", 60.0, isUpperLimit = true),
        "sodium" to MicroTarget("Sodium", "mg", 2300.0, isUpperLimit = true),
        "calcium" to MicroTarget("Calcium", "mg", 1000.0),
        "iron" to MicroTarget("Iron", "mg", 14.0),
        "vitC" to MicroTarget("Vitamin C", "mg", 90.0),
        "vitD" to MicroTarget("Vitamin D", "mcg", 15.0),
        "potassium" to MicroTarget("Potassium", "mg", 3500.0),
        "magnesium" to MicroTarget("Magnesium", "mg", 400.0)
    )

    fun weekFor(weekNumber: Int): WeekPrescription =
        WEEKS.firstOrNull { it.week == weekNumber } ?: WEEKS.first()

    fun calculateBmi(weightLbs: Double, heightInches: Double): Double {
        if (heightInches <= 0) return 0.0
        return (weightLbs * 703.0) / (heightInches * heightInches)
    }

    /** U.S. Navy Body Fat % circumference formula */
    fun calculateBodyFatPct(
        isMale: Boolean,
        heightInches: Double,
        neckInches: Double,
        waistInches: Double,
        hipInches: Double
    ): Double {
        return try {
            val raw = if (isMale) {
                val diff = (waistInches - neckInches).coerceAtLeast(1.0)
                86.010 * log10(diff) - 70.041 * log10(heightInches.coerceAtLeast(48.0)) + 36.76
            } else {
                val diff = (waistInches + hipInches - neckInches).coerceAtLeast(1.0)
                163.205 * log10(diff) - 97.684 * log10(heightInches.coerceAtLeast(48.0)) - 78.387
            }
            raw.coerceIn(4.0, 55.0)
        } catch (_: Exception) {
            15.0
        }
    }

    /** Mifflin-St Jeor BMR */
    fun calculateBmr(weightLbs: Double, heightInches: Double, age: Int, isMale: Boolean): Int {
        val kg = weightLbs * 0.45359237
        val cm = heightInches * 2.54
        val base = 10.0 * kg + 6.25 * cm - 5.0 * age
        return (base + if (isMale) 5.0 else -161.0).roundToInt().coerceAtLeast(900)
    }

    fun calculateBodyComposition(profile: UserProfileEntity, currentWeightLbs: Double): BodyCompositionResult {
        val bmi = calculateBmi(currentWeightLbs, profile.heightInches)
        val bfPct = calculateBodyFatPct(
            isMale = profile.isMale,
            heightInches = profile.heightInches,
            neckInches = profile.neckInches,
            waistInches = profile.waistInches,
            hipInches = profile.hipInches
        )
        val fatMass = currentWeightLbs * (bfPct / 100.0)
        val leanMass = (currentWeightLbs - fatMass).coerceAtLeast(0.0)
        val bmr = calculateBmr(currentWeightLbs, profile.heightInches, profile.age, profile.isMale)
        val tdee = (bmr * profile.activityMultiplier).roundToInt()
        val delta = profile.calorieTarget - tdee
        val weeklyRate = (delta * 7.0) / 3500.0
        return BodyCompositionResult(
            bmi = bmi,
            bodyFatPct = bfPct,
            leanMassLbs = leanMass,
            fatMassLbs = fatMass,
            bmr = bmr,
            tdee = tdee,
            dailyDelta = delta,
            projectedWeeklyLbs = weeklyRate
        )
    }

    /** MET-based energy burn: kcal = MET * weight(kg) * duration(hours) */
    fun estimateCaloriesBurned(weightLbs: Double, durationMinutes: Int, met: Double): Int {
        if (durationMinutes <= 0 || met <= 0.0) return 0
        val kg = weightLbs * 0.45359237
        val hours = durationMinutes / 60.0
        return (met * kg * hours).roundToInt()
    }

    fun formatPace(durationMinutes: Int, distanceMiles: Double?): String? {
        if (distanceMiles == null || distanceMiles <= 0.0 || durationMinutes <= 0) return null
        val paceMinPerMi = durationMinutes / distanceMiles
        val mins = paceMinPerMi.toInt()
        val secs = ((paceMinPerMi - mins) * 60).roundToInt().coerceIn(0, 59)
        return "%d:%02d /mi".format(mins, secs)
    }

    /** Evaluates the FloorGain 155 "2-Week Scale Rule" */
    fun evaluateScaleRule(mode: GoalMode, logs: List<WeightLogEntity>): String {
        if (logs.size < 2) {
            return if (mode == GoalMode.BULK) {
                "Log morning weights regularly. If scale stays flat for 2 weeks, add +250 kcal/day."
            } else {
                "Log morning weights regularly. Target 0.75–1.25 lbs loss/week to keep lean mass."
            }
        }
        val first = logs.takeLast(14).first()
        val latest = logs.last()
        val delta = latest.weightLbs - first.weightLbs
        return when (mode) {
            GoalMode.BULK -> when {
                delta < 0.3 -> "Scale is nearly flat (${signed(delta)} lbs). Apply the 2-Week Rule: add +250 kcal (PB Toast or Half Shake)."
                delta in 0.3..2.0 -> "Right in the lean-bulk sweet spot (${signed(delta)} lbs). Keep hitting your protein and floor sets!"
                else -> "Gaining fast (${signed(delta)} lbs). Monitor waist measurement and trim ~150 kcal if fat gain accelerates."
            }
            GoalMode.CUT -> when {
                delta > -0.3 -> "Scale plateau (${signed(delta)} lbs). Trim ~200 kcal or add 1–2 brisk cardio sessions this week."
                delta in -2.5..-0.3 -> "On pace for clean fat loss (${signed(delta)} lbs). Keep protein high to preserve strength."
                else -> "Dropping quickly (${signed(delta)} lbs). Consider bumping carbs +150 kcal to protect muscle and energy."
            }
        }
    }

    fun formatHeightFeetInches(heightInches: Double): String {
        val total = heightInches.roundToInt()
        val ft = total / 12
        val inch = total % 12
        return "$ft'$inch\""
    }

    fun signed(v: Double): String = if (v >= 0) "+%.1f".format(v) else "%.1f".format(v)

    fun signedInt(v: Int): String = if (v >= 0) "+$v" else "$v"

    fun progressFraction(mode: GoalMode, start: Double, current: Double, goal: Double): Float {
        val totalSpan = abs(goal - start)
        if (totalSpan < 0.1) return 0f
        val moved = if (mode == GoalMode.BULK) current - start else start - current
        return (moved / totalSpan).toFloat().coerceIn(0f, 1f)
    }
}
