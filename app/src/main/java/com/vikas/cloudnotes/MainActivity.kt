package com.vikas.cloudnotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.vikas.cloudnotes.data.preferences.ThemeDataStore
import com.vikas.cloudnotes.ui.navigation.CloudNotesNavGraph
import com.vikas.cloudnotes.ui.navigation.Screen
import com.vikas.cloudnotes.ui.theme.CloudNotesTheme
import com.vikas.cloudnotes.utils.AppLogger
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppLogger.logLifecycle(TAG, "onCreate")
        AppLogger.i(TAG, "🏠 MainActivity starting...")

        enableEdgeToEdge()

        try {
            setContent {
                val themeDataStore = ThemeDataStore(this)
                val isDarkTheme by themeDataStore.isDarkTheme.collectAsStateWithLifecycle(
                    initialValue = false
                )

                CloudNotesTheme(darkTheme = isDarkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val navController = rememberNavController()

                        // Check authentication state and navigate accordingly
                        val currentUser = FirebaseAuth.getInstance().currentUser
                        val startDestination = if (currentUser != null) {
                            AppLogger.i(TAG, "User already authenticated: ${currentUser.email}")
                            Screen.NotesList.route
                        } else {
                            AppLogger.i(TAG, "User not authenticated, showing auth screen")
                            Screen.Auth.route
                        }

                        CloudNotesNavGraph(
                            navController = navController,
                            startDestination = startDestination
                        )
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Error setting up MainActivity", e)
        }
    }

    override fun onStart() {
        super.onStart()
        AppLogger.logLifecycle(TAG, "onStart")
    }

    override fun onResume() {
        super.onResume()
        AppLogger.logLifecycle(TAG, "onResume")
    }

    override fun onPause() {
        super.onPause()
        AppLogger.logLifecycle(TAG, "onPause")
    }

    override fun onStop() {
        super.onStop()
        AppLogger.logLifecycle(TAG, "onStop")
    }

    override fun onDestroy() {
        super.onDestroy()
        AppLogger.logLifecycle(TAG, "onDestroy")
    }
}
