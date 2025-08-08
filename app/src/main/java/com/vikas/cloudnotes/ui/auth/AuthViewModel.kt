package com.vikas.cloudnotes.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikas.cloudnotes.data.repository.AuthRepository
import com.vikas.cloudnotes.data.repository.AuthResult
import com.vikas.cloudnotes.data.repository.AuthState
import com.vikas.cloudnotes.utils.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSignInMode: Boolean = true // true for sign in, false for sign up
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    companion object {
        private const val TAG = "AuthViewModel"
    }

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val authState: StateFlow<AuthState> = authRepository.authState

    fun signIn(email: String, password: String) {
        if (!isValidInput(email, password)) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.signInWithEmailAndPassword(email, password)

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = if (!result.isSuccess) result.errorMessage else null
            )

            if (result.isSuccess) {
                AppLogger.i(TAG, "✅ Sign in successful")
            } else {
                AppLogger.e(TAG, "❌ Sign in failed: ${result.errorMessage}")
            }
        }
    }

    fun signUp(email: String, password: String, displayName: String) {
        if (!isValidInput(email, password)) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.createUserWithEmailAndPassword(
                email = email,
                password = password,
                displayName = displayName.takeIf { it.isNotBlank() }
            )

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = if (!result.isSuccess) result.errorMessage else null
            )

            if (result.isSuccess) {
                AppLogger.i(TAG, "✅ Sign up successful")
            } else {
                AppLogger.e(TAG, "❌ Sign up failed: ${result.errorMessage}")
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a valid email address")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.sendPasswordResetEmail(email)

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = if (!result.isSuccess) {
                    result.errorMessage
                } else {
                    null
                }
            )

            if (result.isSuccess) {
                AppLogger.i(TAG, "✅ Password reset email sent")
                // You might want to show a success message here
            }
        }
    }

    fun toggleAuthMode() {
        _uiState.value = _uiState.value.copy(
            isSignInMode = !_uiState.value.isSignInMode,
            errorMessage = null
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun signOut() {
        authRepository.signOut()
        AppLogger.i(TAG, "User signed out")
    }

    private fun isValidInput(email: String, password: String): Boolean {
        when {
            email.isBlank() -> {
                _uiState.value = _uiState.value.copy(errorMessage = "Email cannot be empty")
                return false
            }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                _uiState.value = _uiState.value.copy(errorMessage = "Please enter a valid email address")
                return false
            }
            password.isBlank() -> {
                _uiState.value = _uiState.value.copy(errorMessage = "Password cannot be empty")
                return false
            }
            password.length < 6 -> {
                _uiState.value = _uiState.value.copy(errorMessage = "Password must be at least 6 characters")
                return false
            }
        }
        return true
    }
}
