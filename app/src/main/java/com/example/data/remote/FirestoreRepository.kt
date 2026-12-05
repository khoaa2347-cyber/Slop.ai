package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiChatMode
import com.example.data.model.ChatMessageDoc
import com.example.data.model.ChatSessionDoc
import com.example.data.model.Citation
import com.example.data.model.MessageModeTag
import com.example.data.model.StudyNoteDoc
import com.example.data.model.StudySubject
import com.example.data.model.UiChatMessage
import com.example.data.model.UiChatSession
import com.example.data.model.UiStudyNote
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

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) {
            "Người dùng cần đăng nhập Google trước khi truy cập Firestore."
        }
        return uid
    }

    private fun chatsRef(uid: String) =
        db.collection("users").document(uid).collection("chats")

    private fun messagesRef(uid: String, chatId: String) =
        chatsRef(uid).document(chatId).collection("messages")

    private fun notesRef(uid: String) =
        db.collection("users").document(uid).collection("notes")

    // ==================== CHATS ====================

    fun observeChats(uid: String): Flow<List<UiChatSession>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/chats"
        emitAll(
            chatsRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toUi() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createChat(title: String, mode: AiChatMode, preview: String = ""): Result<String> {
        var docPath = "users/unauthenticated/chats"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().ifBlank { "Cuộc trò chuyện mới" }.take(120)
            val safePreview = preview.trim().take(240)
            val docRef = chatsRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "mode" to mode.name,
                "lastMessagePreview" to safePreview,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateChatPreview(
        chatId: String,
        title: String,
        preview: String,
        mode: AiChatMode,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/chats/$chatId"
        return try {
            val uid = requireUserId()
            require(chatId.isNotBlank())
            val docRef = chatsRef(uid).document(chatId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Cuộc trò chuyện mới" }.take(120),
                    "lastMessagePreview" to preview.trim().take(240),
                    "mode" to mode.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChat(chatId: String): Result<Unit> {
        var docPath = "users/unauthenticated/chats/$chatId"
        return try {
            val uid = requireUserId()
            require(chatId.isNotBlank())
            docPath = "users/$uid/chats/$chatId"
            // Delete child messages in chunks to avoid orphans
            val msgSnap = messagesRef(uid, chatId).get().await()
            if (!msgSnap.isEmpty) {
                val batch = db.batch()
                msgSnap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            chatsRef(uid).document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ==================== MESSAGES ====================

    fun observeMessages(uid: String, chatId: String): Flow<List<UiChatMessage>> = flow {
        if (uid.isBlank() || chatId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            messagesRef(uid, chatId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toUi() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMessage(
        chatId: String,
        role: String,
        text: String,
        modeTag: MessageModeTag,
        citations: List<Citation> = emptyList(),
        attachmentLabel: String? = null,
    ): Result<String> {
        var docPath = "users/unauthenticated/chats/$chatId/messages"
        return try {
            val uid = requireUserId()
            require(chatId.isNotBlank())
            val safeText = text.trim().ifBlank { "(Trống)" }.take(32000)
            val docRef = messagesRef(uid, chatId).document()
            docPath = docRef.path

            val boundedCitations = citations.take(10)
            val rawMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to if (role == "model") "model" else "user",
                "text" to safeText,
                "modeTag" to modeTag.name,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (boundedCitations.isNotEmpty()) {
                rawMap["citationTitles"] = boundedCitations.map { it.title.take(160) }
                rawMap["citationUrls"] = boundedCitations.map { it.url.take(500) }
            }
            if (!attachmentLabel.isNullOrBlank()) {
                rawMap["attachmentLabel"] = attachmentLabel.trim().take(160)
            }
            docRef.set(rawMap.filterValues { it != null }).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // ==================== STUDY NOTES ====================

    fun observeNotes(uid: String): Flow<List<UiStudyNote>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/notes"
        emitAll(
            notesRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyNoteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toUi() }
                        .sortedByDescending { it.pinned }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createNote(
        title: String,
        content: String,
        subject: StudySubject,
        pinned: Boolean = false,
    ): Result<String> {
        var docPath = "users/unauthenticated/notes"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().ifBlank { "Ghi chú học tập" }.take(160)
            val safeContent = content.trim().ifBlank { " " }.take(20000)
            val docRef = notesRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "content" to safeContent,
                "subject" to subject.name,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateNote(
        noteId: String,
        title: String,
        content: String,
        subject: StudySubject,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = notesRef(uid).document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Ghi chú học tập" }.take(160),
                    "content" to content.trim().ifBlank { " " }.take(20000),
                    "subject" to subject.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleNotePin(noteId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = notesRef(uid).document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/unauthenticated/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = notesRef(uid).document(noteId)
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
