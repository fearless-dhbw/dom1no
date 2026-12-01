package dom1no.client.viewmodel

import dom1no.client.transport.AuthApiClient
import dom1no.client.transport.ClientResult
import dom1no.shared.auth.AuthSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    MATCH,
    FRIENDS,
}

data class AppUiState(
    val session: AuthSession? = null,
    val activeTab: AppTab = AppTab.MATCH,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

class AppViewModel(
    private val authClient: AuthApiClient,
    private val scope: CoroutineScope,
) {
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun register(username: String, password: String) {
        submitAuth { authClient.register(username, password) }
    }

    fun login(username: String, password: String) {
        submitAuth { authClient.login(username, password) }
    }

    fun logout() {
        val token = _uiState.value.session?.token ?: return
        _uiState.update { AppUiState() }
        scope.launch { authClient.logout(token) }
    }

    private fun submitAuth(call: suspend () -> ClientResult<AuthSession>) {
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        scope.launch {
            when (val result = call()) {
                is ClientResult.Success -> _uiState.update {
                    it.copy(session = result.value, isSubmitting = false, errorMessage = null)
                }
                is ClientResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = result.message)
                }
            }
        }
    }
}
