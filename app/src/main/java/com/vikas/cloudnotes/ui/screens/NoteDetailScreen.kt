package com.vikas.cloudnotes.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vikas.cloudnotes.data.repository.NotesRepository
import com.vikas.cloudnotes.ui.components.RichTextEditor
import com.vikas.cloudnotes.ui.components.rememberRichTextState
import com.vikas.cloudnotes.ui.viewmodel.NotesViewModel
import com.vikas.cloudnotes.utils.ExportUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    noteId: String,
    onNavigateBack: () -> Unit,
    extractedText: String? = null,
    notesViewModel: NotesViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notesRepository = remember { NotesRepository() }

    var title by remember { mutableStateOf("") }
    val richTextState = rememberRichTextState()
    var isLoading by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showExportMenu by remember { mutableStateOf(false) }

    val isNewNote = noteId == "new"

    // Handle extracted text from OCR
    LaunchedEffect(extractedText) {
        if (extractedText != null && isNewNote) {
            title = "Scanned Document"
            richTextState.value = richTextState.value.setPlainText(extractedText)
        }
    }

    // Load existing note if editing
    LaunchedEffect(noteId) {
        if (!isNewNote) {
            isLoading = true
            notesRepository.getNote(noteId)
                .onSuccess { note ->
                    title = note.title
                    richTextState.value = richTextState.value.setPlainText(note.content)
                    isLoading = false
                }
                .onFailure { exception ->
                    errorMessage = exception.message
                    isLoading = false
                }
        }
    }

    fun saveNote() {
        scope.launch {
            isSaving = true
            val content = richTextState.value.toPlainText()

            try {
                if (isNewNote) {
                    notesRepository.createNote(title, content)
                        .onSuccess {
                            onNavigateBack()
                        }
                        .onFailure { exception ->
                            errorMessage = exception.message
                        }
                } else {
                    notesRepository.updateNote(noteId, title, content)
                        .onSuccess {
                            onNavigateBack()
                        }
                        .onFailure { exception ->
                            errorMessage = exception.message
                        }
                }
            } finally {
                isSaving = false
            }
        }
    }

    fun exportNote(format: String) {
        scope.launch {
            val content = richTextState.value.toPlainText()
            when (format) {
                "pdf" -> {
                    ExportUtils.exportNoteToPdf(context, title, content)
                        .onFailure { errorMessage = "Failed to export PDF: ${it.message}" }
                }
                "txt" -> {
                    ExportUtils.exportNoteToText(context, title, content)
                        .onFailure { errorMessage = "Failed to export text: ${it.message}" }
                }
            }
            showExportMenu = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNewNote) "New Note" else "Edit Note") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Save button
                    IconButton(
                        onClick = { saveNote() },
                        enabled = !isSaving && (title.isNotBlank() || richTextState.value.toPlainText().isNotEmpty())
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Save"
                            )
                        }
                    }

                    // Export menu
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            enabled = title.isNotBlank() || richTextState.value.toPlainText().isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Export options"
                            )
                        }

                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export as PDF") },
                                onClick = { exportNote("pdf") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.FileDownload,
                                        contentDescription = null
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as Text") },
                                onClick = { exportNote("txt") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.FileDownload,
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                // Title field
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Rich text formatting toolbar
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Bold button
                        IconButton(
                            onClick = {
                                richTextState.value = richTextState.value.toggleBold()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatBold,
                                contentDescription = "Bold",
                                tint = if (richTextState.value.isBold)
                                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Italic button
                        IconButton(
                            onClick = {
                                richTextState.value = richTextState.value.toggleItalic()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatItalic,
                                contentDescription = "Italic",
                                tint = if (richTextState.value.isItalic)
                                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Underline button
                        IconButton(
                            onClick = {
                                richTextState.value = richTextState.value.toggleUnderline()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatUnderlined,
                                contentDescription = "Underline",
                                tint = if (richTextState.value.isUnderline)
                                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Rich text editor
                Card(
                    modifier = Modifier.weight(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    RichTextEditor(
                        state = richTextState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        placeholder = {
                            Text(
                                "Start writing your note...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }
        }
    }

    // Show error message
    errorMessage?.let { error ->
        LaunchedEffect(error) {
            // You can show a snackbar here
            errorMessage = null
        }
    }
}
