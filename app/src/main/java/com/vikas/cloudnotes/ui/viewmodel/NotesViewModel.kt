package com.vikas.cloudnotes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikas.cloudnotes.data.model.Note
import com.vikas.cloudnotes.data.repository.NotesRepository
import com.vikas.cloudnotes.utils.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NotesUiState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class NotesViewModel : ViewModel() {
    private val notesRepository = NotesRepository()

    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    companion object {
        private const val TAG = "NotesViewModel"
    }

    init {
        AppLogger.d(TAG, "NotesViewModel initialized")
        observeNotes()
    }

    private fun observeNotes() {
        AppLogger.logMethodEntry(TAG, "observeNotes")

        viewModelScope.launch {
            AppLogger.d(TAG, "Starting to observe notes from repository")
            _uiState.value = _uiState.value.copy(isLoading = true)

            notesRepository.getNotes().collect { notes ->
                AppLogger.d(TAG, "Notes received from repository: count=${notes.size}")

                if (notes.isNotEmpty()) {
                    AppLogger.v(TAG, "Note titles: ${notes.take(3).map { "'${it.title.take(15)}'" }}")
                }

                _uiState.value = _uiState.value.copy(
                    notes = notes,
                    isLoading = false,
                    errorMessage = null
                )

                AppLogger.d(TAG, "UI state updated with notes")
            }
        }
    }

    fun createNote(title: String, content: String) {
        AppLogger.logMethodEntry(TAG, "createNote",
            "titleLength" to title.length,
            "contentLength" to content.length,
            "hasTitle" to title.isNotBlank(),
            "hasContent" to content.isNotBlank()
        )

        // Enhanced validation with detailed logging
        if (title.isBlank() && content.isBlank()) {
            val errorMsg = "Cannot create empty note"
            AppLogger.w(TAG, "Create note validation failed: $errorMsg")
            AppLogger.logUserAction(TAG, "CreateNote validation error - EmptyNote")
            _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
            return
        }

        AppLogger.logUserAction(TAG, "CreateNote attempt - title: '${title.take(20)}', content: ${content.length} chars")
        AppLogger.d(TAG, "Creating note: title='${title.take(20)}'")

        viewModelScope.launch {
            try {
                AppLogger.d(TAG, "Calling repository to create note")

                notesRepository.createNote(title, content)
                    .onSuccess { note ->
                        AppLogger.d(TAG, "Note created successfully: id=${note.id}")
                        AppLogger.logUserAction(TAG, "CreateNote success - noteId: ${note.id}")
                        AppLogger.logDataOperation(TAG, "Note created", "Note", count = 1, isSuccess = true)
                        // Note will be automatically added to the list via the observer
                    }
                    .onFailure { exception ->
                        val errorMsg = mapNoteErrorToUserMessage(exception, "create")
                        AppLogger.e(TAG, "Failed to create note", exception)
                        AppLogger.logUserAction(TAG, "CreateNote failure - ${exception::class.simpleName}: $errorMsg")
                        AppLogger.logDataOperation(TAG, "Note creation failed", "Note", isSuccess = false)
                        _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                    }
            } catch (e: Exception) {
                val errorMsg = "Unexpected error during note creation: ${e.message}"
                AppLogger.e(TAG, "Unexpected error during note creation", e)
                AppLogger.logUserAction(TAG, "CreateNote unexpected error - ${e::class.simpleName}")
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
            }
        }
    }

    fun updateNote(noteId: String, title: String, content: String) {
        AppLogger.logMethodEntry(TAG, "updateNote",
            "noteId" to noteId,
            "titleLength" to title.length,
            "contentLength" to content.length
        )

        AppLogger.logUserAction(TAG, "UpdateNote attempt - noteId: $noteId, title: '${title.take(20)}'")
        AppLogger.d(TAG, "Updating note: id=$noteId, title='${title.take(20)}'")

        viewModelScope.launch {
            try {
                AppLogger.d(TAG, "Calling repository to update note")

                notesRepository.updateNote(noteId, title, content)
                    .onSuccess { note ->
                        AppLogger.d(TAG, "Note updated successfully: id=${note.id}")
                        AppLogger.logUserAction(TAG, "UpdateNote success - noteId: ${note.id}")
                        AppLogger.logDataOperation(TAG, "Note updated", "Note", count = 1, isSuccess = true)
                        // Note will be automatically updated in the list via the observer
                    }
                    .onFailure { exception ->
                        val errorMsg = mapNoteErrorToUserMessage(exception, "update")
                        AppLogger.e(TAG, "Failed to update note: noteId=$noteId", exception)
                        AppLogger.logUserAction(TAG, "UpdateNote failure - ${exception::class.simpleName}: $errorMsg")
                        AppLogger.logDataOperation(TAG, "Note update failed", "Note", isSuccess = false)
                        _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                    }
            } catch (e: Exception) {
                val errorMsg = "Unexpected error during note update: ${e.message}"
                AppLogger.e(TAG, "Unexpected error during note update", e)
                AppLogger.logUserAction(TAG, "UpdateNote unexpected error - ${e::class.simpleName}")
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
            }
        }
    }

    fun deleteNote(noteId: String) {
        AppLogger.logMethodEntry(TAG, "deleteNote", "noteId" to noteId)

        val noteTitle = _uiState.value.notes.find { it.id == noteId }?.title
        AppLogger.logUserAction(TAG, "DeleteNote attempt - noteId: $noteId, title: '${noteTitle?.take(20)}'")
        AppLogger.d(TAG, "Deleting note: id=$noteId, title='${noteTitle?.take(20)}'")

        viewModelScope.launch {
            try {
                AppLogger.d(TAG, "Calling repository to delete note")

                notesRepository.deleteNote(noteId)
                    .onSuccess {
                        AppLogger.d(TAG, "Note deleted successfully: id=$noteId")
                        AppLogger.logUserAction(TAG, "DeleteNote success - noteId: $noteId")
                        AppLogger.logDataOperation(TAG, "Note deleted", "Note", count = 1, isSuccess = true)
                        // Note will be automatically removed from the list via the observer
                    }
                    .onFailure { exception ->
                        val errorMsg = mapNoteErrorToUserMessage(exception, "delete")
                        AppLogger.e(TAG, "Failed to delete note: noteId=$noteId", exception)
                        AppLogger.logUserAction(TAG, "DeleteNote failure - ${exception::class.simpleName}: $errorMsg")
                        AppLogger.logDataOperation(TAG, "Note deletion failed", "Note", isSuccess = false)
                        _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                    }
            } catch (e: Exception) {
                val errorMsg = "Unexpected error during note deletion: ${e.message}"
                AppLogger.e(TAG, "Unexpected error during note deletion", e)
                AppLogger.logUserAction(TAG, "DeleteNote unexpected error - ${e::class.simpleName}")
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
            }
        }
    }

    private fun mapNoteErrorToUserMessage(exception: Throwable, operation: String): String {
        val userFriendlyMessage = when {
            exception.message?.contains("network", ignoreCase = true) == true -> "Network error. Please check your internet connection and try again."
            exception.message?.contains("permission", ignoreCase = true) == true -> "You don't have permission to $operation this note."
            exception.message?.contains("not found", ignoreCase = true) == true -> "Note not found. It may have been deleted by another device."
            exception.message?.contains("offline", ignoreCase = true) == true -> "You're offline. Changes will sync when connection is restored."
            exception.message?.contains("quota", ignoreCase = true) == true -> "Storage quota exceeded. Please delete some notes to free up space."
            exception.message?.contains("authentication", ignoreCase = true) == true -> "Authentication error. Please sign in again."
            operation == "create" -> "Failed to create note. Please try again."
            operation == "update" -> "Failed to save changes. Please try again."
            operation == "delete" -> "Failed to delete note. Please try again."
            else -> "Failed to $operation note: ${exception.message ?: "Unknown error"}"
        }

        AppLogger.logUserAction(TAG, "Note error mapped - $operation: ${exception::class.simpleName} -> $userFriendlyMessage")
        return userFriendlyMessage
    }

    fun clearError() {
        AppLogger.d(TAG, "Clearing error message")
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun refreshNotes() {
        AppLogger.logMethodEntry(TAG, "refreshNotes")
        AppLogger.d(TAG, "Manual refresh requested")

        // The observer will automatically refresh when the repository updates
        AppLogger.d(TAG, "Notes are automatically refreshed via real-time listener")
    }

    override fun onCleared() {
        super.onCleared()
        AppLogger.d(TAG, "NotesViewModel cleared/destroyed")
    }
}
