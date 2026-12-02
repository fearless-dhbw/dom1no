package dom1no.client.viewmodel

import dom1no.client.transport.*
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.random.Random

enum class ActionStatus { IDLE, PENDING, CONFIRMED, REJECTED, NOT_SENT, UNCONFIRMED }

data class MatchUiState(
    val matchId: String = "",
    val match: MatchServerMessage.MatchState? = null,
    val connecting: Boolean = false,
    val connected: Boolean = false,
    val creating: Boolean = false,
    val selectedTile: TileDto? = null,
    val selectedEnd: BoardEndDto = BoardEndDto.RIGHT,
    val action: ActionStatus = ActionStatus.IDLE,
    val feedback: String = "Create a preconfigured match or enter its ID.",
) {
    val canAct: Boolean get() = connected && action != ActionStatus.PENDING &&
        match?.status == MatchStatusDto.ACTIVE && match.activeSeatNumber == match.seatNumber
}

/** Keeps the last confirmed projection. Sending an intent never edits the board or hand. */
class MatchViewModel(
    private val session: AuthSession,
    private val socket: MatchSocketClient,
    private val api: MatchApiClient,
    private val scope: CoroutineScope,
    private val timeoutMillis: Long = 10_000,
) {
    private val mutableState = MutableStateFlow(MatchUiState())
    val uiState: StateFlow<MatchUiState> = mutableState.asStateFlow()
    private var connectionJob: Job? = null
    private var deadline: Job? = null
    private var pendingId: String? = null

    fun create(configuration: MatchConfigurationDto, roster: String) {
        if (mutableState.value.creating || mutableState.value.connecting || mutableState.value.connected) return
        val ids = roster.split(Regex("[,\\s]+")).filter(String::isNotBlank)
        mutableState.update { it.copy(creating = true, feedback = "Creating match…") }
        scope.launch {
            try {
                when (val result = api.create(CreateMatchRequest(configuration, ids), session.token)) {
                    is ClientResult.Success -> connect(result.value.matchId)
                    is ClientResult.Failure -> mutableState.update { it.copy(feedback = result.message) }
                }
            } finally {
                mutableState.update { it.copy(creating = false) }
            }
        }
    }

    fun connect(rawMatchId: String) {
        val id = rawMatchId.trim()
        if (id.isEmpty() || mutableState.value.connecting || mutableState.value.connected) return
        val previous = connectionJob
        val sameMatch = id == mutableState.value.matchId
        mutableState.update {
            if (sameMatch) it.copy(connecting = true, feedback = "Connecting…")
            else MatchUiState(matchId = id, connecting = true, feedback = "Connecting…", creating = it.creating)
        }
        pendingId = null
        deadline?.cancel()
        connectionJob = scope.launch {
            previous?.cancelAndJoin()
            try {
                withTimeout(timeoutMillis) { socket.connect(id, session.token) }
                deadline = scope.launch {
                    delay(timeoutMillis)
                    if (!mutableState.value.connected) connectionJob?.cancel()
                }
                socket.receiveMessages().collect { message ->
                    if (message.matchId != id) error("Unexpected match")
                    when (message) {
                        is MatchServerMessage.MatchState -> {
                            val old = mutableState.value.match
                            if (old != null && message.version < old.version) return@collect
                            val initial = !mutableState.value.connected
                            val confirmed = pendingId != null && message.acceptedCommandId == pendingId
                            if (confirmed) {
                                pendingId = null
                                deadline?.cancel()
                            } else if (initial) deadline?.cancel()
                            mutableState.update {
                                it.copy(
                                    match = message, connected = true, connecting = false,
                                    selectedTile = it.selectedTile?.takeIf(message.ownHand::contains),
                                    action = if (confirmed) ActionStatus.CONFIRMED else it.action,
                                    feedback = when {
                                        confirmed -> "Action confirmed by the server."
                                        initial && it.action == ActionStatus.UNCONFIRMED ->
                                            "Fresh server state received. The earlier action's acceptance remains unconfirmed."
                                        initial -> "Connected. Server state received."
                                        else -> it.feedback
                                    },
                                )
                            }
                        }
                        is MatchServerMessage.ActionRejected -> if (message.commandId == pendingId) {
                            pendingId = null
                            deadline?.cancel()
                            mutableState.update { it.copy(action = ActionStatus.REJECTED, feedback = "Rejected: ${message.message}") }
                            if (message.currentVersion != mutableState.value.match?.version) {
                                mutableState.update { it.copy(feedback = "${it.feedback}. Reconnect for current state.") }
                                connectionJob?.cancel()
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Only an explicit rejection message proves rejection.
            } finally {
                deadline?.cancel()
                socket.disconnect()
                val uncertain = pendingId != null
                pendingId = null
                mutableState.update {
                    it.copy(
                        connecting = false, connected = false,
                        action = if (uncertain) ActionStatus.UNCONFIRMED else it.action,
                        feedback = when {
                            uncertain -> "Connection lost. Acceptance is unconfirmed; the board or turn may have changed."
                            it.action == ActionStatus.REJECTED -> it.feedback
                            it.action == ActionStatus.UNCONFIRMED -> it.feedback
                            it.action == ActionStatus.NOT_SENT -> it.feedback
                            else -> "Disconnected. Connect again to request current server state."
                        },
                    )
                }
            }
        }
    }

    fun selectTile(tile: TileDto) {
        if (mutableState.value.match?.ownHand?.contains(tile) == true) {
            mutableState.update { it.copy(selectedTile = tile) }
        }
    }

    fun selectEnd(end: BoardEndDto) { mutableState.update { it.copy(selectedEnd = end) } }

    fun place() = submit { state, id ->
        state.selectedTile?.let {
            MatchCommand.PlaceTile(state.matchId, state.match!!.version, it, state.selectedEnd, id)
        }
    }
    fun draw() = submit { state, id -> MatchCommand.DrawTile(state.matchId, state.match!!.version, id) }
    fun pass() = submit { state, id -> MatchCommand.PassTurn(state.matchId, state.match!!.version, id) }

    private fun submit(command: (MatchUiState, String) -> MatchCommand?) {
        val state = mutableState.value
        if (state.action == ActionStatus.PENDING) return
        if (!state.connected) {
            mutableState.update { it.copy(action = ActionStatus.NOT_SENT, feedback = "Not connected. The action was not sent.") }
            return
        }
        if (!state.canAct) return
        val id = "${Random.nextLong()}-${Random.nextLong()}"
        val intent = command(state, id) ?: return
        pendingId = id
        mutableState.update { it.copy(action = ActionStatus.PENDING, feedback = "Submitting; awaiting server confirmation…") }
        scope.launch {
            val sent = try {
                withTimeout(timeoutMillis) { socket.sendCommand(intent) }
            } catch (_: TimeoutCancellationException) {
                CommandSendResult.Unconfirmed("Sending timed out.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CommandSendResult.Unconfirmed("Sending failed.")
            }
            when (sent) {
                CommandSendResult.Sent -> if (pendingId == id) {
                    deadline = scope.launch {
                        delay(timeoutMillis)
                        if (pendingId == id) connectionJob?.cancel()
                    }
                }
                is CommandSendResult.NotSent -> if (pendingId == id) {
                    pendingId = null
                    mutableState.update { it.copy(action = ActionStatus.NOT_SENT, feedback = sent.message) }
                }
                is CommandSendResult.Unconfirmed -> if (pendingId == id) connectionJob?.cancel()
            }
        }
    }

    fun disconnect() { connectionJob?.cancel() }

    fun leaveMatch() {
        val previous = connectionJob
        scope.launch {
            previous?.cancelAndJoin()
            mutableState.value = MatchUiState()
        }
    }
}
