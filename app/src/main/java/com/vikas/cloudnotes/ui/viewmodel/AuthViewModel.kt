package com.vikas.cloudnotes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikas.cloudnotes.data.model.User
import com.vikas.cloudnotes.data.repository.AuthRepository
import com.vikas.cloudnotes.data.repository.AuthState
import com.vikas.cloudnotes.utils.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val errorMessage: String? = null
)

class AuthViewModel : ViewModel() {
    private val authRepository = AuthRepository.getInstance()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    companion object {
        private const val TAG = "AuthViewModel"
    }

    init {
        AppLogger.d(TAG, "AuthViewModel initialized")
        observeAuthState()
    }

    private fun observeAuthState() {
        AppLogger.logMethodEntry(TAG, "observeAuthState")

        viewModelScope.launch {
            AppLogger.d(TAG, "Starting to collect auth state from repository")

            authRepository.authState.collect { authState ->
                AppLogger.logAuth(TAG, "Auth state received", "state=${authState::class.simpleName}")

                when (authState) {
                    is AuthState.Authenticated -> {
                        val user = User(
                            uid = authState.user.uid,
                            email = authState.user.email ?: "",
                            displayName = authState.user.displayName ?: ""
                        )
                        _uiState.value = _uiState.value.copy(
                            user = user,
                            isLoading = false,
                            errorMessage = null
                        )
                        AppLogger.d(TAG, "UI state updated with authenticated user: ${user.uid}")
                    }
                    is AuthState.Unauthenticated -> {
                        _uiState.value = _uiState.value.copy(
                            user = null,
                            isLoading = false,
                            errorMessage = null
                        )
                        AppLogger.d(TAG, "UI state updated - user unauthenticated")
                    }
                    is AuthState.Loading -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = true,
                            errorMessage = null
                        )
                        AppLogger.d(TAG, "UI state updated - auth loading")
                    }
                    is AuthState.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = authState.message
                        )
                        AppLogger.d(TAG, "UI state updated with auth error: ${authState.message}")
                    }
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        AppLogger.logMethodEntry(TAG, "signIn",
            "email" to email,
            "hasPassword" to password.isNotEmpty()
        )

        // Enhanced validation with detailed logging
        when {
            email.isBlank() -> {
                val errorMsg = "Email cannot be empty"
                AppLogger.w(TAG, "Sign in validation failed: $errorMsg")
                AppLogger.logUserAction(TAG, "SignIn validation error - EmptyEmail")
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                return
            }
            password.isBlank() -> {
                val errorMsg = "Password cannot be empty"
                AppLogger.w(TAG, "Sign in validation failed: $errorMsg")
                AppLogger.logUserAction(TAG, "SignIn validation error - EmptyPassword")
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                return
            }
        }

        AppLogger.logAuth(TAG, "Starting sign in process", "email=$email")
        AppLogger.logUserAction(TAG, "SignIn attempt - ${email.substringBefore("@")}@***")

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            AppLogger.d(TAG, "UI state set to loading")

            val result = authRepository.signInWithEmailAndPassword(email, password)

            if (result.isSuccess) {
                AppLogger.logAuth(TAG, "Sign in successful", "userId=${result.user?.uid}")
                AppLogger.logUserAction(TAG, "SignIn success - User: ${result.user?.uid}")
                // Note: The user state will be updated automatically through authState flow
            } else {
                val errorMsg = result.errorMessage ?: "Sign in failed"
                AppLogger.e(TAG, "Sign in failed: $errorMsg")
                AppLogger.logUserAction(TAG, "SignIn failure: $errorMsg")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = errorMsg
                )
                AppLogger.d(TAG, "UI state updated with sign in error")
            }
        }
    }

    fun signUp(email: String, password: String, confirmPassword: String = "", displayName: String = "") {
        AppLogger.logMethodEntry(TAG, "signUp",
            "email" to email,
            "passwordLength" to password.length,
            "hasDisplayName" to displayName.isNotBlank(),
            "hasConfirmPassword" to confirmPassword.isNotBlank()
        )

        // Enhanced validation with detailed error logging
        val validationResult = validateSignUpInput(email, password, confirmPassword)
        if (validationResult != null) {
            AppLogger.w(TAG, "Sign up validation failed: $validationResult")
            AppLogger.logUserAction(TAG, "SignUp validation error - ${getValidationErrorType(validationResult)}")
            _uiState.value = _uiState.value.copy(errorMessage = validationResult)
            return
        }

        AppLogger.logAuth(TAG, "Starting sign up process", "email=$email, displayName=$displayName")
        AppLogger.logUserAction(TAG, "SignUp attempt - ${email.substringBefore("@")}@***, strength: ${getPasswordStrength(password)}")

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            AppLogger.d(TAG, "UI state set to loading for sign up")

            // Add retry mechanism for network issues
            var retryCount = 0
            val maxRetries = 2
            var lastException: Exception? = null

            while (retryCount <= maxRetries) {
                try {
                    AppLogger.d(TAG, "Sign up attempt ${retryCount + 1}/${maxRetries + 1}")

                    val result = authRepository.createUserWithEmailAndPassword(email, password, displayName)

                    if (result.isSuccess) {
                        AppLogger.logAuth(TAG, "Sign up successful", "userId=${result.user?.uid}")
                        AppLogger.logUserAction(TAG, "SignUp success - User: ${result.user?.uid}, hasDisplayName: ${result.user?.displayName?.isNotBlank()}")
                        // Note: The user state will be updated automatically through authState flow
                        return@launch // Success - exit the function
                    } else {
                        // If it's a network error, retry; otherwise, show error immediately
                        if (result.errorMessage?.contains("network", ignoreCase = true) == true && retryCount < maxRetries) {
                            AppLogger.w(TAG, "Network error on attempt ${retryCount + 1}, retrying...")
                            retryCount++
                            kotlinx.coroutines.delay(1000L * retryCount) // Exponential backoff
                            continue
                        } else {
                            val errorMsg = mapAuthErrorToUserMessage(result.errorMessage)
                            AppLogger.e(TAG, "Sign up failed: ${result.errorMessage}")
                            AppLogger.logUserAction(TAG, "SignUp failure: $errorMsg")
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = errorMsg
                            )
                            AppLogger.d(TAG, "UI state updated with sign up error")
                            return@launch
                        }
                    }
                } catch (e: Exception) {
                    lastException = e
                    AppLogger.e(TAG, "Sign up exception on attempt ${retryCount + 1}: ${e.message}", e)

                    // Check if it's a network-related exception that we should retry
                    val isNetworkError = e.message?.let { msg ->
                        msg.contains("network", ignoreCase = true) ||
                        msg.contains("timeout", ignoreCase = true) ||
                        msg.contains("connection", ignoreCase = true) ||
                        msg.contains("RecaptchaAction", ignoreCase = true)
                    } ?: false

                    if (isNetworkError && retryCount < maxRetries) {
                        AppLogger.w(TAG, "Network exception on attempt ${retryCount + 1}, retrying...")
                        retryCount++
                        kotlinx.coroutines.delay(1000L * retryCount) // Exponential backoff
                        continue
                    } else {
                        // Final failure
                        val errorMsg = if (isNetworkError) {
                            "Connection problems detected. Please check your internet connection and try again. If the problem persists, try restarting the app."
                        } else {
                            mapAuthErrorToUserMessage(e.message)
                        }

                        AppLogger.logUserAction(TAG, "SignUp final failure after ${retryCount + 1} attempts: $errorMsg")
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = errorMsg
                        )
                        return@launch
                    }
                }
            }

            // If we get here, all retries failed
            val errorMsg = "Account creation failed after multiple attempts. Please check your internet connection and try again later."
            AppLogger.e(TAG, "All sign up attempts failed", lastException)
            AppLogger.logUserAction(TAG, "SignUp all attempts failed: $errorMsg")
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = errorMsg
            )
        }
    }

    private fun validateSignUpInput(email: String, password: String, confirmPassword: String): String? {
        return when {
            email.isBlank() -> "Email cannot be empty"
            password.isBlank() -> "Password cannot be empty"
            password.length < 6 -> "Password must be at least 6 characters long"
            confirmPassword.isNotBlank() && password != confirmPassword -> "Passwords do not match"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Please enter a valid email address"
            !isPasswordStrong(password) -> "Password should contain at least one letter, one number, and be 8+ characters"
            else -> null
        }
    }

    private fun getValidationErrorType(errorMessage: String): String {
        return when {
            errorMessage.contains("email", ignoreCase = true) && errorMessage.contains("empty") -> "EmptyEmail"
            errorMessage.contains("email", ignoreCase = true) && errorMessage.contains("valid") -> "InvalidEmail"
            errorMessage.contains("password", ignoreCase = true) && errorMessage.contains("empty") -> "EmptyPassword"
            errorMessage.contains("password", ignoreCase = true) && errorMessage.contains("characters") -> "ShortPassword"
            errorMessage.contains("password", ignoreCase = true) && errorMessage.contains("letter") -> "WeakPassword"
            errorMessage.contains("match") -> "PasswordMismatch"
            else -> "Unknown"
        }
    }

    private fun getPasswordStrength(password: String): String {
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }

        return when {
            password.length >= 12 && hasLetter && hasDigit && hasSpecial -> "Strong"
            password.length >= 8 && hasLetter && hasDigit -> "Medium"
            password.length >= 6 -> "Weak"
            else -> "VeryWeak"
        }
    }

    private fun isPasswordStrong(password: String): Boolean {
        if (password.length < 8) return false

        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }

        return hasLetter && hasDigit
    }

    private fun mapFirebaseErrorToUserMessage(exception: Throwable): String {
        val userFriendlyMessage = when {
            exception.message?.contains("network", ignoreCase = true) == true -> "Network error. Please check your internet connection."
            exception.message?.contains("user-not-found", ignoreCase = true) == true -> "No account found with this email address."
            exception.message?.contains("wrong-password", ignoreCase = true) == true -> "Incorrect password. Please try again."
            exception.message?.contains("invalid-email", ignoreCase = true) == true -> "Invalid email address format."
            exception.message?.contains("user-disabled", ignoreCase = true) == true -> "This account has been disabled. Please contact support."
            exception.message?.contains("too-many-requests", ignoreCase = true) == true -> "Too many failed attempts. Please try again later."
            exception.message?.contains("email-already-in-use", ignoreCase = true) == true -> "An account with this email already exists."
            exception.message?.contains("weak-password", ignoreCase = true) == true -> "Password is too weak. Please use a stronger password."
            else -> exception.message ?: "An unexpected error occurred. Please try again."
        }

        AppLogger.logUserAction(TAG, "Error mapped - ${exception::class.simpleName}: $userFriendlyMessage")

        return userFriendlyMessage
    }

    private fun mapAuthErrorToUserMessage(errorMessage: String?): String {
        return when {
            errorMessage == null -> "An unexpected error occurred. Please try again."
            errorMessage.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) -> {
                "Firebase security configuration issue. Please restart the app and try again."
            }
            errorMessage.contains("internal error", ignoreCase = true) &&
            errorMessage.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) -> {
                "Security verification not configured properly. Please restart the app and try again."
            }
            errorMessage.contains("network", ignoreCase = true) ||
            errorMessage.contains("timeout", ignoreCase = true) ||
            errorMessage.contains("interrupted connection", ignoreCase = true) ||
            errorMessage.contains("unreachable host", ignoreCase = true) -> {
                "Network connection problem. Please check your internet and try again."
            }
            errorMessage.contains("RecaptchaAction", ignoreCase = true) ||
            errorMessage.contains("reCAPTCHA", ignoreCase = true) -> {
                "Security verification failed. Please restart the app and try again."
            }
            errorMessage.contains("user-not-found", ignoreCase = true) -> "No account found with this email address."
            errorMessage.contains("wrong-password", ignoreCase = true) -> "Incorrect password. Please try again."
            errorMessage.contains("invalid-email", ignoreCase = true) -> "Invalid email address format."
            errorMessage.contains("user-disabled", ignoreCase = true) -> "This account has been disabled. Please contact support."
            errorMessage.contains("too-many-requests", ignoreCase = true) -> "Too many failed attempts. Please try again later."
            errorMessage.contains("email-already-in-use", ignoreCase = true) -> "An account with this email already exists."
            errorMessage.contains("weak-password", ignoreCase = true) -> "Password is too weak. Please use a stronger password."
            errorMessage.contains("operation-not-allowed", ignoreCase = true) -> "Email/password accounts are not enabled. Please contact support."
            errorMessage.contains("invalid-credential", ignoreCase = true) -> "Invalid login credentials. Please check your email and password."
            else -> "Authentication failed: ${errorMessage.take(100)}${if (errorMessage.length > 100) "..." else ""}"
        }
    }

    fun signOut() {
        AppLogger.logMethodEntry(TAG, "signOut")
        AppLogger.logAuth(TAG, "User requesting sign out", "currentUser=${_uiState.value.user?.uid}")

        authRepository.signOut()

        AppLogger.logAuth(TAG, "Sign out completed", "")
        AppLogger.logMethodExit(TAG, "signOut")
    }

    fun clearError() {
        AppLogger.d(TAG, "Clearing error message")
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        AppLogger.d(TAG, "AuthViewModel cleared/destroyed")
    }
}
