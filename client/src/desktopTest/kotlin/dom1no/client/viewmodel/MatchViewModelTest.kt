package dom1no.client.viewmodel

import dom1no.client.transport.*
import dom1no.client.ui.configurationLabel
import dom1no.client.ui.resultText
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.*
import dom1no.shared.social.PlayerSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MatchViewModelTest {
    private val session = AuthSession(PlayerSummary("p1", "Alice"), "secret-token")

    private class Socket : MatchSocketClient {
        val messages = Channel<MatchServerMessage>(Channel.UNLIMITED)
        val commands = mutableListOf<MatchCommand>()
        var result: CommandSendResult = CommandSendResult.Sent
        var connection: Pair<String, String>? = null
        var disconnects = 0
        var sendDelayMillis = 0L
        override suspend fun connect(matchId: String, token: String) { connection = matchId to token }
        override suspend fun sendCommand(command: MatchCommand): CommandSendResult {
            commands.add(command)
            kotlinx.coroutines.delay(sendDelayMillis)
            return result
        }
        override fun receiveMessages() = messages.receiveAsFlow()
        override suspend fun disconnect() { disconnects++ }
    }

    private class Api : MatchApiClient {
        var request: CreateMatchRequest? = null
        var token: String? = null
        var result: ClientResult<CreatedMatch> = ClientResult.Success(CreatedMatch("m1"))
        override suspend fun create(request: CreateMatchRequest, token: String): ClientResult<CreatedMatch> {
            this.request = request
            this.token = token
            return result
        }
    }

    private fun state(configuration: MatchConfigurationDto = MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL) =
        MatchServerMessage.MatchState(
            "m1", 7, configuration, 1,
            List(configuration.ordinal + 2) { MatchParticipantDto("p${it + 1}", seatNumber = it + 1,
                teamNumber = if (configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP) it % 2 + 1 else null) },
            listOf(TileDto(3, 6), TileDto(0, 0)), List(configuration.ordinal + 2) { 2 },
            listOf(PlacedTileDto(6, 6)), 0, 1, 0, MatchStatusDto.ACTIVE,
        )

    private fun MatchCommand.id() = when (this) {
        is MatchCommand.PlaceTile -> commandId
        is MatchCommand.DrawTile -> commandId
        is MatchCommand.PassTurn -> commandId
    }

    @Test
    fun `all variants connect using bearer identity and submit selected end at confirmed version`() = runTest {
        for (configuration in MatchConfigurationDto.entries) {
            val socket = Socket()
            val vm = MatchViewModel(session, socket, Api(), backgroundScope)
            vm.connect(" m1 ")
            runCurrent()
            assertEquals("m1" to session.token, socket.connection)
            assertFalse(vm.uiState.value.canAct)
            val initial = state(configuration)
            socket.messages.send(initial)
            runCurrent()
            vm.selectTile(TileDto(3, 6))
            vm.selectEnd(BoardEndDto.LEFT)
            vm.place()
            vm.draw() // A pending intent cannot be double-submitted.
            runCurrent()
            val command = socket.commands.single() as MatchCommand.PlaceTile
            assertEquals(7, command.expectedVersion)
            assertEquals(BoardEndDto.LEFT, command.end)
            assertEquals(TileDto(3, 6), command.tile)
            assertEquals(initial, vm.uiState.value.match)
            assertEquals(ActionStatus.PENDING, vm.uiState.value.action)
            socket.messages.send(initial.copy(version = 8, acceptedCommandId = command.commandId,
                ownHand = listOf(TileDto(0, 0))))
            runCurrent()
            assertEquals(ActionStatus.CONFIRMED, vm.uiState.value.action)
            assertNull(vm.uiState.value.selectedTile)
            vm.disconnect()
            runCurrent()
        }
    }

    @Test
    fun `only matching command acknowledgments confirm or reject a pending action`() = runTest {
        val socket = Socket()
        val vm = MatchViewModel(session, socket, Api(), backgroundScope)
        vm.connect("m1")
        socket.messages.send(state())
        runCurrent()
        vm.pass()
        runCurrent()
        val id = socket.commands.single().id()
        socket.messages.send(state().copy(version = 8, acceptedCommandId = "another-command"))
        socket.messages.send(MatchServerMessage.ActionRejected("m1", RejectionReasonDto.MUST_DRAW, "Must draw", 8, "other"))
        runCurrent()
        assertEquals(ActionStatus.PENDING, vm.uiState.value.action)
        socket.messages.send(MatchServerMessage.ActionRejected("m1", RejectionReasonDto.MUST_DRAW, "Must draw", 8, id))
        runCurrent()
        assertEquals(ActionStatus.REJECTED, vm.uiState.value.action)
        assertTrue(vm.uiState.value.feedback.contains("Must draw"))
        assertEquals(8, vm.uiState.value.match!!.version)
    }

    @Test
    fun `not sent and uncertain sending preserve the last confirmed board`() = runTest {
        for (result in listOf(CommandSendResult.NotSent("Not sent"), CommandSendResult.Unconfirmed("Unknown"))) {
            val socket = Socket().apply { this.result = result }
            val vm = MatchViewModel(session, socket, Api(), backgroundScope)
            vm.connect("m1")
            socket.messages.send(state())
            runCurrent()
            vm.draw()
            runCurrent()
            assertEquals(if (result is CommandSendResult.NotSent) ActionStatus.NOT_SENT else ActionStatus.UNCONFIRMED,
                vm.uiState.value.action)
            assertEquals(state(), vm.uiState.value.match)
            if (result is CommandSendResult.Unconfirmed) {
                assertFalse(vm.uiState.value.connected)
                assertTrue(vm.uiState.value.feedback.contains("may have changed"))
            } else {
                socket.messages.close()
                runCurrent()
                assertFalse(vm.uiState.value.connected)
                assertEquals(ActionStatus.NOT_SENT, vm.uiState.value.action)
                assertEquals("Not sent", vm.uiState.value.feedback)
            }
        }
    }

    @Test
    fun `loss after sending is unconfirmed and never retries the command`() = runTest {
        val socket = Socket()
        val vm = MatchViewModel(session, socket, Api(), backgroundScope)
        vm.connect("m1")
        socket.messages.send(state())
        runCurrent()
        vm.pass()
        runCurrent()
        socket.messages.close()
        runCurrent()
        assertEquals(ActionStatus.UNCONFIRMED, vm.uiState.value.action)
        assertEquals(state(), vm.uiState.value.match)
        assertEquals(1, socket.commands.size)
        assertFalse(vm.uiState.value.connected)
    }

    @Test
    fun `missing acknowledgment times out as unconfirmed, never rejection`() = runTest {
        val socket = Socket()
        val vm = MatchViewModel(session, socket, Api(), backgroundScope, timeoutMillis = 100)
        vm.connect("m1")
        socket.messages.send(state())
        runCurrent()
        vm.pass()
        runCurrent()
        advanceTimeBy(101)
        runCurrent()
        assertEquals(ActionStatus.UNCONFIRMED, vm.uiState.value.action)
        assertFalse(vm.uiState.value.connected)
        assertEquals(1, socket.commands.size)
    }

    @Test
    fun `no initial state times out and disconnected submission is known not sent`() = runTest {
        val socket = Socket()
        val vm = MatchViewModel(session, socket, Api(), backgroundScope, timeoutMillis = 100)
        vm.connect("m1")
        runCurrent()
        advanceTimeBy(101)
        runCurrent()
        assertFalse(vm.uiState.value.connecting)
        assertFalse(vm.uiState.value.connected)
        vm.draw()
        assertEquals(ActionStatus.NOT_SENT, vm.uiState.value.action)
        assertTrue(socket.commands.isEmpty())
    }

    @Test
    fun `blocked sending times out as uncertain instead of hanging the controls`() = runTest {
        val socket = Socket().apply { sendDelayMillis = 1000 }
        val vm = MatchViewModel(session, socket, Api(), backgroundScope, timeoutMillis = 100)
        vm.connect("m1")
        socket.messages.send(state())
        runCurrent()
        vm.pass()
        runCurrent()
        advanceTimeBy(101)
        runCurrent()
        assertEquals(ActionStatus.UNCONFIRMED, vm.uiState.value.action)
        assertFalse(vm.uiState.value.connected)
    }

    @Test
    fun `reconnect refreshes state without claiming the uncertain action succeeded or resending it`() = runTest {
        val socket = Socket()
        val vm = MatchViewModel(session, socket, Api(), backgroundScope)
        vm.connect("m1")
        socket.messages.send(state())
        runCurrent()
        vm.pass()
        runCurrent()
        vm.disconnect()
        runCurrent()
        assertEquals(ActionStatus.UNCONFIRMED, vm.uiState.value.action)
        vm.connect("m1")
        socket.messages.send(state().copy(version = 8))
        runCurrent()
        assertTrue(vm.uiState.value.connected)
        assertEquals(8, vm.uiState.value.match!!.version)
        assertEquals(ActionStatus.UNCONFIRMED, vm.uiState.value.action)
        assertTrue(vm.uiState.value.feedback.contains("remains unconfirmed"))
        assertEquals(1, socket.commands.size)
    }

    @Test
    fun `creation forwards the exact configuration and seat ordered roster without inventing rules`() = runTest {
        val socket = Socket()
        val api = Api()
        val vm = MatchViewModel(session, socket, api, backgroundScope)
        vm.create(MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP, "p1\np2, p3 p4")
        runCurrent()
        assertEquals(CreateMatchRequest(MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP, listOf("p1", "p2", "p3", "p4")), api.request)
        assertEquals(session.token, api.token)
        assertEquals("m1" to session.token, socket.connection)
        socket.messages.send(state().copy(activeSeatNumber = 2))
        runCurrent()
        vm.pass()
        assertTrue(socket.commands.isEmpty())
        assertFalse(vm.uiState.value.canAct)
    }

    @Test
    fun `old snapshots cannot roll confirmed state backwards and finished games disable actions`() = runTest {
        val socket = Socket()
        val vm = MatchViewModel(session, socket, Api(), backgroundScope)
        vm.connect("m1")
        socket.messages.send(state())
        socket.messages.send(state().copy(version = 6))
        runCurrent()
        assertEquals(7, vm.uiState.value.match!!.version)
        socket.messages.send(state().copy(status = MatchStatusDto.FINISHED))
        runCurrent()
        vm.draw()
        assertFalse(vm.uiState.value.canAct)
        assertTrue(socket.commands.isEmpty())
        vm.leaveMatch()
        runCurrent()
        assertNull(vm.uiState.value.match)
    }

    @Test
    fun `result labels cover individual winners, partial ties and partnership totals`() {
        val win = state().copy(result = MatchResultDto(EndReasonDto.EMPTY_HAND,
            mapOf(1 to ParticipantOutcomeDto.WIN, 2 to ParticipantOutcomeDto.LOSS)))
        assertEquals("Seat 1 wins — empty hand", resultText(win))
        val tie = state(MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL).copy(result = MatchResultDto(
            EndReasonDto.BLOCKED, mapOf(1 to ParticipantOutcomeDto.DRAW, 2 to ParticipantOutcomeDto.DRAW,
                3 to ParticipantOutcomeDto.LOSS), mapOf(1 to 5, 2 to 5, 3 to 8)))
        assertTrue(resultText(tie).contains("Draw"))
        assertTrue(resultText(tie).contains("Seat 3: 8 pips"))
        val team = state(MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP).copy(result = MatchResultDto(
            EndReasonDto.BLOCKED, mapOf(1 to ParticipantOutcomeDto.WIN, 3 to ParticipantOutcomeDto.WIN,
                2 to ParticipantOutcomeDto.LOSS, 4 to ParticipantOutcomeDto.LOSS),
            mapOf(1 to 4, 3 to 8, 2 to 7, 4 to 9)))
        assertTrue(resultText(team).contains("Team 1 wins"))
        assertTrue(resultText(team).contains("Team 1: 12 pips"))
        assertTrue(resultText(team).contains("Team 2: 16 pips"))
        assertEquals(3, MatchConfigurationDto.entries.map(::configurationLabel).distinct().size)
    }
}
