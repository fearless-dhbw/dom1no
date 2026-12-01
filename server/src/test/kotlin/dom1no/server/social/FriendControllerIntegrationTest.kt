package dom1no.server.social

import dom1no.server.PostgresTestcontainer
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendListResponse
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.Base64
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer::class)
class FriendControllerIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val players: PlayerRepository,
    private val friendRequests: FriendRequestRepository,
    private val friendships: FriendshipRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    private val protobuf = MediaType.parseMediaType(PROTOBUF_MEDIA_TYPE)
    private lateinit var player1: Player
    private lateinit var player2: Player

    @BeforeEach
    fun seed() {
        friendships.deleteAll()
        friendRequests.deleteAll()
        players.deleteAll()
        val hash = passwordEncoder.encode(PASSWORD)!!
        player1 = players.save(Player("PLAYER1", hash))
        player2 = players.save(Player("PLAYER2", hash))
        players.save(Player("OTHER", hash))
    }

    @Test
    fun `search matches a mixed-case substring and excludes the caller`() {
        val result = search("PLAYER1", "pLaYeR").andExpect { status { isOk() } }.andReturn()

        assertEquals(listOf("PLAYER2"), result.decode<PlayerSearchResponse>().players.map { it.username })
    }

    @Test
    fun `search without matches returns an empty result`() {
        val result = search("PLAYER1", "UNKNOWN_PLAYER").andExpect { status { isOk() } }.andReturn()

        assertTrue(result.decode<PlayerSearchResponse>().players.isEmpty())
    }

    @Test
    fun `requests without valid credentials are rejected`() {
        mockMvc.get("/api/players") { param("q", "PLAYER") }.andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/players") {
            param("q", "PLAYER")
            header(HttpHeaders.AUTHORIZATION, basicAuth("PLAYER1", "wrong-password"))
        }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `sending stores one pending request for the recipient without creating a friendship`() {
        val response = send("PLAYER1", player2.id.toString())
            .andExpect { status { isCreated() } }.andReturn().decode<SendFriendRequestResponse>()

        assertEquals(SendFriendRequestOutcome.SENT, response.outcome)
        assertEquals(FriendRequestStatus.PENDING, response.request?.status)

        val inbox = get("PLAYER2", "/api/friend-requests").decode<FriendRequestListResponse>()
        assertEquals(listOf("PLAYER1"), inbox.incoming.map { it.sender.username })
        assertTrue(inbox.outgoing.isEmpty())

        assertTrue(get("PLAYER1", "/api/friends").decode<FriendListResponse>().friends.isEmpty())
        assertTrue(get("PLAYER2", "/api/friends").decode<FriendListResponse>().friends.isEmpty())
    }

    @Test
    fun `a duplicate outgoing request is rejected and only one stays pending`() {
        send("PLAYER1", player2.id.toString()).andExpect { status { isCreated() } }

        val response = send("PLAYER1", player2.id.toString())
            .andExpect { status { isConflict() } }.andReturn().decode<SendFriendRequestResponse>()

        assertEquals(SendFriendRequestOutcome.ALREADY_PENDING, response.outcome)
        assertEquals(1, pendingCount())
    }

    @Test
    fun `a self-request is rejected`() {
        val response = send("PLAYER1", player1.id.toString())
            .andExpect { status { isBadRequest() } }.andReturn().decode<SendFriendRequestResponse>()

        assertEquals(SendFriendRequestOutcome.SELF_REQUEST, response.outcome)
        assertEquals(0, pendingCount())
    }

    @Test
    fun `a request to an existing friend is rejected`() {
        friendships.save(Friendship.between(player1, player2))

        val response = send("PLAYER1", player2.id.toString())
            .andExpect { status { isConflict() } }.andReturn().decode<SendFriendRequestResponse>()

        assertEquals(SendFriendRequestOutcome.ALREADY_FRIENDS, response.outcome)
        assertEquals(0, pendingCount())
    }

    @Test
    fun `an existing incoming request is returned instead of creating a reciprocal one`() {
        val incoming = friendRequests.save(FriendRequest(sender = player2, recipient = player1))

        val response = send("PLAYER1", player2.id.toString())
            .andExpect { status { isOk() } }.andReturn().decode<SendFriendRequestResponse>()

        assertEquals(SendFriendRequestOutcome.INCOMING_REQUEST_PENDING, response.outcome)
        assertEquals(incoming.id.toString(), assertNotNull(response.request).requestId)
        assertEquals(1, pendingCount())
        assertEquals(0, friendships.count())
    }

    @Test
    fun `unknown and malformed recipients are rejected`() {
        val response = send("PLAYER1", UUID.randomUUID().toString())
            .andExpect { status { isNotFound() } }.andReturn().decode<SendFriendRequestResponse>()
        assertEquals(SendFriendRequestOutcome.RECIPIENT_NOT_FOUND, response.outcome)

        send("PLAYER1", "not-a-uuid").andExpect { status { isBadRequest() } }
        assertEquals(0, pendingCount())
    }

    @Test
    fun `the database allows only one pending request per account pair in either direction`() {
        friendRequests.saveAndFlush(FriendRequest(sender = player1, recipient = player2))

        assertThrows<DataIntegrityViolationException> {
            friendRequests.saveAndFlush(FriendRequest(sender = player2, recipient = player1))
        }
    }

    private fun search(username: String, query: String): ResultActionsDsl =
        mockMvc.get("/api/players") {
            param("q", query)
            header(HttpHeaders.AUTHORIZATION, basicAuth(username))
            accept = protobuf
        }

    private fun send(username: String, recipientId: String): ResultActionsDsl =
        mockMvc.post("/api/friend-requests") {
            header(HttpHeaders.AUTHORIZATION, basicAuth(username))
            contentType = protobuf
            accept = protobuf
            content = ProtoBuf.encodeToByteArray(CreateFriendRequest(recipientId))
        }

    private fun get(username: String, path: String): MvcResult =
        mockMvc.get(path) {
            header(HttpHeaders.AUTHORIZATION, basicAuth(username))
            accept = protobuf
        }.andExpect { status { isOk() } }.andReturn()

    private fun pendingCount(): Int =
        friendRequests.findAll().count { it.status == FriendRequestStatus.PENDING }

    private inline fun <reified T> MvcResult.decode(): T = ProtoBuf.decodeFromByteArray(response.contentAsByteArray)

    private fun basicAuth(username: String, password: String = PASSWORD): String =
        "Basic " + Base64.getEncoder().encodeToString("$username:$password".toByteArray())

    private companion object {
        const val PASSWORD = "test-password"
    }
}
