package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class GoalMode { BULK, CUT }

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    SHAKE("Afternoon Shake"),
    DINNER("Dinner"),
    SNACK("Snacks & Boosters")
}

enum class ActivityType(val label: String, val defaultMet: Double) {
    FLOOR_A("Full Body A", 5.0),
    FLOOR_B("Full Body B", 5.0),
    WEIGHTS("Weight Training", 5.5),
    RUN("Running", 9.8),
    WALK("Walking", 3.5),
    CYCLE("Cycling", 7.5),
    HIIT("HIIT", 9.0),
    SWIM("Swimming", 8.0),
    ROW("Rowing", 7.0),
    REST("Rest Day", 0.0)
}

enum class FoodSource { BUNDLED, OPEN_FOOD_FACTS, CUSTOM }

enum class ChatRole { USER, MODEL }

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Athlete",
    val mode: String = GoalMode.BULK.name,
    val heightInches: Double = 69.0, // 5'9"
    val age: Int = 24,
    val isMale: Boolean = true,
    val activityMultiplier: Double = 1.55, // Moderate (3-5 days/week)
    // Bulk targets (FloorGain 155 defaults)
    val bulkStartWeightLbs: Double = 115.0,
    val bulkGoalWeightLbs: Double = 155.0,
    val bulkWeeklyRateLbs: Double = 0.75,
    val bulkCaloriesTarget: Int = 2500,
    val bulkProteinTargetG: Int = 128,
    val bulkCarbsTargetG: Int = 320,
    val bulkFatTargetG: Int = 80,
    // Cut targets (customizable)
    val cutStartWeightLbs: Double = 155.0,
    val cutGoalWeightLbs: Double = 142.0,
    val cutWeeklyRateLbs: Double = -1.0,
    val cutCaloriesTarget: Int = 1950,
    val cutProteinTargetG: Int = 150,
    val cutCarbsTargetG: Int = 175,
    val cutFatTargetG: Int = 62,
    // Body measurements for U.S. Navy Body Composition estimator
    val neckInches: Double = 14.5,
    val waistInches: Double = 28.5,
    val hipInches: Double = 35.0,
    // Active workout progression selection
    val activeWeek: Int = 1,
    val activeSession: String = "A",
    val lastSyncedAtMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val goalMode: GoalMode get() = GoalMode.entries.firstOrNull { it.name == mode } ?: GoalMode.BULK
    val startWeightLbs: Double get() = if (goalMode == GoalMode.BULK) bulkStartWeightLbs else cutStartWeightLbs
    val goalWeightLbs: Double get() = if (goalMode == GoalMode.BULK) bulkGoalWeightLbs else cutGoalWeightLbs
    val calorieTarget: Int get() = if (goalMode == GoalMode.BULK) bulkCaloriesTarget else cutCaloriesTarget
    val proteinTargetG: Int get() = if (goalMode == GoalMode.BULK) bulkProteinTargetG else cutProteinTargetG
    val carbsTargetG: Int get() = if (goalMode == GoalMode.BULK) bulkCarbsTargetG else cutCarbsTargetG
    val fatTargetG: Int get() = if (goalMode == GoalMode.BULK) bulkFatTargetG else cutFatTargetG
}

@Entity(tableName = "weight_logs", indices = [Index("dateIso")])
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val weightLbs: Double,
    val bodyFatPct: Double? = null,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: String,
    val formCue: String,
    val progressionTip: String,
    val animationKey: String,
    val sessionTag: String, // "A", "B", "CUSTOM"
    val defaultHoldSeconds: Int = 0,
    val sortOrder: Int = 0,
    val isFloorRoutine: Boolean = true
)

@Entity(
    tableName = "workout_set_logs",
    indices = [Index(value = ["weekNumber", "sessionTag", "exerciseId", "setIndex"])]
)
data class WorkoutSetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val weekNumber: Int,
    val sessionTag: String,
    val exerciseId: String,
    val setIndex: Int,
    val targetReps: String,
    val completedReps: Int,
    val weightLbs: Double = 0.0,
    val rpe: Double = 8.0,
    val holdSeconds: Int = 0,
    val isCompleted: Boolean = true,
    val completedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "food_items", indices = [Index("barcode"), Index("name")])
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val barcode: String? = null,
    val name: String,
    val brand: String = "",
    val source: String = FoodSource.BUNDLED.name,
    val servingLabel: String = "100g",
    val servingSizeG: Double = 100.0,
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val isFavorite: Boolean = false
)

@Entity(tableName = "custom_meals")
data class CustomMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val mealSlot: String = MealSlot.SNACK.name,
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "food_log_entries", indices = [Index("dateIso")])
data class FoodLogEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val mealSlot: String,
    val templateKey: String? = null, // non-null for FloorGain 155 default meal slots
    val name: String,
    val description: String = "",
    val servings: Double = 1.0,
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val isCompleted: Boolean = true,
    val loggedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val aisle: String,
    val name: String,
    val quantity: String,
    val isChecked: Boolean = false,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "scheduled_activities", indices = [Index("dateIso")])
data class ScheduledActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val title: String,
    val type: String = ActivityType.FLOOR_A.name,
    val durationMinutes: Int = 40,
    val distanceMiles: Double? = null,
    val metValue: Double = 5.0,
    val estimatedCaloriesBurned: Int = 0,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val completedAtMs: Long? = null
) {
    val activityType: ActivityType
        get() = ActivityType.entries.firstOrNull { it.name == type } ?: ActivityType.FLOOR_A
}

@Entity(tableName = "coach_messages")
data class CoachMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val text: String,
    val contextSnapshot: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)
