package dom1no.server.gameplay

import dom1no.shared.auth.AuthCredentials
import dom1no.shared.auth.AuthSession
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.*
import dom1no.server.PostgresTestcontainer
import dom1no.server.acceptance.DUC01Games
import dom1no.server.domain.BoardEnd
import dom1no.server.domain.MatchConfiguration
import dom1no.server.domain.Tile
import dom1no.server.service.MatchActionResult
import dom1no.server.service.MatchService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.core.io.ClassPathResource
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.WebSocket
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.sql.DataSource

/** Docker-free transport regression; production V2 SQL runs against H2's PostgreSQL mode. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = [
    "spring.datasource.url=jdbc:h2:mem:gameplay;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop",
])
class MatchTransportIntegrationTest : MatchTransportTests()

/** Runs the same assertions with the full Flyway migration chain and real PostgreSQL. Requires Docker. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestcontainer::class)
class MatchPostgresIntegrationTest : MatchTransportTests()

/** Real HTTP authentication/creation and binary WebSocket transport; no mocked engine or handler. */
abstract class MatchTransportTests {
    @LocalServerPort private var port: Int = 0
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var dataSource: DataSource
    @Autowired private lateinit var gateway: MatchGateway
    @Autowired private lateinit var outcomes: MatchOutcomeRepository
    @Autowired private lateinit var records: MatchRepository
    private val http = HttpClient.newHttpClient()
    private val sockets = mutableListOf<Socket>()
    private val base get() = "http://localhost:$port"

    @BeforeEach
    fun schema() {
        jdbc.execute("DROP TABLE IF EXISTS match_participants")
        jdbc.execute("DROP TABLE IF EXISTS matches")
        // Run the production outcome migration verbatim (the existing V1 uses PG-only indexes).
        ResourceDatabasePopulator(ClassPathResource("db/migration/V2__match_outcomes.sql")).execute(dataSource)
    }

    @org.junit.jupiter.api.AfterEach
    fun closeSockets() {
        sockets.forEach { it.ws.abort() }
        sockets.clear()
    }

    private fun player(): AuthSession {
        val name = "p" + UUID.randomUUID().toString().replace("-", "").take(20)
        val response = post("/api/auth/register", ProtobufCodec.encode(AuthCredentials(name, UUID.randomUUID().toString())))
        assertEquals(201, response.statusCode())
        return ProtobufCodec.decode(response.body())
    }

    private fun post(path: String, bytes: ByteArray, token: String? = null): HttpResponse<ByteArray> {
        val request = HttpRequest.newBuilder(URI.create("$base$path"))
            .header("Content-Type", ProtobufCodec.CONTENT_TYPE)
            .header("Accept", ProtobufCodec.CONTENT_TYPE)
            .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
        token?.let { request.header("Authorization", "Bearer $it") }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofByteArray())
    }

    private fun create(players: List<AuthSession>, configuration: MatchConfigurationDto): String {
        val response = post("/api/matches", ProtobufCodec.encode(CreateMatchRequest(
            configuration, players.map { it.player.playerId },
        )), players.first().token)
        assertEquals(201, response.statusCode(), String(response.body()))
        return ProtobufCodec.decode<CreatedMatch>(response.body()).matchId
    }

    private inner class Socket(matchId: String, token: String) : WebSocket.Listener {
        val events = LinkedBlockingQueue<Any>()
        private val buffer = ByteArrayOutputStream()
        val ws: WebSocket = http.newWebSocketBuilder()
            .header("Authorization", "Bearer $token")
            .buildAsync(URI.create("ws://localhost:$port/ws/matches?matchId=$matchId"), this)
            .get(10, TimeUnit.SECONDS)

        override fun onOpen(webSocket: WebSocket) { webSocket.request(1) }
        override fun onBinary(webSocket: WebSocket, data: ByteBuffer, last: Boolean): CompletableFuture<*>? {
            val bytes = ByteArray(data.remaining())
            data.get(bytes)
            buffer.write(bytes)
            if (last) {
                events.add(ProtobufCodec.decode<MatchServerMessage>(buffer.toByteArray()))
                buffer.reset()
            }
            webSocket.request(1)
            return null
        }
        override fun onClose(webSocket: WebSocket, statusCode: Int, reason: String): CompletableFuture<*>? {
            events.add(statusCode)
            return null
        }
        override fun onError(webSocket: WebSocket, error: Throwable) { events.add(error) }
        fun next(): Any = events.poll(10, TimeUnit.SECONDS) ?: error("No WebSocket response")
        fun state() = next() as MatchServerMessage.MatchState
        fun send(command: MatchCommand) {
            ws.sendBinary(ByteBuffer.wrap(ProtobufCodec.encode<MatchCommand>(command)), true).join()
        }
    }

    private fun connect(matchId: String, player: AuthSession) =
        Socket(matchId, player.token).also { sockets.add(it) }

    private fun nextCommand(state: MatchServerMessage.MatchState): MatchCommand {
        val left = state.boardTiles.first().leftPip
        val right = state.boardTiles.last().rightPip
        val tile = state.ownHand.firstOrNull {
            it.lowPip == left || it.highPip == left || it.lowPip == right || it.highPip == right
        }
        return if (tile != null) {
            MatchCommand.PlaceTile(state.matchId, state.version, tile,
                if (tile.lowPip == left || tile.highPip == left) BoardEndDto.LEFT else BoardEndDto.RIGHT)
        } else if (state.boneyardCount > 0) {
            MatchCommand.DrawTile(state.matchId, state.version)
        } else {
            MatchCommand.PassTurn(state.matchId, state.version)
        }
    }

    @Test
    fun `creation requires authentication, membership, registered distinct players and exact configuration size`() {
        val players = List(3) { player() }
        fun request(ids: List<String>, token: String? = players[0].token) =
            post("/api/matches", ProtobufCodec.encode(CreateMatchRequest(
                MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL, ids,
            )), token).statusCode()
        val ids = players.map { it.player.playerId }
        assertEquals(401, request(ids.take(2), null))
        assertEquals(403, request(ids.drop(1)))
        assertEquals(400, request(listOf(ids[0], ids[0])))
        assertEquals(400, request(ids))
        assertEquals(400, request(listOf(ids[0], UUID.randomUUID().toString())))
        assertEquals(400, request(listOf(ids[0], "invalid")))
    }

    @Test
    fun `auth responses remain protobuf for login success and credential failure`() {
        val name = "p" + UUID.randomUUID().toString().replace("-", "").take(20)
        val credentials = AuthCredentials(name, UUID.randomUUID().toString())
        assertEquals(201, post("/api/auth/register", ProtobufCodec.encode(credentials)).statusCode())
        val login = post("/api/auth/login", ProtobufCodec.encode(credentials))
        assertEquals(200, login.statusCode())
        assertEquals(name, ProtobufCodec.decode<AuthSession>(login.body()).player.username)
        val rejected = post("/api/auth/login", ProtobufCodec.encode(credentials.copy(password = UUID.randomUUID().toString())))
        assertEquals(401, rejected.statusCode())
        assertEquals("INVALID_CREDENTIALS", ProtobufCodec.decode<dom1no.shared.auth.ApiErrorResponse>(rejected.body()).code)
    }

    @Test
    fun `blocked outcomes retain individual and team ties and failed writes roll back atomically`() {
        val games = listOf(
            MatchConfiguration.TWO_PLAYER_INDIVIDUAL to DUC01Games.blockedTwoPlayers,
            MatchConfiguration.THREE_PLAYER_INDIVIDUAL to DUC01Games.blockedThreePlayers,
            MatchConfiguration.FOUR_PLAYER_PARTNERSHIP to DUC01Games.blockedTeamWin,
            MatchConfiguration.FOUR_PLAYER_PARTNERSHIP to DUC01Games.blockedTeamTie,
        )
        games.forEach { (configuration, game) ->
            val participants = List(configuration.seatCount) { player().player.playerId }
            val id = UUID.randomUUID().toString()
            val engine = MatchService()
            fun tile(value: String) = Tile(value[0] - '0', value[1] - '0')
            engine.startMatch(id, configuration, participants, game.deck.split(" ").map(::tile))
            game.prelude.trim().lines().forEach { line ->
                val parts = line.trim().split(Regex("\\s+"))
                val actor = participants[parts[0].drop(1).toInt()]
                val version = engine.view(id, actor)!!.version
                val result = when (parts[0].first()) {
                    'p' -> engine.place(id, actor, version, tile(parts[1]),
                        if (parts[2] == "L") BoardEnd.LEFT else BoardEnd.RIGHT)
                    'd' -> engine.draw(id, actor, version)
                    else -> engine.pass(id, actor, version)
                }
                assertTrue(result is MatchActionResult.Accepted)
            }
            val before = engine.view(id, participants[0])!!
            val actor = participants[before.activeSeatNumber - 1]
            val terminal = (engine.pass(id, actor, before.version) as MatchActionResult.Accepted).state
            // A foreign-key failure must not leave the parent record half-written.
            val invalid = terminal.copy(seats = terminal.seats.mapIndexed { index, seat ->
                if (index == 0) seat.copy(participantId = UUID.randomUUID().toString()) else seat
            })
            assertThrows(org.springframework.dao.DataIntegrityViolationException::class.java) { outcomes.save(invalid) }
            assertFalse(records.existsById(UUID.fromString(id)))
            outcomes.save(terminal)
            outcomes.save(terminal)
            val saved = records.findById(UUID.fromString(id)).orElseThrow()
            assertEquals(terminal.result!!.endReason, saved.endReason)
            saved.participants.forEach { seat ->
                assertEquals(terminal.result.remainingPips[seat.seatNumber], seat.remainingPips)
                assertEquals(terminal.result.outcomes[seat.seatNumber], seat.outcome)
                assertEquals(terminal.seats[seat.seatNumber - 1].teamNumber, seat.teamNumber)
            }
        }
    }

    @Test
    fun `handshake rejects invalid tokens and sockets reject outsiders and unknown matches`() {
        val players = List(2) { player() }
        val id = create(players, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL)
        assertThrows(Exception::class.java) { Socket(id, "invalid") }
        assertEquals(1008, connect(id, player()).next())
        assertEquals(1008, connect(UUID.randomUUID().toString(), players[0]).next())
    }

    @Test
    fun `all variants play to durable outcomes with recipient scoped live delivery`() {
        for (configuration in MatchConfigurationDto.entries) {
            val count = configuration.ordinal + 2
            val players = List(count) { player() }
            val id = create(players, configuration)
            val clients = players.map { connect(id, it) }
            var states = clients.map { it.state() }
            fun assertProjections() {
                states.forEachIndexed { index, state ->
                    assertEquals(configuration, state.configuration)
                    assertEquals(index + 1, state.seatNumber)
                    assertEquals(gateway.service.view(id, players[index].player.playerId)!!.toMessage(), state)
                    assertEquals(state.handCounts[index], state.ownHand.size)
                    assertEquals(if (count == 4) index % 2 + 1 else null, state.seats[index].teamNumber)
                }
                assertEquals(count, states.map { it.seatNumber }.distinct().size)
                val privateTiles = states.flatMap { it.ownHand }
                assertEquals(privateTiles.size, privateTiles.toSet().size)
                assertEquals(28, privateTiles.size + states[0].boardTiles.size + states[0].boneyardCount)
            }
            assertProjections()
            var turns = 0
            while (states[0].status != MatchStatusDto.FINISHED && turns++ < 500) {
                val state = states[0]
                val actor = state.activeSeatNumber - 1
                val own = states[actor]
                clients[actor].send(nextCommand(own))
                states = clients.map { it.state() }
                assertTrue(states.all { it.version == own.version + 1 })
                assertProjections()
            }
            assertTrue(turns < 500, "Match did not finish")
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM matches WHERE match_id = ?", Int::class.java, UUID.fromString(id)))
            assertEquals(count, jdbc.queryForObject("SELECT COUNT(*) FROM match_participants WHERE match_id = ?", Int::class.java, UUID.fromString(id)))
            val result = states[0].result!!
            assertEquals(result.endReason.name, jdbc.queryForObject(
                "SELECT end_reason FROM matches WHERE match_id = ?", String::class.java, UUID.fromString(id)))
            states.forEach { state ->
                assertEquals(result.outcomes.getValue(state.seatNumber).name, jdbc.queryForObject(
                    "SELECT outcome FROM match_participants WHERE match_id = ? AND seat_number = ?",
                    String::class.java, UUID.fromString(id), state.seatNumber))
            }
            // Snapshot reads/reconnects must not duplicate durable results.
            assertEquals(states[0], connect(id, players[0]).state())
        }
    }

    @Test
    fun `failed terminal persistence leaves the move unconfirmed and a later snapshot retries the write`() {
        val players = List(2) { player() }
        val id = create(players, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL)
        val clients = players.map { connect(id, it) }
        var states = clients.map { it.state() }
        jdbc.execute("DROP TABLE match_participants")
        jdbc.execute("DROP TABLE matches")
        var failed = false
        for (turn in 1..500) {
            val actor = states[0].activeSeatNumber - 1
            clients[actor].send(nextCommand(states[actor]))
            val event = clients[actor].next()
            if (event == 1011) {
                failed = true
                assertNull(clients[1 - actor].events.poll(100, TimeUnit.MILLISECONDS),
                    "No participant should receive a terminal confirmation before persistence")
                val authoritative = gateway.service.view(id, players[actor].player.playerId)!!
                assertEquals(dom1no.server.domain.MatchStatus.FINISHED, authoritative.status)
                ResourceDatabasePopulator(ClassPathResource("db/migration/V2__match_outcomes.sql")).execute(dataSource)
                assertEquals(authoritative.toMessage(), connect(id, players[actor]).state())
                assertTrue(records.existsById(UUID.fromString(id)))
                break
            }
            val next = event as MatchServerMessage.MatchState
            val other = clients[1 - actor].state()
            states = if (actor == 0) listOf(next, other) else listOf(other, next)
        }
        assertTrue(failed, "Expected terminal persistence failure")
    }

    @Test
    fun `rejections preserve state and commands cannot target another match`() {
        val players = List(2) { player() }
        val id = create(players, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL)
        val clients = players.map { connect(id, it) }
        val states = clients.map { it.state() }
        val actor = states[0].activeSeatNumber - 1
        val other = 1 - actor
        clients[other].send(MatchCommand.PassTurn(id, 0))
        assertEquals(RejectionReasonDto.NOT_YOUR_TURN, (clients[other].next() as MatchServerMessage.ActionRejected).reason)
        clients[actor].send(MatchCommand.PassTurn(id, -1))
        val rejected = clients[actor].next() as MatchServerMessage.ActionRejected
        assertEquals(RejectionReasonDto.STALE_VERSION, rejected.reason)
        assertEquals(0, rejected.currentVersion)
        assertEquals(states[actor], gateway.service.view(id, players[actor].player.playerId)!!.toMessage())
        val otherId = create(players, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL)
        val before = gateway.service.view(otherId, players[actor].player.playerId)
        clients[actor].send(MatchCommand.PassTurn(otherId, 0))
        assertEquals(1008, clients[actor].next())
        assertEquals(before, gateway.service.view(otherId, players[actor].player.playerId))
    }

    @Test
    fun `concurrent duplicate version commands accept at most one transition`() {
        val players = List(4) { player() }
        val id = create(players, MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP)
        val clients = players.map { connect(id, it) }
        val states = clients.map { it.state() }
        val actor = states[0].activeSeatNumber - 1
        val duplicate = connect(id, players[actor])
        duplicate.state()
        val state = states[actor]
        val tile = state.ownHand.firstOrNull { it.lowPip == 6 || it.highPip == 6 }
        val command: MatchCommand = if (tile == null) MatchCommand.PassTurn(id, 0)
            else MatchCommand.PlaceTile(id, 0, tile, BoardEndDto.RIGHT)
        CompletableFuture.allOf(
            CompletableFuture.runAsync { clients[actor].send(command) },
            CompletableFuture.runAsync { duplicate.send(command) },
        ).join()
        val received = listOf(clients[actor].next(), duplicate.next())
        val more = if (received.none { it is MatchServerMessage.ActionRejected }) {
            // Both sockets received the broadcast before the loser received its rejection.
            val loser = listOf(clients[actor], duplicate).firstNotNullOfOrNull {
                it.events.poll(1, TimeUnit.SECONDS)
            }
            loser
        } else null
        assertEquals(1, (received + listOfNotNull(more)).count { it is MatchServerMessage.ActionRejected })
        assertEquals(RejectionReasonDto.STALE_VERSION,
            (received + listOfNotNull(more)).filterIsInstance<MatchServerMessage.ActionRejected>().single().reason)
        assertEquals(1, gateway.service.view(id, players[actor].player.playerId)!!.version)
    }

    @Test
    fun `revoked sessions cannot act or read through an existing socket while valid sessions continue`() {
        val players = List(2) { player() }
        val id = create(players, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL)
        val clients = players.map { connect(id, it) }
        val states = clients.map { it.state() }
        val actor = states[0].activeSeatNumber - 1
        val other = 1 - actor

        assertEquals(204, post("/api/auth/logout", ByteArray(0), players[other].token).statusCode())

        // The revoked participant's socket is closed before decoding and the match state is untouched.
        val before = gateway.service.view(id, players[other].player.playerId)!!.toMessage()
        clients[other].send(nextCommand(before))
        assertEquals(1008, clients[other].next())
        assertEquals(before, gateway.service.view(id, players[other].player.playerId)!!.toMessage())

        // The still-authenticated active participant keeps playing, and the revoked socket receives nothing.
        clients[actor].send(nextCommand(states[actor]))
        assertEquals(states[actor].version + 1, clients[actor].state().version)
        assertNull(clients[other].events.poll(300, TimeUnit.MILLISECONDS))
    }

    @Test
    fun `malformed frames and invalid tiles cannot mutate authoritative state`() {
        val players = List(2) { player() }
        val id = create(players, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL)
        val socket = connect(id, players[0])
        val before = socket.state()
        socket.send(MatchCommand.PlaceTile(id, 0, TileDto(-1, 8), BoardEndDto.LEFT))
        assertEquals(1007, socket.next())
        assertEquals(before, gateway.service.view(id, players[0].player.playerId)!!.toMessage())
        val malformed = connect(id, players[0])
        malformed.state()
        malformed.ws.sendBinary(ByteBuffer.wrap(byteArrayOf(0xFF.toByte())), true).join()
        assertEquals(1007, malformed.next())
        assertEquals(before, gateway.service.view(id, players[0].player.playerId)!!.toMessage())
    }

    @Test
    fun `accepted and rejected responses correlate the exact submitted command`() {
        val players = List(4) { player() }
        val id = create(players, MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP)
        val clients = players.map { connect(id, it) }
        val states = clients.map { it.state() }
        val actor = states[0].activeSeatNumber - 1
        val state = states[actor]
        val tile = state.ownHand.firstOrNull { it.lowPip == 6 || it.highPip == 6 }
        val command: MatchCommand = if (tile == null) MatchCommand.PassTurn(id, 0, "intent-1")
            else MatchCommand.PlaceTile(id, 0, tile, BoardEndDto.RIGHT, "intent-1")
        clients[actor].send(command)
        clients.forEach { assertEquals("intent-1", it.state().acceptedCommandId) }
        clients[actor].send(MatchCommand.PassTurn(id, 0, "intent-2"))
        val rejected = clients[actor].next() as MatchServerMessage.ActionRejected
        assertEquals(RejectionReasonDto.STALE_VERSION, rejected.reason)
        assertEquals("intent-2", rejected.commandId)
    }
}
