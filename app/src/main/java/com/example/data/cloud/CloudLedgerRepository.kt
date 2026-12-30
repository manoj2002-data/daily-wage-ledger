package com.example.data.cloud

import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

private const val MAX_BATCH_OPS = 400
private const val WRITE_ACK_TIMEOUT_MS = 1200L
private const val BATCH_ACK_TIMEOUT_MS = 2500L

class CloudLedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun requireUserLabel(): String {
        val user = auth.currentUser
        val label = user?.displayName?.trim().takeUnless { it.isNullOrEmpty() }
            ?: user?.email?.trim().takeUnless { it.isNullOrEmpty() }
            ?: "Team Member"
        return label.take(120)
    }

    private fun sqftCol(teamCode: String): CollectionReference =
        db.collection("teams").document(teamCode).collection("sqftEntries")

    private fun tonCol(teamCode: String): CollectionReference =
        db.collection("teams").document(teamCode).collection("tonEntries")

    private fun slabCol(teamCode: String): CollectionReference =
        db.collection("teams").document(teamCode).collection("slabEntries")

    /**
     * Waits briefly for a server ACK when online so immediate rule errors surface right away.
     * When offline or on weak signal, Firestore has already persisted the mutation locally and
     * updates active snapshot listeners immediately, so returning after the timeout prevents
     * forms and spinners from hanging while auto-syncing once connectivity returns.
     */
    private suspend fun Task<*>.awaitOrQueued(
        timeoutMs: Long,
        operationType: OperationType,
        path: String,
    ) {
        val timedOut = AtomicBoolean(false)
        addOnFailureListener { error ->
            if (timedOut.get()) {
                handleFirestoreError(error, operationType, path)
            }
        }
        val completed = withTimeoutOrNull(timeoutMs) {
            await()
            true
        }
        if (completed == null) {
            timedOut.set(true)
        }
    }

    private fun <T> CollectionReference.observeTyped(
        clazz: Class<T>,
        path: String,
        expectedUid: String,
        createdAtExtractor: (T) -> Timestamp?,
    ): Flow<List<T>> = flow {
        require(SyncPreferences.isValidTeamCode(path.substringAfter("teams/").substringBefore("/"))) {
            "Invalid team code"
        }
        emitAll(
            snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { createdAtExtractor(it) ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw firestoreError ?: error
                }
        )
    }

    // --- Real-time Observers ---

    fun observeSqftEntries(teamCode: String): Flow<List<CloudSqftEntry>> {
        val uid = requireUserId()
        return sqftCol(teamCode).observeTyped(
            clazz = CloudSqftEntry::class.java,
            path = "teams/$teamCode/sqftEntries",
            expectedUid = uid,
            createdAtExtractor = { it.createdAt },
        )
    }

    fun observeTonEntries(teamCode: String): Flow<List<CloudTonEntry>> {
        val uid = requireUserId()
        return tonCol(teamCode).observeTyped(
            clazz = CloudTonEntry::class.java,
            path = "teams/$teamCode/tonEntries",
            expectedUid = uid,
            createdAtExtractor = { it.createdAt },
        )
    }

    fun observeSlabEntries(teamCode: String): Flow<List<CloudSlabEntry>> {
        val uid = requireUserId()
        return slabCol(teamCode).observeTyped(
            clazz = CloudSlabEntry::class.java,
            path = "teams/$teamCode/slabEntries",
            expectedUid = uid,
            createdAtExtractor = { it.createdAt },
        )
    }

    // --- Sq.ft CRUD ---

    suspend fun addSqftEntry(teamCode: String, entry: WorkEntryEntity): Result<Unit> {
        val path = "teams/$teamCode/sqftEntries"
        return try {
            val uid = requireUserId()
            require(SyncPreferences.isValidTeamCode(teamCode)) { "Invalid team code" }
            require(entry.sqftLoad.isFinite() && entry.sqftLoad > 0.0) { "Sq.ft must be > 0" }
            require(entry.loadingPlace.isNotBlank() || entry.unloadingPlace.isNotBlank()) {
                "Loading or unloading place is required"
            }
            val payload = entry.toCloudCreateMap(
                teamCode = teamCode,
                userId = uid,
                createdBy = requireUserLabel(),
            )
            sqftCol(teamCode).document().set(payload)
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.CREATE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSqftEntry(teamCode: String, docId: String, entry: WorkEntryEntity): Result<Unit> {
        val path = "teams/$teamCode/sqftEntries/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            require(entry.sqftLoad.isFinite() && entry.sqftLoad > 0.0) { "Sq.ft must be > 0" }
            require(entry.loadingPlace.isNotBlank() || entry.unloadingPlace.isNotBlank()) {
                "Loading or unloading place is required"
            }
            sqftCol(teamCode).document(docId).update(entry.toCloudUpdateMap())
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.UPDATE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSqftEntry(teamCode: String, docId: String): Result<Unit> {
        val path = "teams/$teamCode/sqftEntries/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            sqftCol(teamCode).document(docId).delete()
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.DELETE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Ton CRUD ---

    suspend fun addTonEntry(teamCode: String, entry: TonEntryEntity): Result<Unit> {
        val path = "teams/$teamCode/tonEntries"
        return try {
            val uid = requireUserId()
            require(SyncPreferences.isValidTeamCode(teamCode)) { "Invalid team code" }
            require(entry.weightTons.isFinite() && entry.weightTons > 0.0) { "Weight must be > 0" }
            require(entry.ratePerTon.isFinite() && entry.ratePerTon > 0.0) { "Rate must be > 0" }
            val payload = entry.toCloudCreateMap(
                teamCode = teamCode,
                userId = uid,
                createdBy = requireUserLabel(),
            )
            tonCol(teamCode).document().set(payload)
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.CREATE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTonEntry(teamCode: String, docId: String, entry: TonEntryEntity): Result<Unit> {
        val path = "teams/$teamCode/tonEntries/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            require(entry.weightTons.isFinite() && entry.weightTons > 0.0) { "Weight must be > 0" }
            require(entry.ratePerTon.isFinite() && entry.ratePerTon > 0.0) { "Rate must be > 0" }
            tonCol(teamCode).document(docId).update(entry.toCloudUpdateMap())
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.UPDATE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTonEntry(teamCode: String, docId: String): Result<Unit> {
        val path = "teams/$teamCode/tonEntries/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            tonCol(teamCode).document(docId).delete()
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.DELETE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Slab CRUD ---

    suspend fun addSlabEntry(teamCode: String, entry: SlabEntryEntity): Result<Unit> {
        val path = "teams/$teamCode/slabEntries"
        return try {
            val uid = requireUserId()
            require(SyncPreferences.isValidTeamCode(teamCode)) { "Invalid team code" }
            require(entry.width.isFinite() && entry.width > 0.0) { "Width must be > 0" }
            require(entry.height.isFinite() && entry.height > 0.0) { "Height must be > 0" }
            require(entry.slabCount >= 1) { "Slab count must be >= 1" }
            require(entry.manualRate.isFinite() && entry.manualRate > 0.0) { "Rate must be > 0" }
            val payload = entry.toCloudCreateMap(
                teamCode = teamCode,
                userId = uid,
                createdBy = requireUserLabel(),
            )
            slabCol(teamCode).document().set(payload)
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.CREATE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSlabEntry(teamCode: String, docId: String, entry: SlabEntryEntity): Result<Unit> {
        val path = "teams/$teamCode/slabEntries/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            require(entry.width.isFinite() && entry.width > 0.0) { "Width must be > 0" }
            require(entry.height.isFinite() && entry.height > 0.0) { "Height must be > 0" }
            require(entry.slabCount >= 1) { "Slab count must be >= 1" }
            require(entry.manualRate.isFinite() && entry.manualRate > 0.0) { "Rate must be > 0" }
            slabCol(teamCode).document(docId).update(entry.toCloudUpdateMap())
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.UPDATE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSlabEntry(teamCode: String, docId: String): Result<Unit> {
        val path = "teams/$teamCode/slabEntries/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            slabCol(teamCode).document(docId).delete()
                .awaitOrQueued(WRITE_ACK_TIMEOUT_MS, OperationType.DELETE, path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- One-time Local Migration & Backup Restore Batch Uploads ---

    suspend fun uploadLocalEntriesBatch(
        teamCode: String,
        sqftEntries: List<WorkEntryEntity>,
        tonEntries: List<TonEntryEntity>,
        slabEntries: List<SlabEntryEntity>,
    ): Result<Int> {
        val path = "teams/$teamCode"
        return try {
            val uid = requireUserId()
            val createdBy = requireUserLabel()
            require(SyncPreferences.isValidTeamCode(teamCode)) { "Invalid team code" }

            val pendingOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            sqftEntries.forEach { entry ->
                if (entry.sqftLoad > 0.0 && (entry.loadingPlace.isNotBlank() || entry.unloadingPlace.isNotBlank())) {
                    pendingOps.add(
                        sqftCol(teamCode).document() to entry.toCloudCreateMap(teamCode, uid, createdBy)
                    )
                }
            }
            tonEntries.forEach { entry ->
                if (entry.weightTons > 0.0 && entry.ratePerTon > 0.0) {
                    pendingOps.add(
                        tonCol(teamCode).document() to entry.toCloudCreateMap(teamCode, uid, createdBy)
                    )
                }
            }
            slabEntries.forEach { entry ->
                if (entry.width > 0.0 && entry.height > 0.0 && entry.slabCount >= 1 && entry.manualRate > 0.0) {
                    pendingOps.add(
                        slabCol(teamCode).document() to entry.toCloudCreateMap(teamCode, uid, createdBy)
                    )
                }
            }

            pendingOps.chunked(MAX_BATCH_OPS).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit()
                    .awaitOrQueued(BATCH_ACK_TIMEOUT_MS, OperationType.WRITE, path)
            }

            Result.success(pendingOps.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
