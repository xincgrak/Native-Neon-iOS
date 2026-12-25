package com.example.data

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await

class CloudSaveRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        firestore = FirebaseFirestore.getInstance(
            context.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw FirebaseFirestoreException(
                "Google account must be signed in for cloud save",
                FirebaseFirestoreException.Code.UNAUTHENTICATED
            )
        }
        return uid
    }

    private fun saveDocPath(uid: String): String =
        "users/$uid/cloud_saves/${CloudSaveMapper.PRIMARY_SAVE_ID}"

    private fun saveDocRef(uid: String) =
        firestore.collection("users")
            .document(uid)
            .collection("cloud_saves")
            .document(CloudSaveMapper.PRIMARY_SAVE_ID)

    private fun currentDeviceLabel(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        return listOf(manufacturer, model)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .take(80)
            .ifBlank { "Android Device" }
    }

    suspend fun uploadSave(snapshot: GameProfileSnapshot): Result<CloudSaveMetadata> {
        val path = auth.currentUser?.uid?.let { saveDocPath(it) }
        return try {
            val uid = requireUserId()
            val docRef = saveDocRef(uid)
            val label = currentDeviceLabel()
            firestore.runTransaction { tx ->
                val existing = tx.get(docRef)
                if (!existing.exists()) {
                    tx.set(docRef, CloudSaveMapper.toCreateMap(uid, snapshot, label))
                } else {
                    tx.update(docRef, CloudSaveMapper.toUpdateMap(uid, snapshot, label))
                }
            }.await()

            Result.success(
                CloudSaveMetadata(
                    deviceLabel = label,
                    updatedAtMs = System.currentTimeMillis(),
                    totalKills = snapshot.totalKills,
                    totalRuns = snapshot.totalRuns,
                    coins = snapshot.coins,
                    gems = snapshot.gems
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchCloudSave(): Result<CloudSaveRecord?> {
        val path = auth.currentUser?.uid?.let { saveDocPath(it) }
        return try {
            val uid = requireUserId()
            val doc = saveDocRef(uid).get().await()
            val record = CloudSaveMapper.fromDocumentSnapshot(doc, uid)
            if (record?.syncMismatch == true) {
                Result.failure(SecurityException("Cloud backup verification failed."))
            } else {
                Result.success(record)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudSave(): Result<Unit> {
        val path = auth.currentUser?.uid?.let { saveDocPath(it) }
        return try {
            val uid = requireUserId()
            saveDocRef(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCloudMetadata(): Flow<Result<CloudSaveMetadata?>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(Result.success(null))
            close()
            return@callbackFlow
        }
        val path = saveDocPath(uid)
        val listener = saveDocRef(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                trySend(Result.failure(error))
                return@addSnapshotListener
            }
            val meta = snapshot?.let { CloudSaveMapper.fromDocumentSnapshot(it, uid)?.metadata }
            trySend(Result.success(meta))
        }
        awaitClose { listener.remove() }
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError != null) {
            emit(Result.failure(firestoreError))
        } else if (error is CancellationException) {
            throw error
        } else {
            emit(Result.failure(error))
        }
    }
}
