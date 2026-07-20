package com.theoslms.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.theoslms.app.core.model.AppThemeMode
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.data.repository.TheosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppLoadState {
    data object Loading : AppLoadState
    data class Ready(val user: SessionUser?, val onboardingDone: Boolean, val themeMode: AppThemeMode) : AppLoadState
    data class Failed(val message: String) : AppLoadState
}

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class AppViewModel(private val repository: TheosRepository) : ViewModel() {
    private val bootstrapped = MutableStateFlow(false)
    private val bootError = MutableStateFlow<String?>(null)
    val authState = MutableStateFlow(AuthUiState())

    val state: StateFlow<AppLoadState> = combine(
        bootstrapped,
        bootError,
        repository.sessionUserId,
        repository.onboardingDone,
        repository.themeMode
    ) { ready, error, userId, onboarding, theme ->
        when {
            error != null -> AppLoadState.Failed(error)
            !ready -> AppLoadState.Loading
            else -> AppLoadState.Ready(userId?.let { repository.currentUser() }, onboarding, theme)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppLoadState.Loading)

    init {
        viewModelScope.launch {
            runCatching { repository.bootstrap() }
                .onSuccess { bootstrapped.value = true }
                .onFailure { bootError.value = it.message ?: "Falha ao preparar a aplicação." }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            authState.value = AuthUiState(loading = true)
            repository.login(email, password)
                .onSuccess { authState.value = AuthUiState(message = "Sessão iniciada.") }
                .onFailure { authState.value = AuthUiState(error = it.message) }
        }
    }

    fun quickLogin(role: UserRole) {
        viewModelScope.launch {
            authState.value = AuthUiState(loading = true)
            repository.quickLogin(role)
                .onSuccess { authState.value = AuthUiState() }
                .onFailure { authState.value = AuthUiState(error = it.message) }
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            authState.value = AuthUiState(loading = true)
            repository.registerStudent(name, email, password)
                .onSuccess { authState.value = AuthUiState(message = "Conta criada com sucesso.") }
                .onFailure { authState.value = AuthUiState(error = it.message) }
        }
    }

    fun submitAdmission(name: String, email: String, phone: String, birthDate: String, guardianName: String, guardianEmail: String, guardianPhone: String, courseId: String, notes: String) {
        viewModelScope.launch {
            authState.value = AuthUiState(loading = true)
            repository.submitAdmissionApplication(name, email, phone, birthDate, guardianName, guardianEmail, guardianPhone, courseId, notes)
                .onSuccess { authState.value = AuthUiState(message = "Candidatura enviada. A secretaria entrará em contacto.") }
                .onFailure { authState.value = AuthUiState(error = it.message) }
        }
    }

    fun logout() = viewModelScope.launch { repository.logout() }
    fun finishOnboarding() = viewModelScope.launch { repository.finishOnboarding() }
    fun setTheme(mode: AppThemeMode) = viewModelScope.launch { repository.setTheme(mode) }
    fun clearAuthFeedback() { authState.value = authState.value.copy(error = null, message = null) }

    class Factory(private val repository: TheosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(repository) as T
    }
}
