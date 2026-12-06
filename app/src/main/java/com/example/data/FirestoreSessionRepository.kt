package com.example.data

import android.content.Context
import com.example.R
import com.example.model.RankingSession
import com.example.model.SongStanding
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

class FirestoreSessionRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    fun observeSessions(userId: String): Flow<List<RankingSession>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("sessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseSessionDocument(doc) }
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

    suspend fun createSession(sessionId: String, session: RankingSession): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/sessions/$sessionId"
        return try {
            require(sessionId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid session ID" }
            val trimmedName = session.sessionName.trim().take(80).ifEmpty { "Beatles Ranking" }
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "sessionName" to trimmedName,
                "includeOfficial" to session.includeOfficial,
                "includeBbc" to session.includeBbc,
                "includeAnthology" to session.includeAnthology,
                "includeLove" to session.includeLove,
                "includeDuplicates" to session.includeDuplicates,
                "totalSongs" to session.totalSongs.coerceIn(2, 600),
                "completedComparisons" to session.completedComparisons.coerceAtLeast(0),
                "currentChampionId" to session.currentChampionId.take(128),
                "currentChallengerId" to session.currentChallengerId.take(128),
                "currentStreak" to session.currentStreak.coerceIn(0, 1000),
                "championBadgeTier" to session.championBadgeTier.let { if (it in listOf(0, 4, 10, 15)) it else 0 },
                "remainingQueueIds" to session.remainingQueueIds.take(600),
                "nowhereLandVaultSongIds" to session.nowhereLandVaultSongIds.take(4),
                "usedTriviaQuestionIds" to session.usedTriviaQuestionIds.take(50),
                "unlockedBadgeIds" to session.unlockedBadgeIds.take(30),
                "playerLevel" to session.playerLevel.coerceIn(0, 5),
                "highestEraGateShown" to session.highestEraGateShown.coerceIn(0, 5),
                "phaseOverride" to session.phaseOverride.coerceIn(0, 5),
                "inPlayoff" to session.inPlayoff,
                "completed" to session.completed,
                "songScores" to session.songScores.mapValues { it.value.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateActiveSession(session: RankingSession): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/sessions/${session.id}"
        return try {
            require(session.id.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid session ID" }
            val trimmedName = session.sessionName.trim().take(80).ifEmpty { "Beatles Ranking" }
            val updates = mapOf<String, Any>(
                "sessionName" to trimmedName,
                "completedComparisons" to session.completedComparisons.coerceAtLeast(0),
                "currentChampionId" to session.currentChampionId.take(128),
                "currentChallengerId" to session.currentChallengerId.take(128),
                "currentStreak" to session.currentStreak.coerceIn(0, 1000),
                "championBadgeTier" to session.championBadgeTier.let { if (it in listOf(0, 4, 10, 15)) it else 0 },
                "remainingQueueIds" to session.remainingQueueIds.take(600),
                "nowhereLandVaultSongIds" to session.nowhereLandVaultSongIds.take(4),
                "usedTriviaQuestionIds" to session.usedTriviaQuestionIds.take(50),
                "unlockedBadgeIds" to session.unlockedBadgeIds.take(30),
                "playerLevel" to session.playerLevel.coerceIn(0, 5),
                "highestEraGateShown" to session.highestEraGateShown.coerceIn(0, 5),
                "phaseOverride" to session.phaseOverride.coerceIn(0, 5),
                "inPlayoff" to session.inPlayoff,
                "completed" to session.completed,
                "songScores" to session.songScores.mapValues { it.value.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("sessions").document(session.id)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCosmeticPhase(sessionId: String, phaseOverride: Int): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/sessions/$sessionId"
        return try {
            require(sessionId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid session ID" }
            db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .update(
                    mapOf(
                        "phaseOverride" to phaseOverride.coerceIn(0, 5),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/sessions/$sessionId"
        return try {
            require(sessionId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid session ID" }
            db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun parseSessionDocument(doc: DocumentSnapshot): RankingSession? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        @Suppress("UNCHECKED_CAST")
        val rawScores = data["songScores"] as? Map<String, Any?> ?: emptyMap()
        val parsedScores = rawScores.mapNotNull { (songId, rawVal) ->
            @Suppress("UNCHECKED_CAST")
            val scoreMap = rawVal as? Map<String, Any?>
            songId to SongStanding.fromMap(scoreMap)
        }.toMap()

        fun stringList(key: String): List<String> =
            (data[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

        return RankingSession(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            sessionName = data["sessionName"] as? String ?: "Beatles Ranking",
            includeOfficial = data["includeOfficial"] as? Boolean ?: true,
            includeBbc = data["includeBbc"] as? Boolean ?: false,
            includeAnthology = data["includeAnthology"] as? Boolean ?: false,
            includeLove = data["includeLove"] as? Boolean ?: false,
            includeDuplicates = data["includeDuplicates"] as? Boolean ?: false,
            totalSongs = (data["totalSongs"] as? Number)?.toInt() ?: 0,
            completedComparisons = (data["completedComparisons"] as? Number)?.toInt() ?: 0,
            currentChampionId = data["currentChampionId"] as? String ?: "",
            currentChallengerId = data["currentChallengerId"] as? String ?: "",
            currentStreak = (data["currentStreak"] as? Number)?.toInt() ?: 0,
            championBadgeTier = (data["championBadgeTier"] as? Number)?.toInt() ?: 0,
            remainingQueueIds = stringList("remainingQueueIds"),
            nowhereLandVaultSongIds = stringList("nowhereLandVaultSongIds"),
            usedTriviaQuestionIds = stringList("usedTriviaQuestionIds"),
            unlockedBadgeIds = stringList("unlockedBadgeIds"),
            playerLevel = (data["playerLevel"] as? Number)?.toInt() ?: 0,
            highestEraGateShown = (data["highestEraGateShown"] as? Number)?.toInt() ?: 0,
            phaseOverride = (data["phaseOverride"] as? Number)?.toInt() ?: 0,
            inPlayoff = data["inPlayoff"] as? Boolean ?: false,
            completed = data["completed"] as? Boolean ?: false,
            songScores = parsedScores,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
