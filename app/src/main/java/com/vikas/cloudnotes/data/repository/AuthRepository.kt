package com.vikas.cloudnotes.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.vikas.cloudnotes.utils.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

sealed class AuthState {
    object Loading : AuthState()
    object Unauthenticated : AuthState()
    data class Authenticated(val user: FirebaseUser) : AuthState()
    data class Error(val message: String) : AuthState()
}

data class AuthResult(
    val isSuccess: Boolean,
    val errorMessage: String? = null,
    val user: FirebaseUser? = null
)

class AuthRepository {

    companion object {
        private const val TAG = "AuthRepository"

        // Singleton instance
        @Volatile
        private var INSTANCE: AuthRepository? = null

        fun getInstance(): AuthRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthRepository().also { INSTANCE = it }
            }
        }
    }

    private val firebaseAuth = FirebaseAuth.getInstance()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        // Listen to auth state changes
        firebaseAuth.addAuthStateListener { auth ->
            val user = auth.currentUser
            _authState.value = if (user != null) {
                AppLogger.i(TAG, "User authenticated: ${user.email}")
                AuthState.Authenticated(user)
            } else {
                AppLogger.i(TAG, "User not authenticated")
                AuthState.Unauthenticated
            }
        }
    }

    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    val isUserSignedIn: Boolean
        get() = currentUser != null

    suspend fun signInWithEmailAndPassword(email: String, password: String): AuthResult {
        return try {
            AppLogger.d(TAG, "Attempting to sign in user: $email")
            _authState.value = AuthState.Loading

            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val user = result.user

            if (user != null) {
                AppLogger.i(TAG, "✅ Sign in successful for user: ${user.email}")
                AuthResult(isSuccess = true, user = user)
            } else {
                AppLogger.e(TAG, "❌ Sign in failed: User is null")
                _authState.value = AuthState.Error("Sign in failed")
                AuthResult(isSuccess = false, errorMessage = "Sign in failed")
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Sign in failed", e)
            _authState.value = AuthState.Error(e.message ?: "Sign in failed")
            AuthResult(isSuccess = false, errorMessage = e.message)
        }
    }

    suspend fun createUserWithEmailAndPassword(
        email: String,
        password: String,
        displayName: String? = null
    ): AuthResult {
        return try {
            AppLogger.d(TAG, "Attempting to create user: $email")
            _authState.value = AuthState.Loading

            // Add timeout wrapper for better network error handling
            val result = withTimeout(30000L) { // 30 second timeout
                firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            }
            val user = result.user

            if (user != null) {
                // Update display name if provided
                displayName?.let { name ->
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()

                    // Also add timeout for profile update
                    withTimeout(15000L) { // 15 second timeout
                        user.updateProfile(profileUpdates).await()
                    }
                    AppLogger.d(TAG, "Display name updated to: $name")
                }

                AppLogger.i(TAG, "✅ Account created successfully for user: ${user.email}")
                AuthResult(isSuccess = true, user = user)
            } else {
                AppLogger.e(TAG, "❌ Account creation failed: User is null")
                _authState.value = AuthState.Error("Account creation failed")
                AuthResult(isSuccess = false, errorMessage = "Account creation failed")
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            AppLogger.e(TAG, "❌ Account creation timed out", e)
            _authState.value = AuthState.Error("Request timed out")
            AuthResult(isSuccess = false, errorMessage = "Request timed out. Please check your internet connection and try again.")
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Account creation failed", e)
            _authState.value = AuthState.Error(e.message ?: "Account creation failed")
            AuthResult(isSuccess = false, errorMessage = e.message)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): AuthResult {
        return try {
            AppLogger.d(TAG, "Sending password reset email to: $email")
            firebaseAuth.sendPasswordResetEmail(email).await()
            AppLogger.i(TAG, "✅ Password reset email sent to: $email")
            AuthResult(isSuccess = true)
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Failed to send password reset email", e)
            AuthResult(isSuccess = false, errorMessage = e.message)
        }
    }

    suspend fun updateUserProfile(displayName: String? = null): AuthResult {
        return try {
            val user = currentUser ?: return AuthResult(
                isSuccess = false,
                errorMessage = "No user signed in"
            )

            val profileUpdates = UserProfileChangeRequest.Builder()
                .apply { displayName?.let { setDisplayName(it) } }
                .build()

            user.updateProfile(profileUpdates).await()
            AppLogger.i(TAG, "✅ User profile updated")
            AuthResult(isSuccess = true, user = user)
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Failed to update user profile", e)
            AuthResult(isSuccess = false, errorMessage = e.message)
        }
    }

    suspend fun deleteAccount(): AuthResult {
        return try {
            val user = currentUser ?: return AuthResult(
                isSuccess = false,
                errorMessage = "No user signed in"
            )

            AppLogger.d(TAG, "Deleting account for user: ${user.email}")
            user.delete().await()
            AppLogger.i(TAG, "✅ Account deleted successfully")
            AuthResult(isSuccess = true)
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Failed to delete account", e)
            AuthResult(isSuccess = false, errorMessage = e.message)
        }
    }

    fun signOut() {
        try {
            AppLogger.d(TAG, "Signing out user: ${currentUser?.email}")
            firebaseAuth.signOut()
            AppLogger.i(TAG, "✅ User signed out successfully")
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Error during sign out", e)
        }
    }

    fun getCurrentUserEmail(): String? = currentUser?.email

    fun getCurrentUserDisplayName(): String? = currentUser?.displayName

    fun isEmailVerified(): Boolean = currentUser?.isEmailVerified == true

    suspend fun sendEmailVerification(): AuthResult {
        return try {
            val user = currentUser ?: return AuthResult(
                isSuccess = false,
                errorMessage = "No user signed in"
            )

            user.sendEmailVerification().await()
            AppLogger.i(TAG, "✅ Email verification sent")
            AuthResult(isSuccess = true)
        } catch (e: Exception) {
            AppLogger.e(TAG, "❌ Failed to send email verification", e)
            AuthResult(isSuccess = false, errorMessage = e.message)
        }
    }
}
