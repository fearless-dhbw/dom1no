package dom1no.client.social

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class JvmHttpSocialApiClientTest {
    private lateinit var server: HttpServer
    private lateinit var baseUrl: String

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress(0), 0)
        server.executor = Executors.newSingleThreadExecutor()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    @Test
    fun `search decodes protobuf response`() = kotlinx.coroutines.runBlocking {
        server.createContext("/api/players") { exchange ->
            assertEquals("GET", exchange.requestMethod)
            assertTrue(exchange.requestHeaders.getFirst("Accept").contains(PROTOBUF_MEDIA_TYPE))
            val response = PlayerSearchResponse(listOf(PlayerSummary("id-1", "PLAYER2")))
            exchange.respondProtobuf(ProtoBuf.encodeToByteArray(response))
        }
        server.start()

        val client = JvmHttpSocialApiClient(baseUrl, "PLAYER1", "test-password")
        val response = client.searchPlayers("PLAYER")

        assertEquals(listOf("PLAYER2"), response.players.map { it.username })
    }

    @Test
    fun `send friend request decodes outcome`() = kotlinx.coroutines.runBlocking {
        server.createContext("/api/friend-requests") { exchange ->
            assertEquals("POST", exchange.requestMethod)
            assertEquals(PROTOBUF_MEDIA_TYPE, exchange.requestHeaders.getFirst("Content-Type"))
            val response = SendFriendRequestResponse(SendFriendRequestOutcome.SENT)
            exchange.respondProtobuf(ProtoBuf.encodeToByteArray(response))
        }
        server.start()

        val client = JvmHttpSocialApiClient(baseUrl, "PLAYER1", "test-password")
        val response = client.sendFriendRequest(CreateFriendRequest("recipient-id"))

        assertEquals(SendFriendRequestOutcome.SENT, response.outcome)
    }

    @Test
    fun `pending requests endpoint decodes protobuf response`() = kotlinx.coroutines.runBlocking {
        server.createContext("/api/friend-requests") { exchange ->
            assertEquals("GET", exchange.requestMethod)
            exchange.respondProtobuf(ProtoBuf.encodeToByteArray(FriendRequestListResponse()))
        }
        server.start()

        val client = JvmHttpSocialApiClient(baseUrl, "PLAYER1", "test-password")
        val response = client.pendingRequests()

        assertTrue(response.incoming.isEmpty())
        assertTrue(response.outgoing.isEmpty())
    }
}

private fun HttpExchange.respondProtobuf(payload: ByteArray) {
    responseHeaders.add("Content-Type", PROTOBUF_MEDIA_TYPE)
    sendResponseHeaders(200, payload.size.toLong())
    responseBody.use { it.write(payload) }
}
