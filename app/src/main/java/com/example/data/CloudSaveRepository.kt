package com.example.data

import android.content.Context
import com.example.R
import com.example.engine.SecurityGuardEngine
import com.example.model.CloudSaveSlot
import com.example.model.GameGenre
import com.example.model.HallOfFameEntry
import com.example.model.ReleasedGame
import com.example.model.SaveSlotPayload
import com.example.model.StudioCareerState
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
import java.util.Collections

data class HallOfFamePageResult(
    val entries: List<HallOfFameEntry>,
    val lastDocument: DocumentSnapshot?,
    val hasMore: Boolean,
    val usedClientSideFilterFallback: Boolean = false
)

class CloudSaveRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    // Tracks known-existing document paths in this session to avoid unnecessary existence probes
    private val knownExistingPaths = Collections.synchronizedSet(mutableSetOf<String>())

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to sync cloud saves.")
    }

    /**
     * Streams lightweight career slot summaries (capped at 3 docs to match security rules).
     * Heavy career state lives in saveSlotPayloads and is loaded on demand via loadSlotPayload().
     */
    fun observeSaveSlots(): Flow<List<CloudSaveSlot>> = flow {
        val uid = requireUserId()
        runCatching { auth.currentUser?.getIdToken(false)?.await() }
        val path = "users/$uid/saveSlots"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("saveSlots")
                .orderBy("slotIndex", Query.Direction.ASCENDING)
                .limit(MAX_SAVE_SLOTS)
                .snapshots()
                .map { snapshot ->
                    val slots = snapshot.toObjects(
                        CloudSaveSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    slots.forEach { slot ->
                        if (slot.id.isNotBlank()) {
                            knownExistingPaths.add("users/$uid/saveSlots/${slot.id}")
                            // Migrated slots (no inline careerMap) always have a paired saveSlotPayloads doc
                            if (slot.careerMap.isEmpty()) {
                                knownExistingPaths.add("users/$uid/saveSlotPayloads/${slot.id}")
                            }
                        }
                    }
                    slots
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Point-reads the heavy careerMap payload for a single slot only when the player opens it.
     * Returns an empty map if the slot is a legacy pre-v5 save whose careerMap is still inline.
     */
    suspend fun loadSlotPayload(slotIndex: Int): Result<Map<String, Any>> {
        val validIndex = slotIndex.coerceIn(1, 3)
        val slotId = "slot_$validIndex"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saveSlotPayloads/$slotId"
        return try {
            val uid = requireUserId()
            runCatching { auth.currentUser?.getIdToken(false)?.await() }
            val docRef = db.collection("users")
                .document(uid)
                .collection("saveSlotPayloads")
                .document(slotId)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                knownExistingPaths.add(docRef.path)
                val payload = snapshot.toObject(
                    SaveSlotPayload::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                Result.success(payload?.careerMap ?: emptyMap())
            } else {
                Result.success(emptyMap())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Paginated, genre-filterable Hall of Fame query (capped at Top 20 total).
     * Uses composite indexes (reviewScore DESC, unitsSold DESC) and (genre ASC, reviewScore DESC, unitsSold DESC),
     * with a graceful single-field auto-indexed fallback if the composite index is not yet built on the backend.
     */
    suspend fun fetchHallOfFamePage(
        genreFilter: GameGenre? = null,
        pageSize: Int = DEFAULT_HOF_PAGE_SIZE,
        startAfter: DocumentSnapshot? = null
    ): Result<HallOfFamePageResult> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/hallOfFame"
        val safePageSize = pageSize.coerceIn(1, MAX_HOF_LIMIT.toInt())
        val fetchLimit = (safePageSize + 1).coerceAtMost(MAX_HOF_LIMIT.toInt())

        return try {
            runCatching { auth.currentUser?.getIdToken(false)?.await() }
            val collectionRef = db.collection("users")
                .document(uid)
                .collection("hallOfFame")

            var query: Query = if (genreFilter != null) {
                collectionRef.whereEqualTo("genre", genreFilter.label)
            } else {
                collectionRef
            }
            query = query
                .orderBy("reviewScore", Query.Direction.DESCENDING)
                .orderBy("unitsSold", Query.Direction.DESCENDING)
            if (startAfter != null) {
                query = query.startAfter(startAfter)
            }
            query = query.limit(fetchLimit.toLong())

            val snapshot = query.get().await()
            val docs = snapshot.documents
            val hasMore = docs.size > safePageSize
            val pageDocs = if (hasMore) docs.take(safePageSize) else docs
            val entries = pageDocs.mapNotNull { doc ->
                knownExistingPaths.add(doc.reference.path)
                doc.toObject(
                    HallOfFameEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            Result.success(
                HallOfFamePageResult(
                    entries = entries,
                    lastDocument = pageDocs.lastOrNull(),
                    hasMore = hasMore
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                fetchHallOfFameFallback(uid, genreFilter, safePageSize, startAfter, path)
            } else {
                handleFirestoreError(e, OperationType.LIST, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private suspend fun fetchHallOfFameFallback(
        uid: String,
        genreFilter: GameGenre?,
        safePageSize: Int,
        startAfter: DocumentSnapshot?,
        path: String
    ): Result<HallOfFamePageResult> {
        return try {
            val collectionRef = db.collection("users")
                .document(uid)
                .collection("hallOfFame")
            var query: Query = collectionRef.orderBy("reviewScore", Query.Direction.DESCENDING)
            if (genreFilter == null && startAfter != null) {
                query = query.startAfter(startAfter)
            }
            val limitCount = if (genreFilter != null) {
                MAX_HOF_LIMIT
            } else {
                (safePageSize + 1).coerceAtMost(MAX_HOF_LIMIT.toInt()).toLong()
            }
            val snapshot = query.limit(limitCount).get().await()
            val docs = snapshot.documents
            if (genreFilter != null) {
                val filtered = docs.mapNotNull { doc ->
                    doc.toObject(
                        HallOfFameEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                    .filter { it.genre.equals(genreFilter.label, ignoreCase = true) }
                    .sortedWith(compareByDescending<HallOfFameEntry> { it.reviewScore }.thenByDescending { it.unitsSold })
                Result.success(
                    HallOfFamePageResult(
                        entries = filtered,
                        lastDocument = null,
                        hasMore = false,
                        usedClientSideFilterFallback = true
                    )
                )
            } else {
                val hasMore = docs.size > safePageSize
                val pageDocs = if (hasMore) docs.take(safePageSize) else docs
                val entries = pageDocs.mapNotNull { doc ->
                    doc.toObject(
                        HallOfFameEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                Result.success(
                    HallOfFamePageResult(
                        entries = entries,
                        lastDocument = pageDocs.lastOrNull(),
                        hasMore = hasMore,
                        usedClientSideFilterFallback = true
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically writes lightweight summary metadata to saveSlots/{slotId} and heavy state
     * to saveSlotPayloads/{slotId} in a single WriteBatch. Optionally strips legacy inline careerMap.
     */
    suspend fun saveCareerToSlot(
        slotIndex: Int,
        career: StudioCareerState,
        isExistingSlot: Boolean,
        stripLegacyCareerMap: Boolean = false
    ): Result<String> = saveCareerWithHallOfFame(
        slotIndex = slotIndex,
        career = career,
        isExistingSlot = isExistingSlot,
        stripLegacyCareerMap = stripLegacyCareerMap,
        hallOfFameGame = null,
        hallOfFameAwardTitle = null
    )

    /**
     * Atomically commits saveSlots summary + saveSlotPayloads heavy state + optional Hall of Fame
     * record in a single Firestore WriteBatch, safely updating existing Hall of Fame docs without
     * violating immutable createdAt rules.
     */
    suspend fun saveCareerWithHallOfFame(
        slotIndex: Int,
        career: StudioCareerState,
        isExistingSlot: Boolean,
        stripLegacyCareerMap: Boolean = false,
        hallOfFameGame: ReleasedGame? = null,
        hallOfFameAwardTitle: String? = null
    ): Result<String> {
        val validIndex = slotIndex.coerceIn(1, 3)
        val slotId = "slot_$validIndex"
        var batchPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saveSlots/$slotId"
        return try {
            val uid = requireUserId()
            runCatching { auth.currentUser?.getIdToken(false)?.await() }

            val userDoc = db.collection("users").document(uid)
            val summaryRef = userDoc.collection("saveSlots").document(slotId)
            val payloadRef = userDoc.collection("saveSlotPayloads").document(slotId)
            batchPath = summaryRef.path

            val cleanStudioName = SecurityGuardEngine.sanitizeUserText(career.studioName, "Amber Forge Games", 40)
            val cleanFounderName = SecurityGuardEngine.sanitizeUserText(career.founderName, "Alex Pixel", 40)
            val careerMap = CareerSerializer.toCareerMap(career)
            val stateChecksum = LocalCareerBackupStore.computeCareerStateFingerprint(career)

            val summaryExists = if (summaryRef.path in knownExistingPaths) {
                true
            } else if (isExistingSlot) {
                true
            } else {
                runCatching { summaryRef.get().await().exists() }.getOrDefault(false)
            }

            // Avoid an extra point-read probe when creating a brand-new slot or when already seeded from observeSaveSlots
            val payloadExists = when {
                payloadRef.path in knownExistingPaths -> true
                !summaryExists -> false
                else -> runCatching { payloadRef.get().await().exists() }.getOrDefault(false)
            }

            val safeSaveVersion = career.saveVersion.coerceIn(1, 99)
            val summaryMutable = mutableMapOf<String, Any>(
                "studioName" to cleanStudioName,
                "founderName" to cleanFounderName,
                "currentYear" to career.currentYear.coerceIn(1980, 2200),
                "currentMonth" to career.currentMonth.coerceIn(1, 12),
                "currentWeek" to career.currentWeek.coerceIn(1, 4),
                "cash" to career.cash.coerceIn(-50_000_000L, 999_999_999_999L),
                "fans" to career.fans.coerceIn(0, 999_999_999),
                "fanLoyalty" to career.fanLoyalty.coerceIn(0, 100),
                "researchPoints" to career.researchPoints.coerceIn(0, 999_999_999),
                "gamesReleased" to career.releasedGames.size.coerceIn(0, 10_000),
                "trophiesCount" to career.trophies.size.coerceIn(0, 10_000),
                "studioTier" to career.studioTier.coerceIn(1, 4),
                "saveVersion" to safeSaveVersion,
                "tryKurus" to career.tryKurus.coerceIn(-5_000_000_000_000L, 999_999_999_999_999L),
                "usdCents" to career.usdCents.coerceIn(-50_000_000_000L, 999_999_999_999_99L),
                "stateChecksum" to stateChecksum,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (summaryExists && stripLegacyCareerMap) {
                // Migrate legacy pre-v5 summary docs by permanently deleting embedded careerMap
                summaryMutable["careerMap"] = FieldValue.delete()
            }

            val batch = db.batch()
            if (summaryExists) {
                batch.update(summaryRef, summaryMutable)
            } else {
                val createSummary = summaryMutable + mapOf(
                    "userId" to uid,
                    "slotIndex" to validIndex,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(summaryRef, createSummary)
            }

            if (payloadExists) {
                batch.update(
                    payloadRef,
                    mapOf(
                        "saveVersion" to safeSaveVersion,
                        "stateChecksum" to stateChecksum,
                        "careerMap" to careerMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    payloadRef,
                    mapOf(
                        "userId" to uid,
                        "slotIndex" to validIndex,
                        "saveVersion" to safeSaveVersion,
                        "stateChecksum" to stateChecksum,
                        "careerMap" to careerMap,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            var hofPathToCache: String? = null
            if (hallOfFameGame != null) {
                val safeRecordId = buildHallOfFameRecordId(hallOfFameGame)
                val hofRef = userDoc.collection("hallOfFame").document(safeRecordId)
                hofPathToCache = hofRef.path
                val hofExists = if (hofRef.path in knownExistingPaths) {
                    true
                } else {
                    runCatching { hofRef.get().await().exists() }.getOrDefault(false)
                }
                val cleanAward = hallOfFameAwardTitle
                    ?.let { SecurityGuardEngine.sanitizeUserText(it, "", 60) }
                    ?.ifBlank { null }
                if (hofExists) {
                    val updateFields = mutableMapOf<String, Any>(
                        "unitsSold" to hallOfFameGame.unitsSold.coerceIn(0L, 999_999_999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanAward != null) {
                        updateFields["awardTitle"] = cleanAward
                    }
                    batch.update(hofRef, updateFields)
                } else {
                    val createHof = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "studioName" to cleanStudioName,
                        "gameTitle" to SecurityGuardEngine.sanitizeUserText(hallOfFameGame.title, "Retro Hit", 50),
                        "genre" to hallOfFameGame.genre.label.take(30),
                        "topic" to SecurityGuardEngine.sanitizeUserText(hallOfFameGame.topic, "Fantasy", 30),
                        "reviewScore" to hallOfFameGame.reviewScore.coerceIn(0.0, 10.0),
                        "unitsSold" to hallOfFameGame.unitsSold.coerceIn(0L, 999_999_999L),
                        "releaseYear" to hallOfFameGame.releaseYear.coerceIn(1980, 2200),
                        "awardTitle" to cleanAward,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(hofRef, createHof)
                }
            }

            batch.commit().await()
            knownExistingPaths.add(summaryRef.path)
            knownExistingPaths.add(payloadRef.path)
            if (hofPathToCache != null) {
                knownExistingPaths.add(hofPathToCache)
            }
            Result.success(slotId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingSlot) OperationType.UPDATE else OperationType.CREATE,
                batchPath
            )
            Result.failure(e)
        }
    }

    /**
     * Atomically deletes both the lightweight summary and heavy payload for a save slot.
     */
    suspend fun deleteSaveSlot(slotId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saveSlots/$slotId"
        return try {
            val uid = requireUserId()
            require(SLOT_ID_REGEX.matches(slotId)) { "Invalid slot ID format" }
            val userDoc = db.collection("users").document(uid)
            val summaryRef = userDoc.collection("saveSlots").document(slotId)
            val payloadRef = userDoc.collection("saveSlotPayloads").document(slotId)
            docPath = summaryRef.path

            val batch = db.batch()
            batch.delete(summaryRef)
            batch.delete(payloadRef)
            batch.commit().await()

            knownExistingPaths.remove(summaryRef.path)
            knownExistingPaths.remove(payloadRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        private const val MAX_SAVE_SLOTS = 3L
        private const val DEFAULT_HOF_PAGE_SIZE = 10
        private const val MAX_HOF_LIMIT = 20L
        private val SLOT_ID_REGEX = Regex("^slot_[1-3]$")

        fun buildHallOfFameRecordId(game: ReleasedGame): String =
            "hof_${game.releaseYear}_${game.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}".take(100)
    }
}
