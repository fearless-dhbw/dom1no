package dom1no.server.acceptance

import dom1no.client.transport.ClientResult
import dom1no.client.transport.HttpAuthApiClient
import dom1no.client.transport.HttpMatchApiClient
import dom1no.client.transport.KtorMatchSocketClient
import dom1no.client.viewmodel.ActionStatus
import dom1no.client.viewmodel.MatchViewModel
import dom1no.server.gameplay.MatchGateway
import dom1no.server.service.MatchActionResult
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.CreateMatchRequest
import dom1no.shared.gameplay.MatchConfigurationDto
import dom1no.shared.gameplay.MatchServerMessage
import dom1no.shared.gameplay.TileDto
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.jupiter.api.Assertions.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.web.socket.CloseStatus
import java.util.UUID
import java.util.concurrent.Executors

/** Failure paths use the real desktop ViewModel, Ktor transport and authenticated Spring endpoint. */
class DUC01CommunicationSteps @Autowired constructor(
    private val gateway: MatchGateway,
    private val faults: MatchWireFaults,
) {
    @LocalServerPort private var port: Int = 0
    private var http: HttpClient? = null
    private var dispatcher: ExecutorCoroutineDispatcher? = null
    private var scope: CoroutineScope? = null
    private lateinit var socket: KtorMatchSocketClient
    private lateinit var viewModel: MatchViewModel
    private lateinit var initial: MatchServerMessage.MatchState
    private lateinit var participant: AuthSession
    private lateinit var matchId: String
    private lateinit var placement: TileDto

    private fun step(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        withTimeout(10_000) { block() }
    }

    @Given("it is my turn in an initialized online game")
    fun initializedOnlineGame() = step {
        faults.reset()
        val client = HttpClient(CIO) { install(WebSockets) }.also { http = it }
        val base = "http://127.0.0.1:$port"
        val auth = HttpAuthApiClient(client, base)
        val players = List(4) {
            val name = "p" + UUID.randomUUID().toString().replace("-", "").take(20)
            (auth.register(name, UUID.randomUUID().toString()) as ClientResult.Success).value
        }
        val api = HttpMatchApiClient(client, base)
        matchId = (api.create(
            CreateMatchRequest(MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP, players.map { it.player.playerId }),
            players.first().token,
        ) as ClientResult.Success).value.matchId

        // Establish a legally playable turn. Partnership has no stock, so pass any initial seat
        // lacking a matching tile through the real service. All six remaining sixes are dealt.
        var state = gateway.service.view(matchId, players.first().player.playerId)!!
        var actor = players[state.activeSeatNumber - 1]
        var active = gateway.service.view(matchId, actor.player.playerId)!!
        repeat(4) {
            if (active.hand.none { tile -> tile.matches(active.board.openRight!!) }) {
                assertTrue(gateway.service.pass(matchId, actor.player.playerId, active.version) is MatchActionResult.Accepted)
                state = gateway.service.view(matchId, players.first().player.playerId)!!
                actor = players[state.activeSeatNumber - 1]
                active = gateway.service.view(matchId, actor.player.playerId)!!
            }
        }
        participant = actor
        val tile = active.hand.first { it.matches(active.board.openRight!!) }
        placement = TileDto(tile.lowPip, tile.highPip)
        socket = KtorMatchSocketClient(client, base)
        val executor = Executors.newSingleThreadExecutor().asCoroutineDispatcher().also { dispatcher = it }
        val clientScope = CoroutineScope(SupervisorJob() + executor).also { scope = it }
        viewModel = MatchViewModel(participant, socket, api, clientScope)
        viewModel.connect(matchId)
        initial = viewModel.uiState.first { it.connected }.match!!
        assertEquals(initial.seatNumber, initial.activeSeatNumber)
        viewModel.selectTile(placement)
        assertEquals(placement, viewModel.uiState.value.selectedTile)
        assertTrue(viewModel.uiState.value.canAct)
    }

    @When("my placement cannot be sent to the game service")
    fun cannotSend() = step {
        withContext(requireNotNull(dispatcher)) {
            // Click queues the real send on this same executor. Lose the transport before the
            // queued send starts; KtorMatchSocketClient must itself report NotSent.
            viewModel.place()
            socket.disconnect()
        }
        viewModel.uiState.first { !it.connected && it.action == ActionStatus.NOT_SENT }
        assertEquals(0, faults.commandsReceived.get())
        val authoritative = gateway.service.view(matchId, participant.player.playerId)!!
        assertEquals(initial.version, authoritative.version)
        assertEquals(initial.boardTiles.map { it.leftPip to it.rightPip },
            authoritative.board.placedTiles.map { it.leftPip to it.rightPip })
        assertEquals(initial.ownHand, authoritative.hand.map { TileDto(it.lowPip, it.highPip) })
    }

    @Then("the interface does not present it as an accepted move")
    fun notAccepted() {
        val ui = viewModel.uiState.value
        assertEquals(ActionStatus.NOT_SENT, ui.action)
        assertEquals(initial, ui.match)
        assertFalse(ui.canAct)
    }

    @Then("it tells me the placement was not sent")
    fun notSentFeedback() {
        assertEquals(ActionStatus.NOT_SENT, viewModel.uiState.value.action)
        assertTrue(viewModel.uiState.value.feedback.contains("not sent", ignoreCase = true))
    }

    @Given("I submitted a placement in an initialized online game")
    fun submittedPlacement() {
        initializedOnlineGame()
        step {
            faults.dropNextReply = true
            viewModel.place()
            // Observe the actual response the backend generated, without delivering it.
            val dropped = faults.dropped.await()
            assertTrue(dropped is MatchServerMessage.MatchState, "A real accepted transition must have occurred")
            val accepted = dropped as MatchServerMessage.MatchState
            assertTrue(accepted.acceptedCommandId.isNotBlank())
            assertEquals(initial.version + 1, accepted.version)
            assertEquals(1, faults.commandsReceived.get())
            assertEquals(initial.boardTiles.size + 1, accepted.boardTiles.size)
            assertEquals(ActionStatus.PENDING, viewModel.uiState.value.action)
            assertEquals(initial, viewModel.uiState.value.match)
        }
    }

    @When("the connection is lost before its acceptance response arrives")
    fun loseResponse() = step {
        requireNotNull(faults.droppedConnection).close(CloseStatus.SERVER_ERROR)
        viewModel.uiState.first { !it.connected && it.action == ActionStatus.UNCONFIRMED }
        assertFalse(viewModel.uiState.value.feedback.contains("rejected", ignoreCase = true))
    }

    @Then("the interface shows that acceptance is unconfirmed")
    fun unconfirmedFeedback() {
        val ui = viewModel.uiState.value
        assertEquals(ActionStatus.UNCONFIRMED, ui.action)
        assertTrue(ui.feedback.contains("unconfirmed", ignoreCase = true))
        assertFalse(ui.canAct)
        // The last confirmed view is retained, never optimistically replaced with an acceptance.
        assertEquals(initial, ui.match)
    }

    @Then("it does not assert that the authoritative board and turn are unchanged")
    fun noFalseUnchangedClaim() {
        val actual = gateway.service.view(matchId, participant.player.playerId)!!
        assertEquals(initial.version + 1, actual.version)
        assertEquals(initial.boardTiles.size + 1, actual.board.placedTiles.size)
        assertNotEquals(initial.activeSeatNumber, actual.activeSeatNumber)
        val ui = viewModel.uiState.value
        assertEquals(ActionStatus.UNCONFIRMED, ui.action)
        assertTrue(ui.feedback.contains("may have changed"))
        assertEquals(initial, ui.match, "The retained snapshot is not a claim about current authoritative state")
        assertEquals(1, faults.commandsReceived.get(), "An uncertain command must not be automatically retried")
    }

    @After
    fun closeClient() {
        step {
            scope?.coroutineContext?.get(Job)?.cancelAndJoin()
            if (::socket.isInitialized) socket.disconnect()
        }
        dispatcher?.close()
        http?.close()
        faults.reset()
    }
}
