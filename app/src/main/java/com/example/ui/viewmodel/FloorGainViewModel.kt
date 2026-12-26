package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityType
import com.example.data.local.ChatRole
import com.example.data.local.CoachMessageEntity
import com.example.data.local.CustomMealEntity
import com.example.data.local.ExerciseEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.FoodLogEntryEntity
import com.example.data.local.FoodSource
import com.example.data.local.GoalMode
import com.example.data.local.GroceryItemEntity
import com.example.data.local.MealSlot
import com.example.data.local.ScheduledActivityEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutSetLogEntity
import com.example.data.remote.CloudBackupSummary
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.GeminiCoachService
import com.example.data.repository.FloorGainRepository
import com.example.domain.FitnessCalculations
import com.example.domain.QuickBooster
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AppTab(val label: String) {
    TODAY("Today"),
    WORKOUT("Workout"),
    NUTRITION("Nutrition"),
    PLANNER("Planner"),
    COACH("Coach")
}

enum class NutritionSubTab(val label: String) {
    LOG("Log"),
    FOODS("Foods"),
    MICROS("Micros"),
    GROCERIES("Groceries")
}

data class DailyMacroSummary(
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
    val magnesiumMg: Double = 0.0
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val partialText: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

sealed interface FoodSearchState {
    data object Idle : FoodSearchState
    data object Loading : FoodSearchState
    data class Success(val remoteItems: List<FoodItemEntity>) : FoodSearchState
    data class Error(val message: String) : FoodSearchState
}

sealed interface BarcodeState {
    data object Idle : BarcodeState
    data object Loading : BarcodeState
    data class Found(val item: FoodItemEntity) : BarcodeState
    data class NotFound(val barcode: String) : BarcodeState
    data class Error(val message: String) : BarcodeState
}

sealed interface SyncState {
    data object Idle : SyncState
    data object Working : SyncState
    data class Success(val message: String, val summary: CloudBackupSummary? = null) : SyncState
    data class Error(val message: String) : SyncState
}

data class RestTimerState(
    val presetSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val isRunning: Boolean = false
)

class FloorGainViewModel(
    private val repository: FloorGainRepository,
    private val cloudSync: CloudSyncRepository,
    private val coachService: GeminiCoachService
) : ViewModel() {

    private val _todayIso = MutableStateFlow(LocalDate.now().toString())
    val todayIso: StateFlow<String> = _todayIso.asStateFlow()

    val profile: StateFlow<UserProfileEntity> = repository.profile
        .let { flow ->
            MutableStateFlow(UserProfileEntity()).also { backing ->
                viewModelScope.launch {
                    flow.collect { entity ->
                        if (entity != null) backing.value = entity
                    }
                }
            }
        }

    val weightLogs: StateFlow<List<WeightLogEntity>> = repository.weightLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExercises: StateFlow<List<ExerciseEntity>> = repository.allExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSetLogs: StateFlow<List<WorkoutSetLogEntity>> = repository.allSetLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayFoodLogs: StateFlow<List<FoodLogEntryEntity>> = _todayIso
        .flatMapLatest { date -> repository.observeFoodLogsForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentFoodLogs: StateFlow<List<FoodLogEntryEntity>> = repository
        .observeFoodLogsSince(LocalDate.now().minusDays(6).toString())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customMeals: StateFlow<List<CustomMealEntity>> = repository.customMeals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groceries: StateFlow<List<GroceryItemEntity>> = repository.groceries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activities: StateFlow<List<ScheduledActivityEntity>> = repository.activities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coachMessages: StateFlow<List<CoachMessageEntity>> = repository.coachMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _foodSearchQuery = MutableStateFlow("")
    val foodSearchQuery: StateFlow<String> = _foodSearchQuery.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val localSearchResults: StateFlow<List<FoodItemEntity>> = _foodSearchQuery
        .flatMapLatest { q -> repository.searchLocalFoods(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _foodSearchState = MutableStateFlow<FoodSearchState>(FoodSearchState.Idle)
    val foodSearchState: StateFlow<FoodSearchState> = _foodSearchState.asStateFlow()

    private val _barcodeState = MutableStateFlow<BarcodeState>(BarcodeState.Idle)
    val barcodeState: StateFlow<BarcodeState> = _barcodeState.asStateFlow()

    private val _coachState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachState: StateFlow<CoachUiState> = _coachState.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _timerState = MutableStateFlow(RestTimerState())
    val timerState: StateFlow<RestTimerState> = _timerState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _timerCompleteEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val timerCompleteEvent: SharedFlow<Unit> = _timerCompleteEvent.asSharedFlow()

    private var timerJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    // ---- Profile & Mode Toggle ----
    fun toggleBulkCutMode() {
        viewModelScope.launch {
            val next = repository.toggleMode(profile.value)
            val label = if (next == GoalMode.BULK) "Lean Bulk mode active" else "Cut mode active"
            _toastEvent.tryEmit(label)
        }
    }

    fun saveProfile(updated: UserProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(updated)
            _toastEvent.tryEmit("Profile saved")
        }
    }

    // ---- Weight Logs ----
    fun logWeight(rawWeight: String, note: String = "") {
        val value = rawWeight.toDoubleOrNull()
        if (value == null || value !in 50.0..500.0) {
            _toastEvent.tryEmit("Enter a valid weight (50–500 lbs)")
            return
        }
        viewModelScope.launch {
            val bf = FitnessCalculations.calculateBodyComposition(profile.value, value).bodyFatPct
            repository.addWeightLog(value, note, bf)
            _toastEvent.tryEmit("Logged %.1f lbs".format(value))
        }
    }

    fun deleteWeightLog(log: WeightLogEntity) {
        if (weightLogs.value.size <= 1) {
            _toastEvent.tryEmit("Keep at least one baseline entry")
            return
        }
        viewModelScope.launch {
            repository.deleteWeightLog(log)
            _toastEvent.tryEmit("Weight entry removed")
        }
    }

    // ---- Floor Workout & Rest Timer ----
    fun selectWeek(week: Int) {
        viewModelScope.launch {
            repository.setActiveWeekSession(week, profile.value.activeSession)
        }
    }

    fun selectSession(session: String) {
        viewModelScope.launch {
            repository.setActiveWeekSession(profile.value.activeWeek, session)
        }
    }

    fun toggleWorkoutSet(
        exercise: ExerciseEntity,
        setIndex: Int,
        reps: Int,
        weightLbs: Double,
        rpe: Double,
        holdSeconds: Int
    ) {
        val p = profile.value
        val wk = FitnessCalculations.weekFor(p.activeWeek)
        val existing = allSetLogs.value.firstOrNull {
            it.weekNumber == p.activeWeek &&
                it.sessionTag == p.activeSession &&
                it.exerciseId == exercise.id &&
                it.setIndex == setIndex &&
                it.isCompleted
        }
        viewModelScope.launch {
            if (existing != null) {
                repository.removeSetLog(p.activeWeek, p.activeSession, exercise.id, setIndex)
            } else {
                repository.upsertSetLog(
                    WorkoutSetLogEntity(
                        dateIso = _todayIso.value,
                        weekNumber = p.activeWeek,
                        sessionTag = p.activeSession,
                        exerciseId = exercise.id,
                        setIndex = setIndex,
                        targetReps = if (exercise.defaultHoldSeconds > 0) "20–45s" else wk.repsLabel,
                        completedReps = reps,
                        weightLbs = weightLbs,
                        rpe = rpe,
                        holdSeconds = holdSeconds,
                        isCompleted = true
                    )
                )
                if (_timerState.value.remainingSeconds == 0) {
                    setTimerPreset(_timerState.value.presetSeconds)
                }
            }
        }
    }

    fun resetCurrentSession() {
        val p = profile.value
        viewModelScope.launch {
            repository.resetWeekSession(p.activeWeek, p.activeSession)
            _toastEvent.tryEmit("Week ${p.activeWeek} Session ${p.activeSession} reset")
        }
    }

    fun setTimerPreset(seconds: Int) {
        timerJob?.cancel()
        timerJob = null
        _timerState.value = RestTimerState(presetSeconds = seconds, remainingSeconds = seconds, isRunning = false)
    }

    fun toggleTimer() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            timerJob = null
            _timerState.value = current.copy(isRunning = false)
            return
        }
        val startSec = if (current.remainingSeconds <= 0) current.presetSeconds else current.remainingSeconds
        _timerState.value = current.copy(remainingSeconds = startSec, isRunning = true)
        timerJob = viewModelScope.launch {
            var left = startSec
            while (left > 0) {
                delay(1000L)
                left--
                _timerState.value = _timerState.value.copy(remainingSeconds = left)
            }
            _timerState.value = _timerState.value.copy(isRunning = false)
            _timerCompleteEvent.tryEmit(Unit)
            _toastEvent.tryEmit("Rest complete — next set!")
        }
    }

    fun resetTimer() = setTimerPreset(_timerState.value.presetSeconds)

    // ---- Nutrition, Search, Barcode & Groceries ----
    fun summarizeMacros(logs: List<FoodLogEntryEntity>): DailyMacroSummary {
        val done = logs.filter { it.isCompleted }
        return DailyMacroSummary(
            calories = done.sumOf { it.calories },
            proteinG = done.sumOf { it.proteinG },
            carbsG = done.sumOf { it.carbsG },
            fatG = done.sumOf { it.fatG },
            fiberG = done.sumOf { it.fiberG },
            sugarG = done.sumOf { it.sugarG },
            sodiumMg = done.sumOf { it.sodiumMg },
            calciumMg = done.sumOf { it.calciumMg },
            ironMg = done.sumOf { it.ironMg },
            vitaminCMg = done.sumOf { it.vitaminCMg },
            vitaminDMcg = done.sumOf { it.vitaminDMcg },
            potassiumMg = done.sumOf { it.potassiumMg },
            magnesiumMg = done.sumOf { it.magnesiumMg }
        )
    }

    fun toggleMealCompleted(entry: FoodLogEntryEntity) {
        viewModelScope.launch { repository.toggleFoodLogCompleted(entry) }
    }

    fun deleteFoodLog(entry: FoodLogEntryEntity) {
        viewModelScope.launch { repository.deleteFoodLog(entry) }
    }

    fun addQuickBooster(booster: QuickBooster) {
        viewModelScope.launch {
            repository.addFoodLog(
                FoodLogEntryEntity(
                    dateIso = _todayIso.value,
                    mealSlot = MealSlot.SNACK.name,
                    name = booster.name,
                    description = "2-Week Rule Booster",
                    calories = booster.calories,
                    proteinG = booster.proteinG,
                    carbsG = booster.carbsG,
                    fatG = booster.fatG,
                    potassiumMg = booster.potassiumMg,
                    calciumMg = booster.calciumMg,
                    isCompleted = true
                )
            )
            _toastEvent.tryEmit("Added ${booster.name} (+${booster.calories.toInt()} kcal)")
        }
    }

    fun logFoodItem(item: FoodItemEntity, servings: Double, mealSlot: MealSlot) {
        val mult = servings.coerceIn(0.1, 20.0)
        viewModelScope.launch {
            repository.addFoodLog(
                FoodLogEntryEntity(
                    dateIso = _todayIso.value,
                    mealSlot = mealSlot.name,
                    name = item.name,
                    description = buildString {
                        if (item.brand.isNotBlank()) append("${item.brand} · ")
                        append("%.1f × %s".format(mult, item.servingLabel))
                    },
                    servings = mult,
                    calories = item.calories * mult,
                    proteinG = item.proteinG * mult,
                    carbsG = item.carbsG * mult,
                    fatG = item.fatG * mult,
                    fiberG = item.fiberG * mult,
                    sugarG = item.sugarG * mult,
                    sodiumMg = item.sodiumMg * mult,
                    calciumMg = item.calciumMg * mult,
                    ironMg = item.ironMg * mult,
                    vitaminCMg = item.vitaminCMg * mult,
                    vitaminDMcg = item.vitaminDMcg * mult,
                    potassiumMg = item.potassiumMg * mult,
                    magnesiumMg = item.magnesiumMg * mult,
                    isCompleted = true
                )
            )
            _toastEvent.tryEmit("Logged ${item.name}")
        }
    }

    fun logCustomEntry(
        name: String,
        calories: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        slot: MealSlot,
        saveAsTemplate: Boolean
    ) {
        viewModelScope.launch {
            repository.addFoodLog(
                FoodLogEntryEntity(
                    dateIso = _todayIso.value,
                    mealSlot = slot.name,
                    name = name.trim(),
                    description = "Custom entry",
                    calories = calories,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatG = fatG,
                    isCompleted = true
                )
            )
            if (saveAsTemplate) {
                repository.saveCustomMeal(
                    CustomMealEntity(
                        name = name.trim(),
                        description = "Saved custom meal",
                        mealSlot = slot.name,
                        calories = calories,
                        proteinG = proteinG,
                        carbsG = carbsG,
                        fatG = fatG
                    )
                )
                repository.saveCustomFood(
                    FoodItemEntity(
                        id = "custom_${System.currentTimeMillis()}",
                        name = name.trim(),
                        brand = "Custom",
                        source = FoodSource.CUSTOM.name,
                        servingLabel = "1 meal",
                        servingSizeG = 100.0,
                        calories = calories,
                        proteinG = proteinG,
                        carbsG = carbsG,
                        fatG = fatG,
                        isFavorite = true
                    )
                )
            }
            _toastEvent.tryEmit("Logged ${name.trim()} (+${calories.toInt()} kcal)")
        }
    }

    fun logSavedCustomMeal(meal: CustomMealEntity) {
        viewModelScope.launch {
            repository.addFoodLog(
                FoodLogEntryEntity(
                    dateIso = _todayIso.value,
                    mealSlot = meal.mealSlot,
                    name = meal.name,
                    description = meal.description,
                    calories = meal.calories,
                    proteinG = meal.proteinG,
                    carbsG = meal.carbsG,
                    fatG = meal.fatG,
                    fiberG = meal.fiberG,
                    sugarG = meal.sugarG,
                    sodiumMg = meal.sodiumMg,
                    calciumMg = meal.calciumMg,
                    ironMg = meal.ironMg,
                    vitaminCMg = meal.vitaminCMg,
                    vitaminDMcg = meal.vitaminDMcg,
                    potassiumMg = meal.potassiumMg,
                    magnesiumMg = meal.magnesiumMg,
                    isCompleted = true
                )
            )
            _toastEvent.tryEmit("Logged ${meal.name}")
        }
    }

    fun deleteCustomMeal(meal: CustomMealEntity) {
        viewModelScope.launch { repository.deleteCustomMeal(meal) }
    }

    fun resetTodayMeals() {
        viewModelScope.launch {
            repository.resetTodayMeals(_todayIso.value)
            _toastEvent.tryEmit("Daily meals reset")
        }
    }

    fun updateFoodSearchQuery(q: String) {
        _foodSearchQuery.value = q
        if (q.isBlank()) {
            _foodSearchState.value = FoodSearchState.Idle
        }
    }

    fun searchOpenFoodFactsOnline() {
        val q = _foodSearchQuery.value.trim()
        if (q.length < 2) {
            _toastEvent.tryEmit("Type at least 2 characters to search online")
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _foodSearchState.value = FoodSearchState.Loading
            val res = repository.searchOpenFoodFacts(q)
            res.fold(
                onSuccess = { items ->
                    _foodSearchState.value = FoodSearchState.Success(items)
                    if (items.isEmpty()) _toastEvent.tryEmit("No online matches found")
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _foodSearchState.value = FoodSearchState.Error(
                        e.localizedMessage ?: "Offline or Open Food Facts unreachable."
                    )
                }
            )
        }
    }

    fun lookupBarcode(code: String) {
        viewModelScope.launch {
            _barcodeState.value = BarcodeState.Loading
            val res = repository.lookupBarcode(code)
            res.fold(
                onSuccess = { item ->
                    _barcodeState.value = if (item != null) BarcodeState.Found(item) else BarcodeState.NotFound(code)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _barcodeState.value = BarcodeState.Error(e.localizedMessage ?: "Barcode lookup failed.")
                }
            )
        }
    }

    fun resetBarcodeState() {
        _barcodeState.value = BarcodeState.Idle
    }

    // Groceries
    fun toggleGrocery(item: GroceryItemEntity) {
        viewModelScope.launch { repository.toggleGrocery(item) }
    }

    fun addGrocery(name: String, qty: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addGrocery(name, qty)
            _toastEvent.tryEmit("Grocery item added")
        }
    }

    fun deleteGrocery(item: GroceryItemEntity) {
        viewModelScope.launch { repository.deleteGrocery(item) }
    }

    fun resetGroceries() {
        viewModelScope.launch {
            repository.resetGroceries()
            _toastEvent.tryEmit("Grocery checklist reset")
        }
    }

    // ---- Planner & Cardio ----
    fun addScheduledActivity(
        dateIso: String,
        title: String,
        type: ActivityType,
        durationMinutes: Int,
        distanceMiles: Double?,
        notes: String
    ) {
        val currentWeight = weightLogs.value.lastOrNull()?.weightLbs ?: profile.value.startWeightLbs
        val kcal = FitnessCalculations.estimateCaloriesBurned(currentWeight, durationMinutes, type.defaultMet)
        viewModelScope.launch {
            repository.addActivity(
                ScheduledActivityEntity(
                    dateIso = dateIso,
                    title = title.trim().ifBlank { type.label },
                    type = type.name,
                    durationMinutes = durationMinutes.coerceAtLeast(0),
                    distanceMiles = distanceMiles?.takeIf { it > 0.0 },
                    metValue = type.defaultMet,
                    estimatedCaloriesBurned = kcal,
                    notes = notes.trim(),
                    isCompleted = false
                )
            )
            _toastEvent.tryEmit("Scheduled ${title.ifBlank { type.label }}")
        }
    }

    fun toggleActivityCompleted(activity: ScheduledActivityEntity) {
        viewModelScope.launch { repository.toggleActivityCompleted(activity) }
    }

    fun deleteActivity(activity: ScheduledActivityEntity) {
        viewModelScope.launch {
            repository.deleteActivity(activity)
            _toastEvent.tryEmit("Activity removed")
        }
    }

    // ---- Gemini AI Fitness Coach ----
    fun buildCoachContextSummary(): String {
        val p = profile.value
        val latestW = weightLogs.value.lastOrNull()?.weightLbs ?: p.startWeightLbs
        val comp = FitnessCalculations.calculateBodyComposition(p, latestW)
        val macros = summarizeMacros(todayFoodLogs.value)
        val wk = FitnessCalculations.weekFor(p.activeWeek)
        val completedSetsToday = allSetLogs.value.count { it.dateIso == _todayIso.value && it.isCompleted }
        val cardioBurnToday = activities.value
            .filter { it.dateIso == _todayIso.value && it.isCompleted }
            .sumOf { it.estimatedCaloriesBurned }
        val scaleRule = FitnessCalculations.evaluateScaleRule(p.goalMode, weightLogs.value)

        return """
            Mode: ${p.goalMode.name} (Start: ${p.startWeightLbs} lbs -> Goal: ${p.goalWeightLbs} lbs)
            Current Weight: %.1f lbs | Height: ${FitnessCalculations.formatHeightFeetInches(p.heightInches)} | BMI: %.1f | Est. Body Fat: %.1f%%
            TDEE: ${comp.tdee} kcal | Target: ${p.calorieTarget} kcal (${FitnessCalculations.signedInt(comp.dailyDelta)}/day)
            Today's Intake: ${macros.calories.toInt()} kcal | P: ${macros.proteinG.toInt()}/${p.proteinTargetG}g | C: ${macros.carbsG.toInt()}/${p.carbsTargetG}g | F: ${macros.fatG.toInt()}/${p.fatTargetG}g
            Today's Key Micros: Fiber ${macros.fiberG.toInt()}g, Sodium ${macros.sodiumMg.toInt()}mg, Potassium ${macros.potassiumMg.toInt()}mg, Calcium ${macros.calciumMg.toInt()}mg, Vit D ${"%.1f".format(macros.vitaminDMcg)}mcg, Iron ${"%.1f".format(macros.ironMg)}mg
            Workout Program: Week ${p.activeWeek} (${wk.shortSpec}) Session ${p.activeSession} | Sets logged today: $completedSetsToday
            Cardio/Activity Burn Today: $cardioBurnToday kcal
            Scale Trend Note: $scaleRule
        """.trimIndent().format(latestW, comp.bmi, comp.bodyFatPct)
    }

    fun sendCoachMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank() || _coachState.value is CoachUiState.Loading || _coachState.value is CoachUiState.Streaming) {
            return
        }
        val historySnapshot = coachMessages.value
        val contextSummary = buildCoachContextSummary()

        viewModelScope.launch {
            _coachState.value = CoachUiState.Loading
            repository.insertCoachMessage(
                CoachMessageEntity(
                    role = ChatRole.USER.name,
                    text = clean,
                    contextSnapshot = contextSummary
                )
            )
            try {
                val reply = coachService.streamReply(
                    historyMessages = historySnapshot,
                    userMessage = clean,
                    contextSummary = contextSummary,
                    onChunk = { accumulated ->
                        _coachState.value = CoachUiState.Streaming(accumulated)
                    }
                )
                if (reply.isNotBlank()) {
                    repository.insertCoachMessage(
                        CoachMessageEntity(
                            role = ChatRole.MODEL.name,
                            text = reply,
                            contextSnapshot = ""
                        )
                    )
                    _coachState.value = CoachUiState.Idle
                } else {
                    _coachState.value = CoachUiState.Error("Coach returned an empty reply. Try asking again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("GeminiCoach", "Coach timed out", e)
                _coachState.value = CoachUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GeminiCoach", "Coach call failed", e)
                _coachState.value = CoachUiState.Error(e.localizedMessage ?: "Unable to reach AI Coach right now.")
            }
        }
    }

    fun clearCoachHistory() {
        viewModelScope.launch {
            repository.clearCoachMessages()
            _coachState.value = CoachUiState.Idle
            _toastEvent.tryEmit("Chat cleared")
        }
    }

    // ---- Cloud Backup & Sync ----
    fun backupToCloud() {
        viewModelScope.launch {
            _syncState.value = SyncState.Working
            val bundle = repository.exportBackupBundle()
            val result = cloudSync.uploadBackup(bundle)
            result.fold(
                onSuccess = { summary ->
                    repository.markSyncedNow()
                    _syncState.value = SyncState.Success("Cloud backup complete", summary)
                    _toastEvent.tryEmit("Backed up to Firestore")
                },
                onFailure = { e ->
                    _syncState.value = SyncState.Error(e.localizedMessage ?: "Backup failed.")
                }
            )
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _syncState.value = SyncState.Working
            val result = cloudSync.downloadBackup()
            result.fold(
                onSuccess = { bundle ->
                    if (bundle == null) {
                        _syncState.value = SyncState.Error("No cloud backup found for this account yet.")
                    } else {
                        repository.importBackupBundle(bundle)
                        _syncState.value = SyncState.Success("Restored data from cloud")
                        _toastEvent.tryEmit("Backup restored")
                    }
                },
                onFailure = { e ->
                    _syncState.value = SyncState.Error(e.localizedMessage ?: "Restore failed.")
                }
            )
        }
    }

    fun resetSyncState() {
        _syncState.value = SyncState.Idle
    }

    fun emitToast(message: String) {
        _toastEvent.tryEmit(message)
    }
}
