package com.sazconf.campusfix.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val isLoggingOut = MutableStateFlow(false)

    val sessionState: StateFlow<SessionUiState> = combine(
        authRepository.sessionFlow,
        isLoggingOut
    ) { session, loggingOut ->
        if (session == null) {
            SessionUiState.Unauthenticated
        } else {
            SessionUiState.Authenticated(
                session = session,
                isLoggingOut = loggingOut
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SessionUiState.Loading
    )

    fun logout() {
        if (isLoggingOut.value) return
        viewModelScope.launch {
            isLoggingOut.value = true
            try {
                authRepository.logout()
            } finally {
                isLoggingOut.value = false
            }
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SessionViewModel(authRepository) as T
                }
            }
    }
}
