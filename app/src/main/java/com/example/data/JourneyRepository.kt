package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class JourneyRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Cloud Save.")
        }
        return uid
    }

    fun observeJourneySave(userId: String): Flow<JourneySave?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/saves/$MAIN_SAVE_ID"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("saves")
                .document(MAIN_SAVE_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        JourneySave::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePostcards(userId: String): Flow<List<JourneyPostcard>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/postcards"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("postcards")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        JourneyPostcard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveJourney(save: JourneySave): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saves/$MAIN_SAVE_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("saves")
                .document(MAIN_SAVE_ID)
            docPath = docRef.path

            val sanitizedJournal = save.discoveredJournalIds.distinct().take(30)
            val sanitizedEvents = save.completedEventIds.distinct().take(30)
            val sanitizedKeepsakes = save.collectedKeepsakes.distinct().take(30)

            val mutableFields = mapOf(
                "routeProgressMiles" to save.routeProgressMiles.coerceIn(0.0, 200.0),
                "currentBiomeId" to BiomeRegion.fromRaw(save.currentBiomeId).name,
                "fuelLevel" to save.fuelLevel.coerceIn(0.0, 100.0),
                "vehicleCondition" to save.vehicleCondition.coerceIn(0.0, 100.0),
                "tyreCondition" to save.tyreCondition.coerceIn(0.0, 100.0),
                "adrianCalm" to save.adrianCalm.coerceIn(0.0, 100.0),
                "timeOfDayHours" to save.timeOfDayHours.coerceIn(0.0, 24.0),
                "dayNumber" to save.dayNumber.coerceIn(1L, 9999L),
                "weatherType" to WeatherType.fromRaw(save.weatherType).name,
                "interiorLightsOn" to save.interiorLightsOn,
                "headlightsOn" to save.headlightsOn,
                "radioStationIndex" to save.radioStationIndex.coerceIn(0L, 10L),
                "discoveredJournalIds" to sanitizedJournal,
                "completedEventIds" to sanitizedEvents,
                "collectedKeepsakes" to sanitizedKeepsakes,
                "graphicsQuality" to GraphicsQuality.fromRaw(save.graphicsQuality).name,
                "controlScheme" to ControlScheme.fromRaw(save.controlScheme).name,
                "journeyCompleted" to save.journeyCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetJourney(
        graphicsQuality: GraphicsQuality,
        controlScheme: ControlScheme
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saves/$MAIN_SAVE_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("saves")
                .document(MAIN_SAVE_ID)
            docPath = docRef.path
            val fresh = JourneySave(
                userId = uid,
                graphicsQuality = graphicsQuality.name,
                controlScheme = controlScheme.name
            )
            saveJourney(fresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPostcard(
        title: String,
        caption: String,
        biome: BiomeRegion,
        timeOfDayLabel: String,
        weatherLabel: String,
        filterStyle: PhotoFilterStyle,
        mileMarker: Double
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/postcards"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { biome.displayName }.take(80)
            val cleanCaption = caption.trim().take(240)
            val cleanTime = timeOfDayLabel.trim().ifBlank { "Golden Hour" }.take(32)
            val cleanWeather = weatherLabel.trim().ifBlank { "Clear Skies" }.take(32)

            val docRef = db.collection("users")
                .document(uid)
                .collection("postcards")
                .document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "biomeId" to biome.name,
                "timeOfDayLabel" to cleanTime,
                "weatherLabel" to cleanWeather,
                "filterStyle" to filterStyle.name,
                "mileMarker" to mileMarker.coerceIn(0.0, 200.0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePostcard(postcardId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/postcards/$postcardId"
        return try {
            val uid = requireUserId()
            require(postcardId.isNotBlank()) { "postcardId must not be blank" }
            val docRef = db.collection("users")
                .document(uid)
                .collection("postcards")
                .document(postcardId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val MAIN_SAVE_ID = "main"
    }
}
