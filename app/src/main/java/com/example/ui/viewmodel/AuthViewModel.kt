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

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data class Unauthenticated(
        val isSubmitting: Boolean = false,
        val errorMessage: String? = null
    ) : AuthUiState

    data class Authenticated(
        val username: String,
        val role: String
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
    }

    private fun checkStartupSession() {
        viewModelScope.launch {
            val hasSession = repository.initTokenFromStore()
            if (!hasSession) {
                _authState.value = AuthUiState.Unauthenticated()
                return@launch
            }
            val session = settingsDataStore.sessionFlow.first()
            _authState.value = AuthUiState.Authenticated(
                username = session.username.ifBlank { "Member" },
                role = session.role
            )
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthUiState.Unauthenticated(isSubmitting = true, errorMessage = null)
            when (val res = repository.login(username, password)) {
                is AuthResult.Success -> {
                    _authState.value = AuthUiState.Authenticated(res.username, res.role)
                }
                is AuthResult.Failure -> {
                    _authState.value = AuthUiState.Unauthenticated(
                        isSubmitting = false,
                        errorMessage = res.message
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _authState.value = AuthUiState.Unauthenticated()
        }
    }
}
