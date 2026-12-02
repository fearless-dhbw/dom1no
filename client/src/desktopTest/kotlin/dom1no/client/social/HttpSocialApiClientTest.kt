package dom1no.client.social

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestDto
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class HttpSocialApiClientTest {

    private lateinit var server: HttpServer
    private lateinit var executor: ExecutorService
    private lateinit var httpClient: HttpClient
    private lateinit var baseUrl: String

    @BeforeEach
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        executor = Executors.newSingleThreadExecutor()
        server.executor = executor
        baseUrl = "http://127.0.0.1:${server.address.port}"
        httpClient = HttpClient(CIO)
    }

    @AfterEach
    fun tearDown() {
        httpClient.close()
        server.stop(0)
        executor.shutdownNow()
    }

    @Test
    fun `searchPlayers sends bearer header, protobuf accept, and URL-encoded query`() = runBlocking {
        val capturedAuth = AtomicReference<String?>()
        val capturedAccept = AtomicReference<String?>()
        val capturedRawQuery = AtomicReference<String?>()

        server.createContext("/api/players") { exchange ->
            assertEquals("GET", exchange.requestMethod)
            capturedAuth.set(exchange.requestHeaders.getFirst("Authorization"))
            capturedAccept.set(exchange.requestHeaders.getFirst("Accept"))
            capturedRawQuery.set(exchange.requestURI.rawQuery)
            val payload = ProtobufCodec.encode(
                PlayerSearchResponse(listOf(PlayerSummary("id-2", "PLAYER 2+test&x"))),
            )
            exchange.respondProtobuf(200, payload)
        }
        server.start()

        val client = HttpSocialApiClient(httpClient, "$baseUrl/", "secret-token")
        val response = client.searchPlayers("PLAYER 2+test&x")

        assertEquals("Bearer secret-token", capturedAuth.get())
        assertTrue(capturedAccept.get().orEmpty().contains(ProtobufCodec.CONTENT_TYPE))
        val rawQuery = capturedRawQuery.get().orEmpty()
        assertTrue(rawQuery.startsWith("q="), "Expected query parameter q, got: $rawQuery")
        assertEquals(
            "PLAYER 2+test&x",
            URLDecoder.decode(rawQuery.removePrefix("q="), StandardCharsets.UTF_8),
        )
        assertEquals(listOf("PLAYER 2+test&x"), response.players.map { it.username })
    }

    @Test
    fun `sendFriendRequest sends protobuf headers and decodes 201, 200, 409, 400, and 404 outcomes`() = runBlocking {
        val sender = PlayerSummary("id-1", "PLAYER1")
        val recipient = PlayerSummary("id-2", "PLAYER2")
        val sampleRequest = FriendRequestDto(
            requestId = "req-1",
            sender = sender,
            recipient = recipient,
            status = FriendRequestStatus.PENDING,
            createdAtEpochMillis = 1_700_000_000_000L,
        )
        val cases = listOf(
            201 to SendFriendRequestResponse(SendFriendRequestOutcome.SENT, sampleRequest),
            200 to SendFriendRequestResponse(SendFriendRequestOutcome.INCOMING_REQUEST_PENDING, sampleRequest),
            409 to SendFriendRequestResponse(SendFriendRequestOutcome.ALREADY_PENDING),
            409 to SendFriendRequestResponse(SendFriendRequestOutcome.ALREADY_FRIENDS),
            400 to SendFriendRequestResponse(SendFriendRequestOutcome.SELF_REQUEST),
            404 to SendFriendRequestResponse(SendFriendRequestOutcome.RECIPIENT_NOT_FOUND),
        )
        val nextCase = AtomicReference(cases.first())
        val capturedAuth = AtomicReference<String?>()
        val capturedContentType = AtomicReference<String?>()
        val capturedAccept = AtomicReference<String?>()
        val capturedBody = AtomicReference<CreateFriendRequest?>()

        server.createContext("/api/friend-requests") { exchange ->
            assertEquals("POST", exchange.requestMethod)
            capturedAuth.set(exchange.requestHeaders.getFirst("Authorization"))
            capturedContentType.set(exchange.requestHeaders.getFirst("Content-Type"))
            capturedAccept.set(exchange.requestHeaders.getFirst("Accept"))
            capturedBody.set(ProtobufCodec.decode<CreateFriendRequest>(exchange.requestBody.use { it.readBytes() }))
            val (status, response) = nextCase.get()
            exchange.respondProtobuf(status, ProtobufCodec.encode(response))
        }
        server.start()

        val client = HttpSocialApiClient(httpClient, baseUrl, "bearer-token-123")
        for (case in cases) {
            nextCase.set(case)
            val result = client.sendFriendRequest(CreateFriendRequest(recipient.playerId))
            assertEquals("Bearer bearer-token-123", capturedAuth.get())
            assertTrue(capturedContentType.get().orEmpty().startsWith(ProtobufCodec.CONTENT_TYPE))
            assertTrue(capturedAccept.get().orEmpty().contains(ProtobufCodec.CONTENT_TYPE))
            assertEquals(CreateFriendRequest(recipient.playerId), capturedBody.get())
            assertEquals(case.second, result, "Failed for HTTP ${case.first} / ${case.second.outcome}")
        }
    }

    @Test
    fun `sendFriendRequest throws on 500 server error`() {
        server.createContext("/api/friend-requests") { exchange ->
            val body = "internal error".toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/plain")
            exchange.sendResponseHeaders(500, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()

        val client = HttpSocialApiClient(httpClient, baseUrl, "bearer-token-123")
        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                client.sendFriendRequest(CreateFriendRequest("id-2"))
            }
        }
    }

    @Test
    fun `pendingRequests sends bearer header and decodes incoming and outgoing requests`() = runBlocking {
        val player1 = PlayerSummary("id-1", "PLAYER1")
        val player2 = PlayerSummary("id-2", "PLAYER2")
        val player3 = PlayerSummary("id-3", "PLAYER3")
        val expected = FriendRequestListResponse(
            incoming = listOf(
                FriendRequestDto("req-in", player2, player1, FriendRequestStatus.PENDING, 1000L),
            ),
            outgoing = listOf(
                FriendRequestDto("req-out", player1, player3, FriendRequestStatus.PENDING, 2000L),
            ),
        )
        val capturedAuth = AtomicReference<String?>()
        val capturedAccept = AtomicReference<String?>()

        server.createContext("/api/friend-requests") { exchange ->
            assertEquals("GET", exchange.requestMethod)
            capturedAuth.set(exchange.requestHeaders.getFirst("Authorization"))
            capturedAccept.set(exchange.requestHeaders.getFirst("Accept"))
            exchange.respondProtobuf(200, ProtobufCodec.encode(expected))
        }
        server.start()

        val client = HttpSocialApiClient(httpClient, baseUrl, "pending-token")
        val actual = client.pendingRequests()

        assertEquals("Bearer pending-token", capturedAuth.get())
        assertTrue(capturedAccept.get().orEmpty().contains(ProtobufCodec.CONTENT_TYPE))
        assertEquals(expected, actual)
    }
}

private fun HttpExchange.respondProtobuf(status: Int, payload: ByteArray) {
    responseHeaders.add("Content-Type", ProtobufCodec.CONTENT_TYPE)
    responseHeaders.add("Connection", "close")
    sendResponseHeaders(status, payload.size.toLong())
    responseBody.use { it.write(payload) }
}
