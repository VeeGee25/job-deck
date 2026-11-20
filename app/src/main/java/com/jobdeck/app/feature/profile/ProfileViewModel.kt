package com.jobdeck.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobdeck.app.core.ai.ChatGptAuthRepository
import com.jobdeck.app.core.ai.ChatGptSession
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val session: ChatGptSession? = null,
    val isSigningIn: Boolean = false,
    val error: String? = null,
)

sealed interface ProfileEffect {
    data class OpenBrowser(val url: String) : ProfileEffect
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: ChatGptAuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState(session = authRepository.session.value))
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()
    private val _effects = MutableSharedFlow<ProfileEffect>()
    val effects: SharedFlow<ProfileEffect> = _effects.asSharedFlow()
    private var signInJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.session.collect { session -> _state.update { it.copy(session = session) } }
        }
    }

    fun signIn() {
        if (signInJob?.isActive == true) return
        signInJob = viewModelScope.launch {
            _state.update { it.copy(isSigningIn = true, error = null) }
            runCatching {
                val launch = authRepository.prepareSignIn()
                _effects.emit(ProfileEffect.OpenBrowser(launch.authorizationUrl))
                authRepository.completeSignIn()
            }.onSuccess {
                _state.update { it.copy(isSigningIn = false, error = null) }
            }.onFailure { error ->
                if (error !is CancellationException) {
                    _state.update { it.copy(isSigningIn = false, error = error.message ?: "Sign-in failed.") }
                }
            }
        }
    }

    fun cancelSignIn() {
        authRepository.cancelSignIn()
        signInJob?.cancel()
        signInJob = null
        _state.update { it.copy(isSigningIn = false, error = "Sign-in was cancelled. You can try again.") }
    }

    fun signOut() = viewModelScope.launch {
        authRepository.signOut()
        _state.update { it.copy(error = null) }
    }
}
