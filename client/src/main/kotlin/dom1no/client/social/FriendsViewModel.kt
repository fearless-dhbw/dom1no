package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.SendFriendRequestOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVVM state holder for DUC-02 Friends flow.
 */
class FriendsViewModel(
    private val api: SocialApiClient,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(FriendsUiState())
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()

    fun onQueryChanged(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun search() {
        val query = state.value.query.trim()
        if (query.isBlank()) {
            _state.update { it.copy(players = emptyList(), feedback = "Enter a username to search.") }
            return
        }

        scope.launch {
            _state.update { it.copy(isLoading = true, feedback = null) }
            runCatching { api.searchPlayers(query) }
                .onSuccess { response ->
                    val rows = response.players.map { player ->
                        PlayerRowState(player = player, actionEnabled = true, actionLabel = "Send request")
                    }
                    _state.update { old ->
                        old.copy(
                            isLoading = false,
                            players = rows,
                            feedback = if (rows.isEmpty()) "No matching account found." else null,
                        )
                    }
                }
                .onFailure {
                    _state.update { old ->
                        old.copy(isLoading = false, feedback = "Could not search right now. Please try again.")
                    }
                }
        }
    }

    fun sendFriendRequest(recipientId: String, username: String) {
        scope.launch {
            _state.update { it.copy(isLoading = true, feedback = null) }
            runCatching { api.sendFriendRequest(CreateFriendRequest(recipientId)) }
                .onSuccess { response ->
                    val outcome = response.outcome
                    val updated = state.value.players.map { row ->
                        if (row.player.playerId != recipientId) return@map row
                        when (outcome) {
                            SendFriendRequestOutcome.SENT,
                            SendFriendRequestOutcome.ALREADY_PENDING,
                            SendFriendRequestOutcome.ALREADY_FRIENDS -> {
                                row.copy(actionEnabled = false, actionLabel = actionLabelFor(outcome))
                            }
                            SendFriendRequestOutcome.INCOMING_REQUEST_PENDING -> {
                                row.copy(actionEnabled = true, actionLabel = "View incoming request")
                            }
                            SendFriendRequestOutcome.SELF_REQUEST,
                            SendFriendRequestOutcome.RECIPIENT_NOT_FOUND -> row
                        }
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            players = updated,
                            feedback = outcome.toFeedback(username),
                        )
                    }
                }
                .onFailure {
                    _state.update { it.copy(isLoading = false, feedback = "Request status is unconfirmed. Retry safely.") }
                }
        }
    }

    private fun actionLabelFor(outcome: SendFriendRequestOutcome): String = when (outcome) {
        SendFriendRequestOutcome.SENT,
        SendFriendRequestOutcome.ALREADY_PENDING -> "Request pending"
        SendFriendRequestOutcome.ALREADY_FRIENDS -> "Already friends"
        SendFriendRequestOutcome.INCOMING_REQUEST_PENDING -> "View incoming request"
        SendFriendRequestOutcome.SELF_REQUEST,
        SendFriendRequestOutcome.RECIPIENT_NOT_FOUND -> "Send request"
    }
}
