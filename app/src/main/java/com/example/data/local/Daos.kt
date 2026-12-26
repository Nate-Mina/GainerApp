package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface WeightLogDao {
    @Query("SELECT * FROM weight_logs ORDER BY dateIso ASC, createdAtMs ASC")
    fun observeAllLogs(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY dateIso ASC, createdAtMs ASC")
    suspend fun getAllLogsOnce(): List<WeightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WeightLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<WeightLogEntity>)

    @Delete
    suspend fun deleteLog(log: WeightLogEntity)

    @Query("DELETE FROM weight_logs")
    suspend fun clearAll()
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM exercises WHERE sessionTag = :sessionTag ORDER BY sortOrder ASC")
    fun observeExercisesForSession(sessionTag: String): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY sessionTag ASC, sortOrder ASC")
    fun observeAllExercises(): Flow<List<ExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Query("SELECT * FROM workout_set_logs ORDER BY completedAtMs DESC")
    fun observeAllSetLogs(): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs ORDER BY completedAtMs DESC")
    suspend fun getAllSetLogsOnce(): List<WorkoutSetLogEntity>

    @Query("SELECT * FROM workout_set_logs WHERE weekNumber = :week AND sessionTag = :session ORDER BY setIndex ASC")
    fun observeSetLogsForWeekSession(week: Int, session: String): Flow<List<WorkoutSetLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(log: WorkoutSetLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSetLogs(logs: List<WorkoutSetLogEntity>)

    @Query("DELETE FROM workout_set_logs WHERE weekNumber = :week AND sessionTag = :session")
    suspend fun clearWeekSession(week: Int, session: String)

    @Query("DELETE FROM workout_set_logs WHERE weekNumber = :week AND sessionTag = :session AND exerciseId = :exerciseId AND setIndex = :setIndex")
    suspend fun deleteSpecificSet(week: Int, session: String, exerciseId: String, setIndex: Int)

    @Query("DELETE FROM workout_set_logs")
    suspend fun clearAllSetLogs()
}

@Dao
interface NutritionDao {
    @Query("SELECT * FROM food_items ORDER BY isFavorite DESC, name ASC")
    fun observeAllFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE name LIKE '%' || :query || '%' OR brand LIKE '%' || :query || '%' OR barcode = :query ORDER BY isFavorite DESC, name ASC LIMIT 40")
    fun searchFoods(query: String): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): FoodItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(food: FoodItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoods(foods: List<FoodItemEntity>)

    @Query("SELECT * FROM custom_meals ORDER BY createdAtMs DESC")
    fun observeCustomMeals(): Flow<List<CustomMealEntity>>

    @Query("SELECT * FROM custom_meals ORDER BY createdAtMs DESC")
    suspend fun getCustomMealsOnce(): List<CustomMealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomMeal(meal: CustomMealEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomMeals(meals: List<CustomMealEntity>)

    @Delete
    suspend fun deleteCustomMeal(meal: CustomMealEntity)

    @Query("DELETE FROM custom_meals")
    suspend fun clearCustomMeals()

    @Query("SELECT * FROM food_log_entries WHERE dateIso = :dateIso ORDER BY loggedAtMs ASC")
    fun observeLogsForDate(dateIso: String): Flow<List<FoodLogEntryEntity>>

    @Query("SELECT * FROM food_log_entries WHERE dateIso >= :startDateIso ORDER BY dateIso DESC, loggedAtMs DESC")
    fun observeLogsSince(startDateIso: String): Flow<List<FoodLogEntryEntity>>

    @Query("SELECT * FROM food_log_entries ORDER BY dateIso DESC, loggedAtMs DESC")
    suspend fun getAllFoodLogsOnce(): List<FoodLogEntryEntity>

    @Query("SELECT COUNT(*) FROM food_log_entries WHERE dateIso = :dateIso AND templateKey IS NOT NULL")
    suspend fun countDefaultMealsForDate(dateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLog(entry: FoodLogEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllFoodLogs(entries: List<FoodLogEntryEntity>)

    @Update
    suspend fun updateFoodLog(entry: FoodLogEntryEntity)

    @Delete
    suspend fun deleteFoodLog(entry: FoodLogEntryEntity)

    @Query("UPDATE food_log_entries SET isCompleted = 0 WHERE dateIso = :dateIso AND templateKey IS NOT NULL")
    suspend fun resetDefaultMealsForDate(dateIso: String)

    @Query("DELETE FROM food_log_entries WHERE dateIso = :dateIso AND templateKey IS NULL")
    suspend fun deleteCustomEntriesForDate(dateIso: String)

    @Query("DELETE FROM food_log_entries")
    suspend fun clearAllFoodLogs()
}

@Dao
interface GroceryDao {
    @Query("SELECT * FROM grocery_items ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<GroceryItemEntity>>

    @Query("SELECT * FROM grocery_items ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<GroceryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: GroceryItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<GroceryItemEntity>)

    @Update
    suspend fun update(item: GroceryItemEntity)

    @Delete
    suspend fun delete(item: GroceryItemEntity)

    @Query("UPDATE grocery_items SET isChecked = 0")
    suspend fun resetAllChecks()

    @Query("DELETE FROM grocery_items")
    suspend fun clearAll()
}

@Dao
interface PlannerDao {
    @Query("SELECT * FROM scheduled_activities ORDER BY dateIso ASC, id ASC")
    fun observeAll(): Flow<List<ScheduledActivityEntity>>

    @Query("SELECT * FROM scheduled_activities ORDER BY dateIso ASC, id ASC")
    suspend fun getAllOnce(): List<ScheduledActivityEntity>

    @Query("SELECT * FROM scheduled_activities WHERE dateIso = :dateIso ORDER BY id ASC")
    fun observeForDate(dateIso: String): Flow<List<ScheduledActivityEntity>>

    @Query("SELECT * FROM scheduled_activities WHERE dateIso >= :startDateIso ORDER BY dateIso ASC")
    fun observeSince(startDateIso: String): Flow<List<ScheduledActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: ScheduledActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(activities: List<ScheduledActivityEntity>)

    @Update
    suspend fun update(activity: ScheduledActivityEntity)

    @Delete
    suspend fun delete(activity: ScheduledActivityEntity)

    @Query("DELETE FROM scheduled_activities")
    suspend fun clearAll()
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coach_messages ORDER BY timestampMs ASC, id ASC")
    fun observeMessages(): Flow<List<CoachMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: CoachMessageEntity): Long

    @Query("DELETE FROM coach_messages")
    suspend fun clearAll()
}
