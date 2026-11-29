package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.AiFoodCorrection
import com.example.data.model.MealItem
import com.example.data.model.NotificationSettings
import com.example.data.model.Recipe
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WorkoutLog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

private const val TAG = "NutritionRepository"

class NutritionRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun currentUidFlow(): Flow<String> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid ?: "unauthenticated")
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.uid ?: "unauthenticated")
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Användaren måste vara inloggad.")
    }

    private fun toFriendlyFirestoreException(e: Exception, actionDescription: String): Exception {
        if (e is IllegalArgumentException || e is IllegalStateException) {
            return e
        }
        val firestoreEx = e as? FirebaseFirestoreException
            ?: (e.cause as? FirebaseFirestoreException)
        if (firestoreEx != null) {
            return when (firestoreEx.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.ABORTED ->
                    IllegalStateException("Nätverksfel vid $actionDescription. Kontrollera internetanslutningen och försök igen.", e)
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    IllegalStateException("Tidsgränsen överskreds vid $actionDescription. Försök igen om en stund.", e)
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    IllegalStateException("Behörighet nekades vid $actionDescription. Kontrollera uppgifterna och din inloggning.", e)
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    IllegalStateException("Din inloggning har gått ut. Logga in igen innan du fortsätter.", e)
                FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                    IllegalArgumentException("Ogiltiga värden vid $actionDescription. Kontrollera fälten och försök igen.", e)
                else ->
                    IllegalStateException("Kunde inte slutföra $actionDescription (${firestoreEx.code.name}). Försök igen.", e)
            }
        }
        return IllegalStateException(
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?.let { "Kunde inte slutföra $actionDescription: $it" }
                ?: "Ett oväntat fel uppstod vid $actionDescription.",
            e
        )
    }

    // --- User Profile ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeUserProfile(): Flow<UserProfile?> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java)?.copy(id = snapshot.id)
                } else {
                    null
                }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing user profile", e)
        throw e
    }

    suspend fun getUserProfile(): Result<UserProfile?> {
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(null)
            val doc = db.collection("users").document(uid).get().await()
            val profile = if (doc.exists()) doc.toObject(UserProfile::class.java)?.copy(id = doc.id) else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching user profile", e)
            Result.failure(toFriendlyFirestoreException(e, "hämtning av profil"))
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(profile.age in 10..120) { "Ålder måste vara mellan 10 och 120 år." }
            require(profile.heightCm in 50..260) { "Längd måste vara mellan 50 och 260 cm." }
            require(profile.weightKg in 20.0..350.0) { "Vikt måste vara mellan 20 och 350 kg." }
            require(profile.targetCalories in 500..10000) { "Kalorimål måste vara mellan 500 och 10 000 kcal." }
            val safeSex = profile.sex.trim().lowercase().let {
                if (it in setOf("male", "female", "unspecified")) it else "unspecified"
            }
            val safeGoalType = if (profile.age < 18 && profile.goalType == "lose_weight") {
                "eat_healthier"
            } else {
                profile.goalType
            }
            val normalizedProfile = profile.copy(sex = safeSex, goalType = safeGoalType)

            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val payload = normalizedProfile.toMap().toMutableMap()
            payload["userId"] = uid
            if (!snapshot.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            } else {
                val existingCreatedAt = snapshot.getTimestamp("createdAt")
                if (existingCreatedAt != null) {
                    payload["createdAt"] = existingCreatedAt
                }
            }
            payload["updatedAt"] = FieldValue.serverTimestamp()

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error saving user profile", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av profil"))
        }
    }

    suspend fun updateTargetWeight(targetWeightKg: Double?): Result<Unit> {
        return try {
            if (targetWeightKg != null && (targetWeightKg < 20.0 || targetWeightKg > 350.0)) {
                return Result.failure(IllegalArgumentException("Målvikt måste vara mellan 20 och 350 kg."))
            }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val authUser = auth.currentUser
                val defaultProfile = UserProfile(
                    userId = uid,
                    email = authUser?.email ?: "",
                    displayName = authUser?.displayName ?: "Användare",
                    targetWeightKg = targetWeightKg
                )
                return saveUserProfile(defaultProfile)
            }
            val updates = mapOf<String, Any>(
                "targetWeightKg" to (targetWeightKg ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error updating target weight", e)
            Result.failure(toFriendlyFirestoreException(e, "uppdatering av målvikt"))
        }
    }

    suspend fun updateAddBurnedCaloriesToGoal(enabled: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val authUser = auth.currentUser
                val defaultProfile = UserProfile(
                    userId = uid,
                    email = authUser?.email ?: "",
                    displayName = authUser?.displayName ?: "Användare",
                    addBurnedCaloriesToGoal = enabled
                )
                return saveUserProfile(defaultProfile)
            }
            docRef.update(
                mapOf(
                    "addBurnedCaloriesToGoal" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error updating addBurnedCaloriesToGoal", e)
            Result.failure(toFriendlyFirestoreException(e, "uppdatering av kalorijustering"))
        }
    }

    // --- Meals ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMealsForDate(date: String): Flow<List<MealItem>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("meals")
            .whereEqualTo("date", date)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(MealItem::class.java)?.copy(id = doc.id, mealId = doc.id)
                }.sortedByDescending { it.createdAt?.toDate() }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing meals for date $date", e)
        throw e
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAllMeals(): Flow<List<MealItem>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("meals")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(MealItem::class.java)?.copy(id = doc.id, mealId = doc.id)
                }.sortedByDescending { it.date }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing all meals", e)
        throw e
    }

    suspend fun addMeal(meal: MealItem): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanName = meal.name.trim()
            require(cleanName.isNotBlank()) { "Måltidens namn får inte vara tomt." }
            require(meal.calories in 0..10000) { "Kalorier måste vara mellan 0 och 10 000 kcal." }
            val mealId = if (meal.mealId.isNotBlank()) meal.mealId else "meal_${UUID.randomUUID()}"
            val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
            val payload = meal.copy(name = cleanName.take(200)).toMap().toMutableMap()
            payload["mealId"] = mealId
            payload["userId"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
            payload["updatedAt"] = FieldValue.serverTimestamp()

            docRef.set(payload).await()
            Result.success(mealId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error adding meal", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av måltid"))
        }
    }

    suspend fun updateMeal(meal: MealItem): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanName = meal.name.trim()
            require(cleanName.isNotBlank()) { "Måltidens namn får inte vara tomt." }
            val mealId = meal.id.ifBlank { meal.mealId }
            require(mealId.isNotBlank()) { "Måltids-ID saknas" }
            val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
            val updates = mapOf<String, Any?>(
                "mealId" to mealId,
                "date" to meal.date,
                "mealType" to meal.mealType,
                "name" to cleanName.take(200),
                "calories" to meal.calories.coerceIn(0, 10000),
                "protein" to meal.protein.coerceAtLeast(0.0),
                "carbs" to meal.carbs.coerceAtLeast(0.0),
                "fat" to meal.fat.coerceAtLeast(0.0),
                "fiber" to meal.fiber.coerceAtLeast(0.0),
                "sugar" to meal.sugar.coerceAtLeast(0.0),
                "salt" to meal.salt.coerceAtLeast(0.0),
                "itemsJson" to meal.itemsJson,
                "aiAnalyzed" to meal.aiAnalyzed,
                "imageUrl" to meal.imageUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error updating meal", e)
            Result.failure(toFriendlyFirestoreException(e, "uppdatering av måltid"))
        }
    }

    suspend fun deleteMeal(mealId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("meals").document(mealId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting meal $mealId", e)
            Result.failure(toFriendlyFirestoreException(e, "radering av måltid"))
        }
    }

    // --- Water Logs ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWaterLogsForDate(date: String): Flow<List<WaterLog>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("water_logs")
            .whereEqualTo("date", date)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(WaterLog::class.java)?.copy(id = doc.id, logId = doc.id)
                }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing water logs", e)
        throw e
    }

    suspend fun logWater(amountMl: Int, date: String): Result<Unit> {
        return try {
            require(amountMl in 1..5000) { "Vattenmängd måste vara mellan 1 och 5000 ml." }
            val uid = requireUserId()
            val logId = "water_${UUID.randomUUID()}"
            val docRef = db.collection("users").document(uid).collection("water_logs").document(logId)
            val payload = mapOf(
                "logId" to logId,
                "userId" to uid,
                "date" to date,
                "amountMl" to amountMl,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error logging water", e)
            Result.failure(toFriendlyFirestoreException(e, "registrering av vatten"))
        }
    }

    suspend fun deleteWaterLog(logId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("water_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting water log $logId", e)
            Result.failure(toFriendlyFirestoreException(e, "radering av vattenlogg"))
        }
    }

    suspend fun reduceWater(amountToRemoveMl: Int, date: String): Result<Int> {
        if (amountToRemoveMl <= 0) return Result.success(0)
        return try {
            val uid = requireUserId()
            val snapshot = db.collection("users").document(uid).collection("water_logs")
                .whereEqualTo("date", date)
                .get()
                .await()

            val sortedDocs = snapshot.documents
                .mapNotNull { doc ->
                    val log = doc.toObject(WaterLog::class.java) ?: return@mapNotNull null
                    doc to log
                }
                .sortedByDescending { (_, log) -> log.createdAt?.toDate()?.time ?: 0L }

            var remaining = amountToRemoveMl
            var removedTotal = 0

            for ((doc, log) in sortedDocs) {
                if (remaining <= 0) break
                val loggedAmount = log.amountMl
                if (loggedAmount <= 0) {
                    doc.reference.delete().await()
                    continue
                }
                if (loggedAmount <= remaining) {
                    doc.reference.delete().await()
                    remaining -= loggedAmount
                    removedTotal += loggedAmount
                } else {
                    val newAmount = loggedAmount - remaining
                    doc.reference.update("amountMl", newAmount).await()
                    removedTotal += remaining
                    remaining = 0
                }
            }
            Result.success(removedTotal)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error reducing water", e)
            Result.failure(toFriendlyFirestoreException(e, "återkallning av vatten"))
        }
    }

    // --- Weight Logs ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWeightLogs(): Flow<List<com.example.data.model.WeightLog>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("weight_logs")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(com.example.data.model.WeightLog::class.java)?.copy(id = doc.id, logId = doc.id)
                }.sortedBy { it.date }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing weight logs", e)
        throw e
    }

    suspend fun logWeight(weightKg: Double, date: String, note: String = ""): Result<String> {
        return try {
            require(weightKg in 20.0..350.0) { "Vikten måste vara mellan 20 och 350 kg." }
            val uid = requireUserId()
            // Check if there is already a log for this date to update or insert
            val existing = db.collection("users").document(uid).collection("weight_logs")
                .whereEqualTo("date", date)
                .get()
                .await()

            val logId = if (!existing.isEmpty) {
                existing.documents.first().id
            } else {
                "weight_${UUID.randomUUID()}"
            }

            val docRef = db.collection("users").document(uid).collection("weight_logs").document(logId)
            val payload = mutableMapOf<String, Any?>(
                "logId" to logId,
                "userId" to uid,
                "date" to date,
                "weightKg" to weightKg,
                "note" to note.take(200)
            )
            if (existing.isEmpty) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            } else {
                val existingCreatedAt = existing.documents.first().getTimestamp("createdAt")
                payload["createdAt"] = existingCreatedAt ?: FieldValue.serverTimestamp()
            }

            docRef.set(payload).await()

            // Also update current weightKg in UserProfile
            try {
                db.collection("users").document(uid).update(
                    mapOf(
                        "weightKg" to weightKg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: Exception) {
                Log.w(TAG, "Could not update profile weightKg", e)
            }

            Result.success(logId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error logging weight", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av vikt"))
        }
    }

    suspend fun deleteWeightLog(logId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("weight_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting weight log $logId", e)
            Result.failure(toFriendlyFirestoreException(e, "radering av viktlogg"))
        }
    }

    // --- Workout Logs ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWorkoutLogsForDate(date: String): Flow<List<WorkoutLog>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("workout_logs")
            .whereEqualTo("date", date)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(WorkoutLog::class.java)?.copy(id = doc.id, logId = doc.id)
                }.sortedByDescending { it.createdAt?.toDate() }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing workout logs for date $date", e)
        throw e
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAllWorkoutLogs(): Flow<List<WorkoutLog>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("workout_logs")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(WorkoutLog::class.java)?.copy(id = doc.id, logId = doc.id)
                }.sortedByDescending { it.date }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing all workout logs", e)
        throw e
    }

    suspend fun addWorkoutLog(workout: WorkoutLog): Result<String> {
        return try {
            val uid = requireUserId()
            require(workout.title.isNotBlank()) { "Träningsnamn får inte vara tomt." }
            require(workout.durationMinutes in 1..600) { "Varaktighet måste vara mellan 1 och 600 minuter." }
            require(workout.caloriesBurned in 0..10000) { "Förbrukade kalorier måste vara mellan 0 och 10 000 kcal." }
            val logId = if (workout.logId.isNotBlank()) workout.logId else "workout_${UUID.randomUUID()}"
            val docRef = db.collection("users").document(uid).collection("workout_logs").document(logId)
            val payload = workout.toMap().toMutableMap()
            payload["logId"] = logId
            payload["userId"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()

            docRef.set(payload).await()
            Result.success(logId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error adding workout log", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av träningspass"))
        }
    }

    suspend fun deleteWorkoutLog(logId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("workout_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting workout log $logId", e)
            Result.failure(toFriendlyFirestoreException(e, "radering av träningspass"))
        }
    }

    // --- Recipes ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeRecipes(): Flow<List<Recipe>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("recipes")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Recipe::class.java)?.copy(id = doc.id, recipeId = doc.id)
                }.sortedByDescending { it.updatedAt?.toDate() ?: it.createdAt?.toDate() }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing recipes", e)
        throw e
    }

    suspend fun saveRecipe(recipe: Recipe): Result<String> {
        return try {
            val uid = requireUserId()
            require(recipe.name.isNotBlank()) { "Receptets namn får inte vara tomt." }
            val recipeId = if (recipe.recipeId.isNotBlank()) recipe.recipeId else "recipe_${UUID.randomUUID()}"
            val docRef = db.collection("users").document(uid).collection("recipes").document(recipeId)
            val snapshot = docRef.get().await()
            val payload = recipe.toMap().toMutableMap()
            payload["recipeId"] = recipeId
            payload["userId"] = uid
            if (!snapshot.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            } else {
                payload["createdAt"] = snapshot.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
            }
            payload["updatedAt"] = FieldValue.serverTimestamp()

            docRef.set(payload).await()
            Result.success(recipeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error saving recipe", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av recept"))
        }
    }

    suspend fun deleteRecipe(recipeId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("recipes").document(recipeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting recipe $recipeId", e)
            Result.failure(toFriendlyFirestoreException(e, "radering av recept"))
        }
    }

    suspend fun addMealsBatch(meals: List<MealItem>): Result<Int> {
        return try {
            val uid = requireUserId()
            if (meals.isEmpty()) return Result.success(0)
            val batch = db.batch()
            meals.forEach { meal ->
                val cleanName = meal.name.trim()
                require(cleanName.isNotBlank()) { "Alla måltider måste ha ett namn." }
                val mealId = if (meal.mealId.isNotBlank()) meal.mealId else "meal_${UUID.randomUUID()}"
                val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
                val payload = meal.copy(name = cleanName.take(200)).toMap().toMutableMap()
                payload["mealId"] = mealId
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(meals.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error adding batch meals", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av måltidsschema"))
        }
    }

    // --- AI Corrections & Personal Learning Memory ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAiCorrections(): Flow<List<AiFoodCorrection>> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid).collection("ai_corrections")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(AiFoodCorrection::class.java)?.copy(id = doc.id, correctionId = doc.id)
                }.sortedByDescending { it.createdAt?.toDate() }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing AI corrections", e)
        throw e
    }

    suspend fun saveAiCorrection(correction: AiFoodCorrection): Result<String> {
        return try {
            val uid = requireUserId()
            val correctionId = if (correction.correctionId.isNotBlank()) {
                correction.correctionId
            } else {
                "corr_${UUID.randomUUID()}"
            }
            val docRef = db.collection("users").document(uid).collection("ai_corrections").document(correctionId)
            val payload = correction.toMap().toMutableMap()
            payload["correctionId"] = correctionId
            payload["userId"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
            Result.success(correctionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error saving AI correction", e)
            Result.failure(e)
        }
    }

    suspend fun deleteAiCorrection(correctionId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("ai_corrections").document(correctionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting AI correction $correctionId", e)
            Result.failure(e)
        }
    }

    // --- FCM & Notification Preferences ---

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeNotificationSettings(): Flow<NotificationSettings?> = currentUidFlow().flatMapLatest { uid ->
        db.collection("users").document(uid)
            .collection("notification_settings").document("preferences")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        NotificationSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = snapshot.id)
                } else {
                    null
                }
            }
    }.catch { e ->
        Log.e(TAG, "Error observing notification settings", e)
        throw e
    }

    suspend fun getNotificationSettings(): Result<NotificationSettings?> {
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(null)
            val doc = db.collection("users").document(uid)
                .collection("notification_settings").document("preferences")
                .get()
                .await()
            val settings = if (doc.exists()) {
                doc.toObject(
                    NotificationSettings::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(id = doc.id)
            } else {
                null
            }
            Result.success(settings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching notification settings", e)
            Result.failure(e)
        }
    }

    suspend fun saveNotificationSettings(settings: NotificationSettings): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("notification_settings").document("preferences")
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = settings.toMap().toMutableMap()
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "fcmToken" to settings.fcmToken.take(512),
                    "mealRemindersEnabled" to settings.mealRemindersEnabled,
                    "waterRemindersEnabled" to settings.waterRemindersEnabled,
                    "breakfastHour" to settings.breakfastHour.coerceIn(0, 23),
                    "lunchHour" to settings.lunchHour.coerceIn(0, 23),
                    "dinnerHour" to settings.dinnerHour.coerceIn(0, 23),
                    "waterIntervalHours" to settings.waterIntervalHours.coerceIn(1, 8),
                    "waterStartHour" to settings.waterStartHour.coerceIn(5, 12),
                    "waterEndHour" to settings.waterEndHour.coerceIn(16, 23),
                    "timezoneOffsetMinutes" to settings.timezoneOffsetMinutes.coerceIn(-720, 840),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error saving notification settings", e)
            Result.failure(toFriendlyFirestoreException(e, "sparning av aviseringsinställningar"))
        }
    }

    suspend fun updateFcmToken(token: String): Result<Unit> {
        return try {
            if (token.isBlank()) return Result.success(Unit)
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("notification_settings").document("preferences")
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val offsetMinutes = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000
                val payload = NotificationSettings(
                    userId = uid,
                    fcmToken = token.take(512),
                    timezoneOffsetMinutes = offsetMinutes
                ).toMap().toMutableMap()
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "fcmToken" to token.take(512),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error updating FCM token", e)
            Result.failure(e)
        }
    }

    // --- Calculation Helper ---

    companion object {
        /**
         * Beräknar uppskattade dagliga närings- och energimål med Mifflin-St Jeor som riktmärke.
         *
         * Antaganden och skyddsregler:
         * - Kön: `"male"` använder +5, `"female"` använder -161, och `"unspecified"` (standard när kön
         *   ej angetts) använder det könsneutrala medelvärdet -78 för att undvika systematisk bias.
         * - Minderåriga (`age < 18`): Inget automatiskt kaloriunderskott (`lose_weight` mappas till
         *   balanserat underhåll utan -500 kcal underskott) och miniminivå på 1400 kcal.
         * - Makrokonsistens: Protein, fett och kolhydrater balanseras så att den beräknade energin
         *   (`proteinG * 4 + carbsG * 4 + fatG * 9`) överensstämmer med `calories` inom avrundningsmarginal.
         * - Obs: Beräkningen är en generell uppskattning och ersätter inte medicinsk rådgivning.
         */
        fun calculateNutritionTargets(
            age: Int,
            heightCm: Int,
            weightKg: Double,
            activityLevel: String,
            goalType: String,
            sex: String = "unspecified"
        ): NutritionTargets {
            val safeAge = age.coerceIn(10, 120)
            val safeHeight = heightCm.coerceIn(50, 260)
            val safeWeight = weightKg.coerceIn(20.0, 350.0)
            val isMinor = safeAge < 18

            val sexConstant = when (sex.trim().lowercase()) {
                "male" -> 5.0
                "female" -> -161.0
                else -> -78.0 // Könsneutralt medelvärde mellan man (+5) och kvinna (-161)
            }

            // Mifflin-St Jeor BMR
            val bmr = ((10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + sexConstant)
                .coerceAtLeast(800.0)

            val activityMultiplier = when (activityLevel) {
                "sedentary" -> 1.2
                "light" -> 1.375
                "moderate" -> 1.55
                "active" -> 1.725
                "very_active" -> 1.9
                else -> 1.55
            }

            var tdee = bmr * activityMultiplier
            val effectiveGoal = if (isMinor && goalType == "lose_weight") "eat_healthier" else goalType

            when (effectiveGoal) {
                "lose_weight" -> tdee -= 500.0 // 500 kcal underskott (endast vuxna >= 18 år)
                "gain_weight" -> tdee += 400.0 // 400 kcal överskott
                "build_muscle" -> tdee += 250.0 // 250 kcal överskott
                else -> { /* maintain / eat_healthier */ }
            }

            val minCalories = if (isMinor) 1400 else 1200
            val calories = tdee.roundToInt().coerceIn(minCalories, 6000)

            // Proteinriktmärke: 2.0 g/kg vid muskelbygge eller viktnedgång (vuxna), annars 1.6 g/kg
            val proteinPerKg = when (effectiveGoal) {
                "build_muscle", "lose_weight" -> 2.0
                else -> 1.6
            }
            var proteinG = (safeWeight * proteinPerKg).roundToInt().coerceIn(45, 350)
            var fatG = ((calories * 0.28) / 9.0).roundToInt().coerceIn(30, 200)

            // Säkerställ minst 50 g kolhydrater (200 kcal) när kaloribudgeten tillåter och anpassa
            // protein/fett proportionerligt om viktbaserat protein annars överstiger kaloribudgeten.
            val minCarbsG = 50
            val nonCarbBudget = (calories - (minCarbsG * 4)).coerceAtLeast(calories / 2)
            if ((proteinG * 4) + (fatG * 9) > nonCarbBudget) {
                val minFatG = 25
                val targetFat = ((nonCarbBudget * 0.30) / 9.0).roundToInt().coerceIn(minFatG, fatG)
                fatG = targetFat.coerceAtMost(((nonCarbBudget - 160) / 9).coerceAtLeast(minFatG))
                val maxProteinForBudget = ((nonCarbBudget - (fatG * 9)) / 4).coerceAtLeast(35)
                val minProteinG = (safeWeight * 1.2).roundToInt().coerceIn(35, proteinG)
                proteinG = maxProteinForBudget.coerceIn(minOf(minProteinG, maxProteinForBudget), proteinG)
                if ((proteinG * 4) + (fatG * 9) > calories) {
                    val scale = calories.toDouble() / ((proteinG * 4) + (fatG * 9)).toDouble()
                    proteinG = (proteinG * scale * 0.90).roundToInt().coerceAtLeast(25)
                    fatG = (((calories * 0.90) - (proteinG * 4)) / 9.0).roundToInt().coerceAtLeast(20)
                }
            }

            val remainingCarbCalories = (calories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(0)
            val carbsG = (remainingCarbCalories / 4.0).roundToInt().coerceAtLeast(0)

            // Vatten: ~35 ml per kg kroppsvikt
            val waterMl = (safeWeight * 35.0).roundToInt().coerceIn(1500, 4500)

            return NutritionTargets(calories, proteinG, carbsG, fatG, waterMl)
        }
    }
}

data class NutritionTargets(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int
)
