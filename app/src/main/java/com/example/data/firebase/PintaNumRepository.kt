package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.AtelierDataSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PintaNumRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : AtelierDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Usuário precisa estar autenticado com Google.")
        }
        return uid
    }

    private fun isTransientFirestoreError(error: Throwable): Boolean {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> true
            else -> false
        }
    }

    private fun isNotFoundError(error: Throwable): Boolean {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fsError?.code == FirebaseFirestoreException.Code.NOT_FOUND
    }

    private suspend fun updateProfileWithRecovery(
        uid: String,
        fallbackDisplayName: String,
        fields: Map<String, Any>
    ) {
        val docRef = db.collection("users").document(uid)
        try {
            docRef.update(fields).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isNotFoundError(e)) {
                ensureProfileExists(fallbackDisplayName).getOrThrow()
                docRef.update(fields).await()
            } else {
                throw e
            }
        }
    }

    override fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    override fun observeAllArtworkProgress(userId: String): Flow<Map<String, ArtworkProgressDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val colRef = db.collection("users").document(uid).collection("artworks")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ArtworkProgressDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { doc -> doc.artworkId.ifBlank { doc.id } }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureProfileExists(displayName: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        var lastError: Exception? = null
        repeat(3) { attempt ->
            try {
                val uid = requireUserId()
                val docRef = db.collection("users").document(uid)
                docPath = docRef.path
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    val safeName = displayName.trim().ifBlank { "Artista" }.take(60)
                    val payload = mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "coins" to INITIAL_COINS,
                        "hints" to INITIAL_HINTS,
                        "completedCount" to 0L,
                        "unlockedArtworkIds" to emptyList<String>(),
                        "claimedRewardArtworkIds" to emptyList<String>(),
                        "dailyRewardDate" to "",
                        "streakDays" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(payload).await()
                }
                return Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < 2 && isTransientFirestoreError(e)) {
                    delay(450L * (attempt + 1))
                } else {
                    handleFirestoreError(e, OperationType.CREATE, docPath)
                    return Result.failure(e)
                }
            }
        }
        val finalError = lastError ?: IllegalStateException("Falha ao inicializar perfil.")
        handleFirestoreError(finalError, OperationType.CREATE, docPath)
        return Result.failure(finalError)
    }

    override suspend fun saveArtworkProgress(
        artworkId: String,
        filledRegions: Set<Int>,
        totalRegions: Int,
        existingDocExists: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/artworks/$artworkId"
        return try {
            val uid = requireUserId()
            require(artworkId.isNotBlank() && artworkId.length <= 64) { "ID da obra inválido." }
            require(totalRegions in 1..2500) { "Total de regiões inválido." }
            val sortedLongs = filledRegions
                .filter { it in 0 until totalRegions }
                .sorted()
                .map { it.toLong() }
            val docRef = db.collection("users").document(uid)
                .collection("artworks").document(artworkId)
            docPath = docRef.path

            val isNowComplete = sortedLongs.size >= totalRegions
            val targetStatus = if (isNowComplete) {
                ArtworkProgressDoc.STATUS_COMPLETED
            } else {
                ArtworkProgressDoc.STATUS_IN_PROGRESS
            }

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "artworkId" to artworkId,
                        "filledRegionIds" to sortedLongs,
                        "totalRegions" to totalRegions.toLong(),
                        "status" to targetStatus,
                        "rewardClaimed" to isNowComplete,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(docRef, createPayload)
                } else if (snap.getString("status") == ArtworkProgressDoc.STATUS_COMPLETED) {
                    // Preserve completed status cleanly without violating immutable completion rule
                } else if (isNowComplete) {
                    val completePayload = mapOf(
                        "filledRegionIds" to sortedLongs,
                        "totalRegions" to totalRegions.toLong(),
                        "status" to ArtworkProgressDoc.STATUS_COMPLETED,
                        "rewardClaimed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.update(docRef, completePayload)
                } else {
                    val updatePayload = mapOf(
                        "filledRegionIds" to sortedLongs,
                        "totalRegions" to totalRegions.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.update(docRef, updatePayload)
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingDocExists) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    override suspend fun awardCompletionReward(
        profile: UserProfileDoc,
        artworkId: String,
        rewardCoins: Int,
        rewardHints: Int
    ): Result<Boolean> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"

            val alreadyClaimed = artworkId in profile.claimedRewardArtworkIds
            if (alreadyClaimed) {
                val nextCompleted = (profile.completedCount + 1L).coerceAtMost(10000L)
                updateProfileWithRecovery(
                    uid = uid,
                    fallbackDisplayName = profile.displayName,
                    fields = mapOf(
                        "completedCount" to nextCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                return Result.success(false)
            }

            val nextCoins = (profile.coins + rewardCoins.toLong()).coerceAtMost(1_000_000L)
            val nextHints = (profile.hints + rewardHints.toLong()).coerceAtMost(999L)
            val nextCompleted = (profile.completedCount + 1L).coerceAtMost(10000L)
            val nextClaimed = (profile.claimedRewardArtworkIds + artworkId).distinct().take(300)

            updateProfileWithRecovery(
                uid = uid,
                fallbackDisplayName = profile.displayName,
                fields = mapOf(
                    "coins" to nextCoins,
                    "hints" to nextHints,
                    "completedCount" to nextCompleted,
                    "claimedRewardArtworkIds" to nextClaimed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun unlockArtwork(
        profile: UserProfileDoc,
        artworkId: String,
        cost: Int
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(artworkId.isNotBlank() && artworkId.length <= 64) { "ID inválido." }
            require(cost >= 0 && profile.coins >= cost) { "Moedas insuficientes." }
            docPath = "users/$uid"

            val nextCoins = (profile.coins - cost.toLong()).coerceAtLeast(0L)
            val nextUnlocked = (profile.unlockedArtworkIds + artworkId).distinct().take(300)
            updateProfileWithRecovery(
                uid = uid,
                fallbackDisplayName = profile.displayName,
                fields = mapOf(
                    "coins" to nextCoins,
                    "unlockedArtworkIds" to nextUnlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun claimDailyReward(
        profile: UserProfileDoc,
        todayKey: String,
        yesterdayKey: String
    ): Result<Pair<Int, Int>> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(todayKey.length <= 20) { "Data inválida." }
            if (profile.dailyRewardDate == todayKey) {
                return Result.success(0 to 0)
            }
            docPath = "users/$uid"

            val nextStreak = if (profile.dailyRewardDate == yesterdayKey) {
                (profile.streakDays + 1L).coerceAtMost(10000L)
            } else {
                1L
            }
            val bonusCoins = DAILY_BASE_COINS + ((nextStreak.toInt() - 1).coerceIn(0, 6) * 10)
            val bonusHints = DAILY_BONUS_HINTS
            val nextCoins = (profile.coins + bonusCoins.toLong()).coerceAtMost(1_000_000L)
            val nextHints = (profile.hints + bonusHints.toLong()).coerceAtMost(999L)

            updateProfileWithRecovery(
                uid = uid,
                fallbackDisplayName = profile.displayName,
                fields = mapOf(
                    "coins" to nextCoins,
                    "hints" to nextHints,
                    "dailyRewardDate" to todayKey,
                    "streakDays" to nextStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(bonusCoins to bonusHints)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun consumeHint(profile: UserProfileDoc): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(profile.hints > 0L) { "Sem dicas disponíveis." }
            docPath = "users/$uid"
            updateProfileWithRecovery(
                uid = uid,
                fallbackDisplayName = profile.displayName,
                fields = mapOf(
                    "hints" to (profile.hints - 1L).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun buyHintPack(profile: UserProfileDoc, packSize: Int, cost: Int): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(profile.coins >= cost) { "Moedas insuficientes." }
            docPath = "users/$uid"
            updateProfileWithRecovery(
                uid = uid,
                fallbackDisplayName = profile.displayName,
                fields = mapOf(
                    "coins" to (profile.coins - cost.toLong()).coerceAtLeast(0L),
                    "hints" to (profile.hints + packSize.toLong()).coerceAtMost(999L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun resetArtworkProgress(artworkId: String): Result<Unit> {
        var docPath = "users/unauthenticated/artworks/$artworkId"
        return try {
            val uid = requireUserId()
            require(artworkId.isNotBlank()) { "ID inválido." }
            val docRef = db.collection("users").document(uid)
                .collection("artworks").document(artworkId)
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
        const val INITIAL_COINS = 60L
        const val INITIAL_HINTS = 5L
        const val DAILY_BASE_COINS = 50
        const val DAILY_BONUS_HINTS = 2
    }
}
