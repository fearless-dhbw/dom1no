package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestDto
import dom1no.shared.social.SendFriendRequestOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVVM state holder for the DUC-02 Friends flow.
 */
class FriendsViewModel(
    private val api: SocialApiClient,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(FriendsUiState())
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var sendJob: Job? = null
    private var requestsJob: Job? = null

    fun onQueryChanged(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun search() {
        val query = state.value.query.trim()
        if (query.isBlank()) {
            searchJob?.cancel()
            _state.update { it.copy(isLoading = false, players = emptyList(), feedback = "Enter a username to search.") }
            return
        }

        searchJob?.cancel()
        searchJob = scope.launch {
            _state.update { it.copy(isLoading = true, feedback = null) }
            try {
                val response = api.searchPlayers(query)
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
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { old ->
                    old.copy(isLoading = false, feedback = "Could not search right now. Please try again.")
                }
            }
        }
    }

    fun sendFriendRequest(recipientId: String, username: String) {
        sendJob = scope.launch {
            _state.update { it.copy(isLoading = true, feedback = null) }
            try {
                val response = api.sendFriendRequest(CreateFriendRequest(recipientId))
                val outcome = response.outcome
                _state.update { current ->
                    val updatedPlayers = current.players.map { row ->
                        if (row.player.playerId != recipientId) return@map row
                        when (outcome) {
                            SendFriendRequestOutcome.SENT,
                            SendFriendRequestOutcome.ALREADY_PENDING,
                            SendFriendRequestOutcome.ALREADY_FRIENDS -> row.copy(
                                actionEnabled = false,
                                actionLabel = actionLabelFor(outcome),
                                hasIncomingRequest = false,
                            )
                            SendFriendRequestOutcome.INCOMING_REQUEST_PENDING -> row.copy(
                                actionEnabled = true,
                                actionLabel = "View incoming request",
                                hasIncomingRequest = true,
                            )
                            SendFriendRequestOutcome.SELF_REQUEST,
                            SendFriendRequestOutcome.RECIPIENT_NOT_FOUND -> row
                        }
                    }
                    val updatedIncoming = if (outcome == SendFriendRequestOutcome.INCOMING_REQUEST_PENDING && response.request != null) {
                        mergeRequest(current.incomingRequests, response.request!!)
                    } else {
                        current.incomingRequests
                    }
                    val updatedOutgoing = if (outcome == SendFriendRequestOutcome.SENT && response.request != null) {
                        mergeRequest(current.outgoingRequests, response.request!!)
                    } else {
                        current.outgoingRequests
                    }
                    current.copy(
                        isLoading = false,
                        players = updatedPlayers,
                        feedback = outcome.toFeedback(username),
                        incomingRequests = updatedIncoming,
                        outgoingRequests = updatedOutgoing,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(isLoading = false, feedback = "Request status is unconfirmed. Retry safely.") }
            }
        }
    }

    fun refreshPendingRequests() {
        requestsJob?.cancel()
        requestsJob = scope.launch {
            _state.update { it.copy(isLoadingRequests = true, requestsError = null) }
            try {
                val response = api.pendingRequests()
                _state.update { old ->
                    old.copy(
                        isLoadingRequests = false,
                        incomingRequests = response.incoming,
                        outgoingRequests = response.outgoing,
                        requestsError = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { old ->
                    old.copy(
                        isLoadingRequests = false,
                        requestsError = "Could not load pending requests. Please try again.",
                    )
                }
            }
        }
    }

    fun clear() {
        searchJob?.cancel()
        sendJob?.cancel()
        requestsJob?.cancel()
    }

    private fun actionLabelFor(outcome: SendFriendRequestOutcome): String = when (outcome) {
        SendFriendRequestOutcome.SENT,
        SendFriendRequestOutcome.ALREADY_PENDING -> "Request pending"
        SendFriendRequestOutcome.ALREADY_FRIENDS -> "Already friends"
        SendFriendRequestOutcome.INCOMING_REQUEST_PENDING -> "View incoming request"
        SendFriendRequestOutcome.SELF_REQUEST,
        SendFriendRequestOutcome.RECIPIENT_NOT_FOUND -> "Send request"
    }

    private fun mergeRequest(
        existing: List<FriendRequestDto>,
        added: FriendRequestDto,
    ): List<FriendRequestDto> =
        if (existing.any { it.requestId == added.requestId }) existing else existing + added
}
