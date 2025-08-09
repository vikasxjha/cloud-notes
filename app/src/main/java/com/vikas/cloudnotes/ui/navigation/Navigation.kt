package com.vikas.cloudnotes.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.vikas.cloudnotes.ui.auth.AuthScreen
import com.vikas.cloudnotes.ui.screens.NoteDetailScreen
import com.vikas.cloudnotes.ui.screens.NotesListScreen
import com.vikas.cloudnotes.ui.screens.DocumentScanScreen

sealed class Screen(val route: String) {
    object Auth : Screen("auth")
    object NotesList : Screen("notes_list")
    object NoteDetail : Screen("note_detail/{noteId}") {
        fun createRoute(noteId: String = "new") = "note_detail/$noteId"
    }
    object DocumentScan : Screen("document_scan")
}

@Composable
fun CloudNotesNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Auth.route
) {
    // State to hold extracted text from OCR
    val extractedTextState = remember { mutableStateOf<String?>(null) }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Auth.route) {
            AuthScreen(
                onNavigateToNotes = {
                    navController.navigate(Screen.NotesList.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.NotesList.route) {
            NotesListScreen(
                onNavigateToAuth = {
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(Screen.NotesList.route) { inclusive = true }
                    }
                },
                onNavigateToNote = { noteId ->
                    navController.navigate(Screen.NoteDetail.createRoute(noteId))
                },
                onCreateNote = {
                    navController.navigate(Screen.NoteDetail.createRoute())
                },
                onScanDocument = {
                    navController.navigate(Screen.DocumentScan.route)
                }
            )
        }

        composable(Screen.NoteDetail.route) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId") ?: "new"
            NoteDetailScreen(
                noteId = noteId,
                extractedText = extractedTextState.value,
                onNavigateBack = {
                    extractedTextState.value = null // Clear extracted text when navigating back
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.DocumentScan.route) {
            DocumentScanScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToNewNote = { text ->
                    extractedTextState.value = text // Store the extracted text
                    navController.navigate(Screen.NoteDetail.createRoute()) {
                        popUpTo(Screen.NotesList.route)
                    }
                }
            )
        }
    }
}
