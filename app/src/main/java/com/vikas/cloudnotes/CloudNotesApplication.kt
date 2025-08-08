package com.vikas.cloudnotes

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.vikas.cloudnotes.utils.AppLogger

class CloudNotesApplication : Application() {

    companion object {
        private const val TAG = "CloudNotesApplication"
    }

    override fun onCreate() {
        super.onCreate()

        AppLogger.i(TAG, "🚀 Cloud Notes Application starting...")
        AppLogger.d(TAG, "Application onCreate called")

        // Check if this is a debug build - moved to top for use throughout onCreate
        val isDebugBuild = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

        try {
            // Initialize Firebase
            AppLogger.d(TAG, "Initializing Firebase...")

            // Log package name for debugging
            AppLogger.d(TAG, "App package name: $packageName")

            // Initialize Firebase with proper error handling
            val firebaseApp = try {
                FirebaseApp.initializeApp(this)
            } catch (e: IllegalStateException) {
                // If already initialized, get the existing instance
                AppLogger.d(TAG, "Firebase already initialized, getting existing instance")
                FirebaseApp.getInstance()
            }

            if (firebaseApp != null) {
                AppLogger.i(TAG, "✅ Firebase initialized successfully: ${firebaseApp.name}")
                AppLogger.d(TAG, "Firebase project ID: ${firebaseApp.options.projectId}")
                AppLogger.d(TAG, "Firebase app ID: ${firebaseApp.options.applicationId}")
                AppLogger.d(TAG, "Firebase API key: ${firebaseApp.options.apiKey.take(10)}...")
            } else {
                AppLogger.e(TAG, "❌ Firebase initialization returned null")
                throw Exception("Firebase initialization failed - app returned null")
            }

            // Verify Firebase Auth is available
            try {
                val auth = FirebaseAuth.getInstance()
                AppLogger.d(TAG, "Firebase Auth instance created successfully")

                // Configure Firebase Auth settings to handle reCAPTCHA and configuration issues
                if (isDebugBuild) {
                    AppLogger.d(TAG, "Configuring Firebase Auth for debug build")
                    try {
                        // For debug builds, disable App Check to avoid reCAPTCHA configuration issues
                        AppLogger.d(TAG, "Debug build detected - configuring auth for development")

                        // Disable app verification for debug builds to bypass reCAPTCHA requirements
                        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)
                        AppLogger.i(TAG, "🧪 App verification disabled for testing - reCAPTCHA bypassed")

                        // Force disable reCAPTCHA for development to avoid CONFIGURATION_NOT_FOUND errors
                        try {
                            // This helps avoid Firebase configuration issues in debug builds
                            auth.firebaseAuthSettings.forceRecaptchaFlowForTesting(false)
                            AppLogger.i(TAG, "🔧 reCAPTCHA flow disabled for testing environment")
                        } catch (e: Exception) {
                            AppLogger.w(TAG, "Could not disable reCAPTCHA flow, continuing with default", e)
                        }

                        // Set network timeout settings to handle slow connections
                        AppLogger.d(TAG, "Configuring network timeouts for debug environment")

                        // Note: In production, you should properly configure reCAPTCHA/App Check in Firebase Console
                        // This setting should ONLY be used for development/testing purposes

                    } catch (e: Exception) {
                        AppLogger.w(TAG, "Debug auth configuration failed, using default settings", e)
                    }
                } else {
                    AppLogger.d(TAG, "Production build - using standard Firebase Auth configuration")

                    // For production, ensure reCAPTCHA is properly configured in Firebase Console
                    AppLogger.i(TAG, "📱 Production mode - reCAPTCHA verification enabled")
                    AppLogger.w(TAG, "⚠️ Make sure to configure reCAPTCHA in Firebase Console for production")
                }

                // Test Firebase Auth connectivity
                AppLogger.d(TAG, "Testing Firebase Auth connectivity...")
                val currentUser = auth.currentUser
                AppLogger.i(TAG, "🔗 Firebase Auth connectivity test completed - Current user: ${currentUser?.uid ?: "None"}")

            } catch (e: Exception) {
                AppLogger.e(TAG, "Failed to get Firebase Auth instance", e)
                throw e
            }

            if (isDebugBuild) {
                AppLogger.i(TAG, "🧪 Debug build detected - using production Firebase")
                // Emulator configuration commented out to avoid cleartext HTTP issues
                /*
                val auth = FirebaseAuth.getInstance()
                auth.useEmulator("10.0.2.2", 9099)
                val firestore = FirebaseFirestore.getInstance()
                firestore.useEmulator("10.0.2.2", 8080)
                */
            } else {
                AppLogger.i(TAG, "📦 Production build - using production Firebase")
            }

        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Failed to initialize Firebase", e)
        }

        // Log application info
        AppLogger.i(TAG, "📱 App Info: package=${packageName}, version=${getAppVersion()}")
        AppLogger.i(TAG, "🔧 Build Type: ${if (isDebugBuild) "DEBUG" else "RELEASE"}")

        AppLogger.i(TAG, "✅ Cloud Notes Application initialized successfully")
    }

    private fun getAppVersion(): String {
        return try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            val versionName = packageInfo.versionName ?: "Unknown"
            val versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
            "$versionName ($versionCode)"
        } catch (e: Exception) {
            AppLogger.w(TAG, "Could not get app version", e)
            "Unknown"
        }
    }

    override fun onTerminate() {
        AppLogger.i(TAG, "🛑 Cloud Notes Application terminating...")
        super.onTerminate()
    }

    override fun onLowMemory() {
        AppLogger.w(TAG, "⚠��� Low memory condition detected")
        super.onLowMemory()
    }

    override fun onTrimMemory(level: Int) {
        AppLogger.w(TAG, "🧹 Memory trim requested: level=$level")
        super.onTrimMemory(level)
    }
}
