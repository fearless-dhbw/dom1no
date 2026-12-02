package dom1no.client.transport

import dom1no.shared.auth.ApiErrorResponse
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.*
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.http.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.application.install
import io.ktor.server.request.receive
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.*
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicReference

/** A loopback wire fixture checks Ktor/Protobuf behavior; engine behavior is covered on the server. */
class GameplayTransportTest {
    @Test
    fun `real HTTP creation and websocket transport use bearer headers, match IDs and typed binary frames`() = runBlocking {
        val request = AtomicReference<CreateMatchRequest>()
        val httpAuth = AtomicReference<String>()
        val socketAuth = AtomicReference<String>()
        val socketMatch = AtomicReference<String>()
        val received = AtomicReference<MatchCommand>()
        val initial: MatchServerMessage = MatchServerMessage.MatchState(
            "m1", 0, MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL, 1,
            listOf(MatchParticipantDto("p1", seatNumber = 1), MatchParticipantDto("p2", seatNumber = 2)),
            listOf(TileDto(3, 6)), listOf(1, 7), listOf(PlacedTileDto(6, 6)),
            14, 1, 0, MatchStatusDto.ACTIVE,
        )
        val server = embeddedServer(io.ktor.server.cio.CIO, port = 0) {
            install(io.ktor.server.websocket.WebSockets)
            routing {
                post("/api/matches") {
                    httpAuth.set(call.request.headers[HttpHeaders.Authorization])
                    request.set(ProtobufCodec.decode<CreateMatchRequest>(call.receive<ByteArray>()))
                    call.respondBytes(ProtobufCodec.encode(CreatedMatch("m1")),
                        ContentType.parse(ProtobufCodec.CONTENT_TYPE), HttpStatusCode.Created)
                }
                webSocket("/ws/matches") {
                    socketAuth.set(call.request.headers[HttpHeaders.Authorization])
                    socketMatch.set(call.request.queryParameters["matchId"])
                    send(Frame.Binary(true, ProtobufCodec.encode<MatchServerMessage>(initial)))
                    val command = ProtobufCodec.decode<MatchCommand>((incoming.receive() as Frame.Binary).readBytes())
                    received.set(command)
                    send(Frame.Binary(true, ProtobufCodec.encode<MatchServerMessage>(
                        (initial as MatchServerMessage.MatchState).copy(version = 1,
                            acceptedCommandId = (command as MatchCommand.DrawTile).commandId))))
                    close(CloseReason(CloseReason.Codes.NORMAL, "Fixture complete"))
                }
            }
        }.start(wait = false)
        val http = HttpClient(CIO) { install(WebSockets) }
        val base = "http://127.0.0.1:${server.engine.resolvedConnectors().first().port}"
        val socket = KtorMatchSocketClient(http, base)
        try {
            val payload = CreateMatchRequest(MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL, listOf("p1", "p2"))
            assertEquals(ClientResult.Success(CreatedMatch("m1")), HttpMatchApiClient(http, base).create(payload, "token"))
            assertEquals(payload, request.get())
            assertEquals("Bearer token", httpAuth.get())
            assertTrue(socket.sendCommand(MatchCommand.DrawTile("m1", 0)) is CommandSendResult.NotSent)
            socket.connect("m1", "token")
            val messages = mutableListOf<MatchServerMessage>()
            val receiver = async {
                runCatching { socket.receiveMessages().collect { messages.add(it) } }
            }
            assertEquals(CommandSendResult.Sent, socket.sendCommand(MatchCommand.DrawTile("m1", 0, "intent-1")))
            val closed = withTimeout(5_000) { receiver.await() }
            assertTrue(closed.isFailure, "Remote closure must reach the ViewModel")
            assertEquals("Bearer token", socketAuth.get())
            assertEquals("m1", socketMatch.get())
            assertEquals(MatchCommand.DrawTile("m1", 0, "intent-1"), received.get())
            assertEquals(initial, messages.first())
            assertEquals("intent-1", (messages.last() as MatchServerMessage.MatchState).acceptedCommandId)
        } finally {
            socket.disconnect()
            http.close()
            server.stop(0, 1000)
        }
    }

    @Test
    fun `creation errors preserve protobuf feedback`() = runBlocking {
        val server = embeddedServer(io.ktor.server.cio.CIO, port = 0) {
            routing {
                post("/api/matches") {
                    call.respondBytes(ProtobufCodec.encode(ApiErrorResponse("INVALID_MATCH", "Creator must participate")),
                        ContentType.parse(ProtobufCodec.CONTENT_TYPE), HttpStatusCode.Forbidden)
                }
            }
        }.start(wait = false)
        val http = HttpClient(CIO)
        try {
            val result = HttpMatchApiClient(http, "http://127.0.0.1:${server.engine.resolvedConnectors().first().port}")
                .create(CreateMatchRequest(MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL, listOf("p2", "p3")), "token")
            assertEquals(ClientResult.Failure("Creator must participate"), result)
        } finally {
            http.close()
            server.stop(0, 1000)
        }
    }
}
