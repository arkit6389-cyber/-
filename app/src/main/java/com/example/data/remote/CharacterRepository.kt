package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.CharacterSave
import com.example.data.model.HERO_DOC_ID
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CharacterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun heroDocRef(userId: String): DocumentReference =
        db.collection("users").document(userId).collection("characters").document(HERO_DOC_ID)

    fun observeHero(userId: String): Flow<CharacterSave?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val docRef = heroDocRef(uid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot -> CharacterSave.fromSnapshot(snapshot) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveHero(userId: String, hero: CharacterSave, forceCheckExists: Boolean = false): Result<Unit> {
        var docPath = "users/$userId/characters/$HERO_DOC_ID"
        var op = OperationType.WRITE
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = heroDocRef(uid)
            docPath = docRef.path
            val shouldUpdate = if (hero.createdAt != null && !forceCheckExists) {
                true
            } else {
                docRef.get().await().exists()
            }
            if (shouldUpdate) {
                op = OperationType.UPDATE
                docRef.update(hero.toUpdateMap()).await()
            } else {
                op = OperationType.CREATE
                docRef.set(hero.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHero(userId: String): Result<Unit> {
        var docPath = "users/$userId/characters/$HERO_DOC_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            val docRef = heroDocRef(uid)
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
}
