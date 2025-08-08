package com.vikas.cloudnotes.data.repository

import com.vikas.cloudnotes.data.model.Note
import com.vikas.cloudnotes.utils.AppLogger
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotesRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    companion object {
        private const val TAG = "NotesRepository"
        private const val COLLECTION_NOTES = "notes"
    }

    init {
        AppLogger.d(TAG, "NotesRepository initialized")
        AppLogger.logDatabase(TAG, "Firestore offline persistence", "Enabling network connection")
        // Enable offline persistence
        firestore.enableNetwork()
    }

    fun getNotes(): Flow<List<Note>> = callbackFlow {
        AppLogger.logMethodEntry(TAG, "getNotes")

        val currentUser = auth.currentUser
        if (currentUser == null) {
            AppLogger.w(TAG, "getNotes called with no authenticated user")
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        AppLogger.logDatabase(TAG, "Setting up notes listener", "userId=${currentUser.uid}")

        val listener = firestore.collection(COLLECTION_NOTES)
            .whereEqualTo("userId", currentUser.uid)
            .whereEqualTo("isDeleted", false)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    AppLogger.e(TAG, "Error listening to notes changes for user ${currentUser.uid}", error)
                    close(error)
                    return@addSnapshotListener
                }

                AppLogger.logDatabase(TAG, "Notes snapshot received", "documentCount=${snapshot?.documents?.size ?: 0}")

                val notes = snapshot?.documents?.mapNotNull { document ->
                    try {
                        val note = document.toObject(Note::class.java)
                        AppLogger.v(TAG, "Parsed note: id=${note?.id}, title='${note?.title?.take(20)}'")
                        note
                    } catch (e: Exception) {
                        AppLogger.e(TAG, "Failed to parse document ${document.id}", e)
                        null
                    }
                } ?: emptyList()

                AppLogger.logDatabase(TAG, "Emitting notes", "count=${notes.size}")
                trySend(notes)
            }

        AppLogger.d(TAG, "Notes listener attached for user ${currentUser.uid}")

        awaitClose {
            AppLogger.d(TAG, "Removing notes listener for user ${currentUser.uid}")
            listener.remove()
        }
    }

    suspend fun createNote(title: String, content: String): Result<Note> {
        AppLogger.logMethodEntry(TAG, "createNote", 
            "titleLength" to title.length,
            "contentLength" to content.length
        )

        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                AppLogger.e(TAG, "createNote failed: User not authenticated")
                return Result.failure(Exception("User not authenticated"))
            }

            AppLogger.logDatabase(TAG, "Creating note", "userId=${currentUser.uid}, title='${title.take(20)}'")

            val note = Note(
                title = title,
                content = content,
                userId = currentUser.uid
            )

            val documentRef = firestore.collection(COLLECTION_NOTES).document()
            AppLogger.d(TAG, "Generated document ID: ${documentRef.id}")

            documentRef.set(note).await()
            AppLogger.logDatabase(TAG, "Note saved to Firestore", "documentId=${documentRef.id}")

            val createdNote = documentRef.get().await().toObject(Note::class.java)
            if (createdNote == null) {
                AppLogger.e(TAG, "Failed to retrieve created note from Firestore")
                return Result.failure(Exception("Failed to create note"))
            }

            AppLogger.logDatabase(TAG, "Note created successfully", "id=${createdNote.id}")
            AppLogger.logMethodExit(TAG, "createNote", "Success: ${createdNote.id}")
            Result.success(createdNote)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error creating note: title='${title.take(20)}'", e)
            Result.failure(e)
        }
    }

    suspend fun updateNote(noteId: String, title: String, content: String): Result<Note> {
        AppLogger.logMethodEntry(TAG, "updateNote",
            "noteId" to noteId,
            "titleLength" to title.length,
            "contentLength" to content.length
        )

        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                AppLogger.e(TAG, "updateNote failed: User not authenticated")
                return Result.failure(Exception("User not authenticated"))
            }

            AppLogger.logDatabase(TAG, "Updating note", "noteId=$noteId, userId=${currentUser.uid}")

            val updates = mapOf(
                "title" to title,
                "content" to content,
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )

            AppLogger.d(TAG, "Update payload prepared: ${updates.keys}")

            firestore.collection(COLLECTION_NOTES).document(noteId).update(updates).await()
            AppLogger.logDatabase(TAG, "Note updated in Firestore", "noteId=$noteId")

            val updatedNote = firestore.collection(COLLECTION_NOTES).document(noteId).get().await()
                .toObject(Note::class.java)

            if (updatedNote == null) {
                AppLogger.e(TAG, "Failed to retrieve updated note from Firestore")
                return Result.failure(Exception("Failed to update note"))
            }

            AppLogger.logDatabase(TAG, "Note update successful", "id=${updatedNote.id}")
            AppLogger.logMethodExit(TAG, "updateNote", "Success: ${updatedNote.id}")
            Result.success(updatedNote)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error updating note: noteId=$noteId", e)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        AppLogger.logMethodEntry(TAG, "deleteNote", "noteId" to noteId)

        return try {
            AppLogger.logDatabase(TAG, "Soft deleting note", "noteId=$noteId")

            val updates = mapOf(
                "isDeleted" to true,
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )

            firestore.collection(COLLECTION_NOTES).document(noteId).update(updates).await()

            AppLogger.logDatabase(TAG, "Note marked as deleted", "noteId=$noteId")
            AppLogger.logMethodExit(TAG, "deleteNote", "Success")
            Result.success(Unit)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error deleting note: noteId=$noteId", e)
            Result.failure(e)
        }
    }

    suspend fun getNote(noteId: String): Result<Note> {
        AppLogger.logMethodEntry(TAG, "getNote", "noteId" to noteId)

        return try {
            AppLogger.logDatabase(TAG, "Fetching single note", "noteId=$noteId")

            val document = firestore.collection(COLLECTION_NOTES).document(noteId).get().await()

            if (!document.exists()) {
                AppLogger.w(TAG, "Note not found in Firestore: noteId=$noteId")
                return Result.failure(Exception("Note not found"))
            }

            val note = document.toObject(Note::class.java)
            if (note == null) {
                AppLogger.e(TAG, "Failed to parse note document: noteId=$noteId")
                return Result.failure(Exception("Note not found"))
            }

            AppLogger.logDatabase(TAG, "Note fetched successfully", "id=${note.id}, title='${note.title.take(20)}'")
            AppLogger.logMethodExit(TAG, "getNote", "Success: ${note.id}")
            Result.success(note)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error fetching note: noteId=$noteId", e)
            Result.failure(e)
        }
    }
}
