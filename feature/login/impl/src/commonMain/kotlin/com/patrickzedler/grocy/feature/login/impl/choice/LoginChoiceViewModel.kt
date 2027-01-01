package com.patrickzedler.grocy.feature.login.impl.choice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.util.MINIMUM_LOADING_DURATION
import com.patrickzedler.grocy.core.data.util.withMinimumDuration
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.feature.login.impl.toLoginError
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class LoginChoiceViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginChoiceUiState())
    val uiState: StateFlow<LoginChoiceUiState> = _uiState.asStateFlow()

    /**
     * Whether to tell that the app needs an own Grocy server: not to those who logged in before.
     * False until the sessions are read, so the note never flashes up for them, and unchanged
     * while a login is saved, so the page does not jump on its way out.
     */
    val showServerNote: StateFlow<Boolean> = authRepository.sessions
        .filter { !_uiState.value.isLoggingIn }
        .map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun loginWithDemoServer() {
        if (_uiState.value.isLoggingIn) return
        _uiState.update { it.copy(isLoggingIn = true, error = null) }
        viewModelScope.launch {
            val connection = ServerConnection.Demo()
            try {
                val user = withMinimumDuration(MINIMUM_LOADING_DURATION) {
                    authRepository.verify(connection)
                }
                // Saving switches the app to the start screen, see GrocyApp
                authRepository.saveLogin(connection, user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoggingIn = false, error = e.toLoginError()) }
            }
        }
    }
}
