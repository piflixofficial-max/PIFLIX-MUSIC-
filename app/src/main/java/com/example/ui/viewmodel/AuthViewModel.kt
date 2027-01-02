package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AuthResult
import com.example.data.repository.PiFlixRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class LoginMode {
    LOGIN, REGISTER, FORGOT_PASSWORD
}

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data class Unauthenticated(
        val isSubmitting: Boolean = false,
        val errorMessage: String? = null,
        val successMessage: String? = null,
        val mode: LoginMode = LoginMode.LOGIN
    ) : AuthUiState

    data class Authenticated(
        val username: String,
        val role: String,
        val startInOfflineDownloads: Boolean = false
    ) : AuthUiState
}

class AuthViewModel(
    private val repository: PiFlixRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    init {
        checkStartupSession()
        observeReauthEvents()
    }

    private fun observeReauthEvents() {
        viewModelScope.launch {
            repository.reauthRequiredEvents.collect {
                val current = _authState.value as? AuthUiState.Authenticated ?: return@collect
                if (current.startInOfflineDownloads) return@collect
                repository.logout()
                _authState.value = AuthUiState.Unauthenticated(
                    errorMessage = "Please sign in again to continue."
                )
            }
        }
    }

    private fun checkStartupSession() {
        viewModelScope.launch {
            val hasSession = repository.initTokenFromStore()
            if (!hasSession) {
                _authState.value = AuthUiState.Unauthenticated()
                return@launch
            }
            val session = settingsDataStore.sessionFlow.first()
            val reachable = repository.isServerReachable()
            _authState.value = AuthUiState.Authenticated(
                username = session.username.ifBlank { "Member" },
                role = session.role,
                startInOfflineDownloads = !reachable
            )
        }
    }

    fun setMode(mode: LoginMode) {
        val current = _authState.value as? AuthUiState.Unauthenticated ?: return
        _authState.value = current.copy(mode = mode, errorMessage = null, successMessage = null)
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            val current = _authState.value as? AuthUiState.Unauthenticated ?: AuthUiState.Unauthenticated()
            _authState.value = current.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            when (val res = repository.login(username, password)) {
                is AuthResult.Success -> {
                    _authState.value = AuthUiState.Authenticated(
                        username = res.username,
                        role = res.role,
                        startInOfflineDownloads = false
                    )
                }
                is AuthResult.Failure -> {
                    _authState.value = current.copy(
                        isSubmitting = false,
                        errorMessage = res.message
                    )
                }
            }
        }
    }

    fun register(username: String, password: String) {
        viewModelScope.launch {
            val current = _authState.value as? AuthUiState.Unauthenticated ?: AuthUiState.Unauthenticated()
            _authState.value = current.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            when (val res = repository.register(username, password)) {
                is AuthResult.Success -> {
                    _authState.value = AuthUiState.Unauthenticated(
                        isSubmitting = false,
                        successMessage = "Access requested! Please wait for admin approval.",
                        mode = LoginMode.LOGIN
                    )
                }
                is AuthResult.Failure -> {
                    _authState.value = current.copy(
                        isSubmitting = false,
                        errorMessage = res.message
                    )
                }
            }
        }
    }

    fun forgotPassword(username: String) {
        viewModelScope.launch {
            val current = _authState.value as? AuthUiState.Unauthenticated ?: AuthUiState.Unauthenticated()
            _authState.value = current.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            when (val res = repository.forgotPassword(username)) {
                is AuthResult.Success -> {
                    _authState.value = AuthUiState.Unauthenticated(
                        isSubmitting = false,
                        successMessage = "Password reset requested. Please contact admin.",
                        mode = LoginMode.LOGIN
                    )
                }
                is AuthResult.Failure -> {
                    _authState.value = current.copy(
                        isSubmitting = false,
                        errorMessage = res.message
                    )
                }
            }
        }
    }

    fun markOnline() {
        val current = _authState.value as? AuthUiState.Authenticated ?: return
        if (current.startInOfflineDownloads) {
            _authState.value = current.copy(startInOfflineDownloads = false)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _authState.value = AuthUiState.Unauthenticated()
        }
    }
}
