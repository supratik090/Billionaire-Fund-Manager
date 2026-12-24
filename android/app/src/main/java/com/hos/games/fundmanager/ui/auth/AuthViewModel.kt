package com.hos.games.fundmanager.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hos.games.fundmanager.data.local.SessionManager
import com.hos.games.fundmanager.data.local.UserProfileEntity
import com.hos.games.fundmanager.data.repository.AuthRepository
import com.hos.games.fundmanager.data.repository.AuthResult
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    var isLoading by mutableStateOf(false)
        private set

    var isSessionChecked by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val savedId = sessionManager.getLoggedInUserId()
            if (savedId != null) {
                currentUser = repository.findById(savedId)
            }
            isSessionChecked = true
        }
    }

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var infoMessage by mutableStateOf<String?>(null)
        private set

    var currentUser by mutableStateOf<UserProfileEntity?>(null)
        private set

    fun clearMessages() {
        errorMessage = null
        infoMessage = null
    }

    fun login(playerName: String, password: String, onSuccess: () -> Unit) {
        clearMessages()
        isLoading = true
        viewModelScope.launch {
            when (val result = repository.login(playerName, password)) {
                is AuthResult.Success -> {
                    currentUser = result.profile
                    sessionManager.saveLoggedInUserId(result.profile.userId)
                    isLoading = false
                    onSuccess()
                }
                is AuthResult.Error -> {
                    errorMessage = result.message
                    isLoading = false
                }
            }
        }
    }

    fun register(
        playerName: String,
        password: String,
        passphrase: String,
        confirmedSaved: Boolean,
        onSuccess: () -> Unit
    ) {
        clearMessages()
        isLoading = true
        viewModelScope.launch {
            when (
                val result = repository.register(
                    playerName = playerName,
                    password = password,
                    passphrase = passphrase,
                    confirmedSaved = confirmedSaved
                )
            ) {
                is AuthResult.Success -> {
                    currentUser = result.profile
                    sessionManager.saveLoggedInUserId(result.profile.userId)
                    isLoading = false
                    onSuccess()
                }
                is AuthResult.Error -> {
                    errorMessage = result.message
                    isLoading = false
                }
            }
        }
    }

    fun resetPassword(
        playerName: String,
        passphrase: String,
        newPassword: String,
        onSuccess: () -> Unit
    ) {
        clearMessages()
        isLoading = true
        viewModelScope.launch {
            when (
                val result = repository.resetPassword(
                    playerName = playerName,
                    passphrase = passphrase,
                    newPassword = newPassword
                )
            ) {
                is AuthResult.Success -> {
                    infoMessage = "Password updated. You can now log in."
                    isLoading = false
                    onSuccess()
                }
                is AuthResult.Error -> {
                    errorMessage = result.message
                    isLoading = false
                }
            }
        }
    }

    fun logout() {
        sessionManager.clearSession()
        currentUser = null
        clearMessages()
    }

    class Factory(
        private val repository: AuthRepository,
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository, sessionManager) as T
        }
    }
}
