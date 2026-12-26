package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.FoodLogEntryEntity
import com.example.data.local.GroceryItemEntity
import com.example.data.local.ScheduledActivityEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutSetLogEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class CloudBackupSummary(
    val userId: String = "",
    val mode: String = "BULK",
    val displayName: String = "Athlete",
    val weightCount: Long = 0L,
    val workoutSetCount: Long = 0L,
    val foodLogCount: Long = 0L,
    val groceryCount: Long = 0L,
    val activityCount: Long = 0L,
    val snapshotVersion: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BackupBundle(
    val profile: UserProfileEntity,
    val weights: List<WeightLogEntity>,
    val sets: List<WorkoutSetLogEntity>,
    val foodLogs: List<FoodLogEntryEntity>,
    val groceries: List<GroceryItemEntity>,
    val activities: List<ScheduledActivityEntity>
)

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before using cloud backup.")

    suspend fun uploadBackup(bundle: BackupBundle): Result<CloudBackupSummary> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDocRef = db.collection("users").document(uid)
            docPath = userDocRef.path

            val existing = userDocRef.get().await()
            val profilePayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to bundle.profile.displayName.take(60),
                "mode" to bundle.profile.mode,
                "weightCount" to bundle.weights.size.toLong(),
                "workoutSetCount" to bundle.sets.size.toLong(),
                "foodLogCount" to bundle.foodLogs.size.toLong(),
                "groceryCount" to bundle.groceries.size.toLong(),
                "activityCount" to bundle.activities.size.toLong(),
                "snapshotVersion" to 1L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                profilePayload["createdAt"] = FieldValue.serverTimestamp()
                userDocRef.set(profilePayload).await()
            } else {
                profilePayload.remove("userId")
                userDocRef.update(profilePayload).await()
            }

            // Store structured backup documents in user-scoped subcollections (bounded sizes)
            val weightsCol = userDocRef.collection("backups").document("weights")
            val wPayload = buildBackupDoc(uid, "weights", serializeWeights(bundle.weights.takeLast(365)))
            writeBackupDoc(weightsCol, wPayload)

            val setsCol = userDocRef.collection("backups").document("sets")
            val sPayload = buildBackupDoc(uid, "sets", serializeSets(bundle.sets.take(400)))
            writeBackupDoc(setsCol, sPayload)

            val nutritionCol = userDocRef.collection("backups").document("nutrition")
            val nPayload = buildBackupDoc(uid, "nutrition", serializeFoodLogs(bundle.foodLogs.take(250)))
            writeBackupDoc(nutritionCol, nPayload)

            val plannerCol = userDocRef.collection("backups").document("planner")
            val pPayload = buildBackupDoc(
                uid,
                "planner",
                serializePlannerAndGroceries(bundle.profile, bundle.groceries.take(150), bundle.activities.take(200))
            )
            writeBackupDoc(plannerCol, pPayload)

            val refreshed = userDocRef.get().await()
                .toObject(CloudBackupSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: CloudBackupSummary(
                    userId = uid,
                    mode = bundle.profile.mode,
                    displayName = bundle.profile.displayName,
                    weightCount = bundle.weights.size.toLong(),
                    workoutSetCount = bundle.sets.size.toLong(),
                    foodLogCount = bundle.foodLogs.size.toLong(),
                    groceryCount = bundle.groceries.size.toLong(),
                    activityCount = bundle.activities.size.toLong()
                )
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun writeBackupDoc(
        docRef: com.google.firebase.firestore.DocumentReference,
        payload: MutableMap<String, Any>
    ) {
        val snap = docRef.get().await()
        if (!snap.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
        } else {
            payload.remove("userId")
            payload.remove("bucket")
            docRef.update(payload).await()
        }
    }

    private fun buildBackupDoc(uid: String, bucket: String, dataMap: Map<String, Any>): MutableMap<String, Any> =
        mutableMapOf(
            "userId" to uid,
            "bucket" to bucket,
            "recordsJson" to JSONObject(dataMap).toString(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    suspend fun downloadBackup(): Result<BackupBundle?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDocRef = db.collection("users").document(uid)
            docPath = userDocRef.path

            val backups = userDocRef.collection("backups").get().await()
            if (backups.isEmpty) return Result.success(null)

            val byId = backups.documents.associateBy { it.id }
            val plannerJson = byId["planner"]?.getString("recordsJson")?.let { JSONObject(it) }
                ?: return Result.success(null)

            val profile = deserializeProfile(plannerJson.getJSONObject("profile"))
            val groceries = deserializeGroceries(plannerJson.optJSONArray("groceries") ?: JSONArray())
            val activities = deserializeActivities(plannerJson.optJSONArray("activities") ?: JSONArray())

            val weightsJson = byId["weights"]?.getString("recordsJson")?.let { JSONObject(it) }
            val weights = weightsJson?.optJSONArray("items")?.let { deserializeWeights(it) } ?: emptyList()

            val setsJson = byId["sets"]?.getString("recordsJson")?.let { JSONObject(it) }
            val sets = setsJson?.optJSONArray("items")?.let { deserializeSets(it) } ?: emptyList()

            val nutJson = byId["nutrition"]?.getString("recordsJson")?.let { JSONObject(it) }
            val foodLogs = nutJson?.optJSONArray("items")?.let { deserializeFoodLogs(it) } ?: emptyList()

            Result.success(
                BackupBundle(
                    profile = profile,
                    weights = weights,
                    sets = sets,
                    foodLogs = foodLogs,
                    groceries = groceries,
                    activities = activities
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchSummary(): Result<CloudBackupSummary?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) return Result.success(null)
            Result.success(
                snap.toObject(CloudBackupSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    private fun serializeWeights(list: List<WeightLogEntity>): Map<String, Any> = mapOf(
        "items" to JSONArray(list.map {
            JSONObject().apply {
                put("dateIso", it.dateIso)
                put("weightLbs", it.weightLbs)
                if (it.bodyFatPct != null) put("bodyFatPct", it.bodyFatPct)
                put("note", it.note)
                put("createdAtMs", it.createdAtMs)
            }
        })
    )

    private fun deserializeWeights(arr: JSONArray): List<WeightLogEntity> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WeightLogEntity(
                dateIso = o.optString("dateIso"),
                weightLbs = o.optDouble("weightLbs", 115.0),
                bodyFatPct = if (o.has("bodyFatPct") && !o.isNull("bodyFatPct")) o.optDouble("bodyFatPct") else null,
                note = o.optString("note"),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
            )
        }

    private fun serializeSets(list: List<WorkoutSetLogEntity>): Map<String, Any> = mapOf(
        "items" to JSONArray(list.map {
            JSONObject().apply {
                put("dateIso", it.dateIso)
                put("weekNumber", it.weekNumber)
                put("sessionTag", it.sessionTag)
                put("exerciseId", it.exerciseId)
                put("setIndex", it.setIndex)
                put("targetReps", it.targetReps)
                put("completedReps", it.completedReps)
                put("weightLbs", it.weightLbs)
                put("rpe", it.rpe)
                put("holdSeconds", it.holdSeconds)
                put("isCompleted", it.isCompleted)
                put("completedAtMs", it.completedAtMs)
            }
        })
    )

    private fun deserializeSets(arr: JSONArray): List<WorkoutSetLogEntity> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WorkoutSetLogEntity(
                dateIso = o.optString("dateIso"),
                weekNumber = o.optInt("weekNumber", 1),
                sessionTag = o.optString("sessionTag", "A"),
                exerciseId = o.optString("exerciseId"),
                setIndex = o.optInt("setIndex", 1),
                targetReps = o.optString("targetReps", "8–10 reps"),
                completedReps = o.optInt("completedReps", 10),
                weightLbs = o.optDouble("weightLbs", 0.0),
                rpe = o.optDouble("rpe", 8.0),
                holdSeconds = o.optInt("holdSeconds", 0),
                isCompleted = o.optBoolean("isCompleted", true),
                completedAtMs = o.optLong("completedAtMs", System.currentTimeMillis())
            )
        }

    private fun serializeFoodLogs(list: List<FoodLogEntryEntity>): Map<String, Any> = mapOf(
        "items" to JSONArray(list.map {
            JSONObject().apply {
                put("dateIso", it.dateIso)
                put("mealSlot", it.mealSlot)
                if (it.templateKey != null) put("templateKey", it.templateKey)
                put("name", it.name)
                put("description", it.description)
                put("servings", it.servings)
                put("calories", it.calories)
                put("proteinG", it.proteinG)
                put("carbsG", it.carbsG)
                put("fatG", it.fatG)
                put("fiberG", it.fiberG)
                put("sugarG", it.sugarG)
                put("sodiumMg", it.sodiumMg)
                put("calciumMg", it.calciumMg)
                put("ironMg", it.ironMg)
                put("vitaminCMg", it.vitaminCMg)
                put("vitaminDMcg", it.vitaminDMcg)
                put("potassiumMg", it.potassiumMg)
                put("magnesiumMg", it.magnesiumMg)
                put("isCompleted", it.isCompleted)
                put("loggedAtMs", it.loggedAtMs)
            }
        })
    )

    private fun deserializeFoodLogs(arr: JSONArray): List<FoodLogEntryEntity> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            FoodLogEntryEntity(
                dateIso = o.optString("dateIso"),
                mealSlot = o.optString("mealSlot", "SNACK"),
                templateKey = if (o.has("templateKey") && !o.isNull("templateKey")) o.optString("templateKey") else null,
                name = o.optString("name"),
                description = o.optString("description"),
                servings = o.optDouble("servings", 1.0),
                calories = o.optDouble("calories", 0.0),
                proteinG = o.optDouble("proteinG", 0.0),
                carbsG = o.optDouble("carbsG", 0.0),
                fatG = o.optDouble("fatG", 0.0),
                fiberG = o.optDouble("fiberG", 0.0),
                sugarG = o.optDouble("sugarG", 0.0),
                sodiumMg = o.optDouble("sodiumMg", 0.0),
                calciumMg = o.optDouble("calciumMg", 0.0),
                ironMg = o.optDouble("ironMg", 0.0),
                vitaminCMg = o.optDouble("vitaminCMg", 0.0),
                vitaminDMcg = o.optDouble("vitaminDMcg", 0.0),
                potassiumMg = o.optDouble("potassiumMg", 0.0),
                magnesiumMg = o.optDouble("magnesiumMg", 0.0),
                isCompleted = o.optBoolean("isCompleted", true),
                loggedAtMs = o.optLong("loggedAtMs", System.currentTimeMillis())
            )
        }

    private fun serializePlannerAndGroceries(
        profile: UserProfileEntity,
        groceries: List<GroceryItemEntity>,
        activities: List<ScheduledActivityEntity>
    ): Map<String, Any> = mapOf(
        "profile" to JSONObject().apply {
            put("displayName", profile.displayName)
            put("mode", profile.mode)
            put("heightInches", profile.heightInches)
            put("age", profile.age)
            put("isMale", profile.isMale)
            put("activityMultiplier", profile.activityMultiplier)
            put("bulkStartWeightLbs", profile.bulkStartWeightLbs)
            put("bulkGoalWeightLbs", profile.bulkGoalWeightLbs)
            put("bulkCaloriesTarget", profile.bulkCaloriesTarget)
            put("bulkProteinTargetG", profile.bulkProteinTargetG)
            put("bulkCarbsTargetG", profile.bulkCarbsTargetG)
            put("bulkFatTargetG", profile.bulkFatTargetG)
            put("cutStartWeightLbs", profile.cutStartWeightLbs)
            put("cutGoalWeightLbs", profile.cutGoalWeightLbs)
            put("cutCaloriesTarget", profile.cutCaloriesTarget)
            put("cutProteinTargetG", profile.cutProteinTargetG)
            put("cutCarbsTargetG", profile.cutCarbsTargetG)
            put("cutFatTargetG", profile.cutFatTargetG)
            put("neckInches", profile.neckInches)
            put("waistInches", profile.waistInches)
            put("hipInches", profile.hipInches)
            put("activeWeek", profile.activeWeek)
            put("activeSession", profile.activeSession)
        },
        "groceries" to JSONArray(groceries.map {
            JSONObject().apply {
                put("aisle", it.aisle)
                put("name", it.name)
                put("quantity", it.quantity)
                put("isChecked", it.isChecked)
                put("isCustom", it.isCustom)
                put("sortOrder", it.sortOrder)
            }
        }),
        "activities" to JSONArray(activities.map {
            JSONObject().apply {
                put("dateIso", it.dateIso)
                put("title", it.title)
                put("type", it.type)
                put("durationMinutes", it.durationMinutes)
                if (it.distanceMiles != null) put("distanceMiles", it.distanceMiles)
                put("metValue", it.metValue)
                put("estimatedCaloriesBurned", it.estimatedCaloriesBurned)
                put("notes", it.notes)
                put("isCompleted", it.isCompleted)
            }
        })
    )

    private fun deserializeProfile(o: JSONObject): UserProfileEntity = UserProfileEntity(
        id = 1,
        displayName = o.optString("displayName", "Athlete"),
        mode = o.optString("mode", "BULK"),
        heightInches = o.optDouble("heightInches", 69.0),
        age = o.optInt("age", 24),
        isMale = o.optBoolean("isMale", true),
        activityMultiplier = o.optDouble("activityMultiplier", 1.55),
        bulkStartWeightLbs = o.optDouble("bulkStartWeightLbs", 115.0),
        bulkGoalWeightLbs = o.optDouble("bulkGoalWeightLbs", 155.0),
        bulkCaloriesTarget = o.optInt("bulkCaloriesTarget", 2500),
        bulkProteinTargetG = o.optInt("bulkProteinTargetG", 128),
        bulkCarbsTargetG = o.optInt("bulkCarbsTargetG", 320),
        bulkFatTargetG = o.optInt("bulkFatTargetG", 80),
        cutStartWeightLbs = o.optDouble("cutStartWeightLbs", 155.0),
        cutGoalWeightLbs = o.optDouble("cutGoalWeightLbs", 142.0),
        cutCaloriesTarget = o.optInt("cutCaloriesTarget", 1950),
        cutProteinTargetG = o.optInt("cutProteinTargetG", 150),
        cutCarbsTargetG = o.optInt("cutCarbsTargetG", 175),
        cutFatTargetG = o.optInt("cutFatTargetG", 62),
        neckInches = o.optDouble("neckInches", 14.5),
        waistInches = o.optDouble("waistInches", 28.5),
        hipInches = o.optDouble("hipInches", 35.0),
        activeWeek = o.optInt("activeWeek", 1),
        activeSession = o.optString("activeSession", "A"),
        lastSyncedAtMs = System.currentTimeMillis(),
        updatedAtMs = System.currentTimeMillis()
    )

    private fun deserializeGroceries(arr: JSONArray): List<GroceryItemEntity> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            GroceryItemEntity(
                aisle = o.optString("aisle", "Custom Items"),
                name = o.optString("name"),
                quantity = o.optString("quantity"),
                isChecked = o.optBoolean("isChecked", false),
                isCustom = o.optBoolean("isCustom", false),
                sortOrder = o.optInt("sortOrder", i)
            )
        }

    private fun deserializeActivities(arr: JSONArray): List<ScheduledActivityEntity> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ScheduledActivityEntity(
                dateIso = o.optString("dateIso"),
                title = o.optString("title"),
                type = o.optString("type", "FLOOR_A"),
                durationMinutes = o.optInt("durationMinutes", 40),
                distanceMiles = if (o.has("distanceMiles") && !o.isNull("distanceMiles")) o.optDouble("distanceMiles") else null,
                metValue = o.optDouble("metValue", 5.0),
                estimatedCaloriesBurned = o.optInt("estimatedCaloriesBurned", 0),
                notes = o.optString("notes"),
                isCompleted = o.optBoolean("isCompleted", false)
            )
        }
}
