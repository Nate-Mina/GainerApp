package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.CoachMessageEntity
import com.example.data.local.CustomMealEntity
import com.example.data.local.ExerciseEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.FoodLogEntryEntity
import com.example.data.local.GoalMode
import com.example.data.local.GroceryItemEntity
import com.example.data.local.ScheduledActivityEntity
import com.example.data.local.SeedData
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutSetLogEntity
import com.example.data.remote.BackupBundle
import com.example.data.remote.OpenFoodFactsClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate

class FloorGainRepository(private val db: AppDatabase) {

    val profile: Flow<UserProfileEntity?> = db.profileDao().observeProfile()
    val weightLogs: Flow<List<WeightLogEntity>> = db.weightLogDao().observeAllLogs()
    val allExercises: Flow<List<ExerciseEntity>> = db.workoutDao().observeAllExercises()
    val allSetLogs: Flow<List<WorkoutSetLogEntity>> = db.workoutDao().observeAllSetLogs()
    val allFoods: Flow<List<FoodItemEntity>> = db.nutritionDao().observeAllFoods()
    val customMeals: Flow<List<CustomMealEntity>> = db.nutritionDao().observeCustomMeals()
    val groceries: Flow<List<GroceryItemEntity>> = db.groceryDao().observeAll()
    val activities: Flow<List<ScheduledActivityEntity>> = db.plannerDao().observeAll()
    val coachMessages: Flow<List<CoachMessageEntity>> = db.coachDao().observeMessages()

    fun observeFoodLogsForDate(dateIso: String): Flow<List<FoodLogEntryEntity>> =
        db.nutritionDao().observeLogsForDate(dateIso)

    fun observeFoodLogsSince(startDateIso: String): Flow<List<FoodLogEntryEntity>> =
        db.nutritionDao().observeLogsSince(startDateIso)

    fun searchLocalFoods(query: String): Flow<List<FoodItemEntity>> =
        if (query.isBlank()) db.nutritionDao().observeAllFoods()
        else db.nutritionDao().searchFoods(query.trim())

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val todayIso = today.toString()

        if (db.profileDao().getProfileOnce() == null) {
            db.profileDao().upsertProfile(SeedData.defaultProfile())
        }
        if (db.weightLogDao().getAllLogsOnce().isEmpty()) {
            db.weightLogDao().insertAll(SeedData.defaultWeightLogs(today))
        }
        if (db.workoutDao().observeAllExercises().first().isEmpty()) {
            db.workoutDao().insertExercises(SeedData.defaultExercises)
        }
        if (db.nutritionDao().observeAllFoods().first().isEmpty()) {
            db.nutritionDao().upsertFoods(SeedData.bundledFoods)
        }
        if (db.nutritionDao().countDefaultMealsForDate(todayIso) == 0) {
            db.nutritionDao().insertAllFoodLogs(SeedData.defaultMealsForDate(todayIso))
        }
        if (db.groceryDao().getAllOnce().isEmpty()) {
            db.groceryDao().insertAll(SeedData.defaultGroceries)
        }
        if (db.plannerDao().getAllOnce().isEmpty()) {
            db.plannerDao().insertAll(SeedData.defaultWeeklySchedule(today))
        }
    }

    // Profile
    suspend fun updateProfile(profile: UserProfileEntity) =
        db.profileDao().upsertProfile(profile.copy(updatedAtMs = System.currentTimeMillis()))

    suspend fun toggleMode(current: UserProfileEntity): GoalMode {
        val next = if (current.goalMode == GoalMode.BULK) GoalMode.CUT else GoalMode.BULK
        db.profileDao().upsertProfile(current.copy(mode = next.name, updatedAtMs = System.currentTimeMillis()))
        return next
    }

    suspend fun setActiveWeekSession(week: Int, session: String) {
        val current = db.profileDao().getProfileOnce() ?: SeedData.defaultProfile()
        db.profileDao().upsertProfile(
            current.copy(activeWeek = week, activeSession = session, updatedAtMs = System.currentTimeMillis())
        )
    }

    // Weight logs
    suspend fun addWeightLog(weightLbs: Double, note: String = "", bodyFatPct: Double? = null) {
        val today = LocalDate.now().toString()
        db.weightLogDao().insertLog(
            WeightLogEntity(
                dateIso = today,
                weightLbs = Math.round(weightLbs * 10.0) / 10.0,
                bodyFatPct = bodyFatPct,
                note = note.trim()
            )
        )
    }

    suspend fun deleteWeightLog(log: WeightLogEntity) = db.weightLogDao().deleteLog(log)

    // Workouts
    suspend fun upsertSetLog(log: WorkoutSetLogEntity) {
        db.workoutDao().deleteSpecificSet(log.weekNumber, log.sessionTag, log.exerciseId, log.setIndex)
        db.workoutDao().upsertSetLog(log)
    }

    suspend fun removeSetLog(week: Int, session: String, exerciseId: String, setIndex: Int) {
        db.workoutDao().deleteSpecificSet(week, session, exerciseId, setIndex)
    }

    suspend fun resetWeekSession(week: Int, session: String) {
        db.workoutDao().clearWeekSession(week, session)
    }

    // Nutrition & Open Food Facts
    suspend fun toggleFoodLogCompleted(entry: FoodLogEntryEntity) {
        db.nutritionDao().updateFoodLog(entry.copy(isCompleted = !entry.isCompleted))
    }

    suspend fun addFoodLog(entry: FoodLogEntryEntity) {
        db.nutritionDao().insertFoodLog(entry)
    }

    suspend fun deleteFoodLog(entry: FoodLogEntryEntity) {
        db.nutritionDao().deleteFoodLog(entry)
    }

    suspend fun resetTodayMeals(dateIso: String) {
        db.nutritionDao().resetDefaultMealsForDate(dateIso)
        db.nutritionDao().deleteCustomEntriesForDate(dateIso)
    }

    suspend fun ensureDefaultMealsForDate(dateIso: String) = withContext(Dispatchers.IO) {
        if (db.nutritionDao().countDefaultMealsForDate(dateIso) == 0) {
            db.nutritionDao().insertAllFoodLogs(SeedData.defaultMealsForDate(dateIso))
        }
    }

    suspend fun saveCustomMeal(meal: CustomMealEntity) {
        db.nutritionDao().insertCustomMeal(meal)
    }

    suspend fun deleteCustomMeal(meal: CustomMealEntity) {
        db.nutritionDao().deleteCustomMeal(meal)
    }

    suspend fun saveCustomFood(food: FoodItemEntity) {
        db.nutritionDao().upsertFood(food)
    }

    suspend fun searchOpenFoodFacts(query: String): Result<List<FoodItemEntity>> = withContext(Dispatchers.IO) {
        try {
            val response = OpenFoodFactsClient.service.searchProducts(query.trim())
            val items = OpenFoodFactsClient.parseSearchJson(response.string())
            if (items.isNotEmpty()) {
                db.nutritionDao().upsertFoods(items)
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun lookupBarcode(barcode: String): Result<FoodItemEntity?> = withContext(Dispatchers.IO) {
        val clean = barcode.trim()
        if (clean.isBlank()) return@withContext Result.success(null)
        // Check local Room cache first for instant offline lookup
        val cached = db.nutritionDao().findByBarcode(clean)
        if (cached != null) return@withContext Result.success(cached)
        return@withContext try {
            val response = OpenFoodFactsClient.service.getProductByBarcode(clean)
            val parsed = OpenFoodFactsClient.parseProductJson(response.string(), clean)
            if (parsed != null) db.nutritionDao().upsertFood(parsed)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Groceries
    suspend fun toggleGrocery(item: GroceryItemEntity) {
        db.groceryDao().update(item.copy(isChecked = !item.isChecked))
    }

    suspend fun addGrocery(name: String, qty: String, aisle: String = "Custom Items") {
        db.groceryDao().insert(
            GroceryItemEntity(
                aisle = aisle,
                name = name.trim(),
                quantity = qty.trim().ifBlank { "1" },
                isChecked = false,
                isCustom = true,
                sortOrder = 99
            )
        )
    }

    suspend fun deleteGrocery(item: GroceryItemEntity) = db.groceryDao().delete(item)
    suspend fun resetGroceries() = db.groceryDao().resetAllChecks()

    // Planner
    suspend fun addActivity(activity: ScheduledActivityEntity) = db.plannerDao().insert(activity)
    suspend fun toggleActivityCompleted(activity: ScheduledActivityEntity) {
        val done = !activity.isCompleted
        db.plannerDao().update(
            activity.copy(
                isCompleted = done,
                completedAtMs = if (done) System.currentTimeMillis() else null
            )
        )
    }
    suspend fun deleteActivity(activity: ScheduledActivityEntity) = db.plannerDao().delete(activity)

    // Coach
    suspend fun insertCoachMessage(msg: CoachMessageEntity) = db.coachDao().insert(msg)
    suspend fun clearCoachMessages() = db.coachDao().clearAll()

    // Cloud Backup Snapshot
    suspend fun exportBackupBundle(): BackupBundle = withContext(Dispatchers.IO) {
        BackupBundle(
            profile = db.profileDao().getProfileOnce() ?: SeedData.defaultProfile(),
            weights = db.weightLogDao().getAllLogsOnce(),
            sets = db.workoutDao().getAllSetLogsOnce(),
            foodLogs = db.nutritionDao().getAllFoodLogsOnce(),
            groceries = db.groceryDao().getAllOnce(),
            activities = db.plannerDao().getAllOnce()
        )
    }

    suspend fun importBackupBundle(bundle: BackupBundle) = withContext(Dispatchers.IO) {
        db.profileDao().upsertProfile(bundle.profile.copy(lastSyncedAtMs = System.currentTimeMillis()))
        if (bundle.weights.isNotEmpty()) {
            db.weightLogDao().clearAll()
            db.weightLogDao().insertAll(bundle.weights)
        }
        if (bundle.sets.isNotEmpty()) {
            db.workoutDao().clearAllSetLogs()
            db.workoutDao().insertAllSetLogs(bundle.sets)
        }
        if (bundle.foodLogs.isNotEmpty()) {
            db.nutritionDao().clearAllFoodLogs()
            db.nutritionDao().insertAllFoodLogs(bundle.foodLogs)
        }
        if (bundle.groceries.isNotEmpty()) {
            db.groceryDao().clearAll()
            db.groceryDao().insertAll(bundle.groceries)
        }
        if (bundle.activities.isNotEmpty()) {
            db.plannerDao().clearAll()
            db.plannerDao().insertAll(bundle.activities)
        }
    }

    suspend fun markSyncedNow() = withContext(Dispatchers.IO) {
        val current = db.profileDao().getProfileOnce() ?: SeedData.defaultProfile()
        db.profileDao().upsertProfile(current.copy(lastSyncedAtMs = System.currentTimeMillis()))
    }
}
