package dom1no.server.social

import dom1no.client.social.HttpSocialApiClient
import dom1no.client.transport.ClientResult
import dom1no.client.transport.HttpAuthApiClient
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.SendFriendRequestOutcome
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * End-to-end client-server verification for DUC-02 using the production Ktor
 * `HttpAuthApiClient` and `HttpSocialApiClient` with Bearer tokens against the live Spring server.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.datasource.url=jdbc:h2:mem:social-e2e;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
    ],
)
class SocialClientServerIntegrationTest @Autowired constructor(
    private val friendships: FriendshipRepository,
    private val friendRequests: FriendRequestRepository,
    private val players: PlayerRepository,
) {
    @LocalServerPort
    private var port: Int = 0

    private lateinit var http: HttpClient
    private val baseUrl: String get() = "http://127.0.0.1:$port"

    @BeforeEach
    fun setUp() {
        friendships.deleteAll()
        friendRequests.deleteAll()
        players.deleteAll()
        http = HttpClient(CIO)
    }

    @AfterEach
    fun tearDown() {
        http.close()
    }

    @Test
    fun `production Ktor clients complete DUC-02 search, request, conflict and inbox flow over Bearer auth`() = runBlocking {
        val auth = HttpAuthApiClient(http, baseUrl)
        val alice = assertIs<ClientResult.Success<*>>(auth.register("AliceDom", "secret123")).value as dom1no.shared.auth.AuthSession
        val bob = assertIs<ClientResult.Success<*>>(auth.register("BobDom", "secret123")).value as dom1no.shared.auth.AuthSession

        val aliceSocial = HttpSocialApiClient(http, baseUrl, alice.token)
        val bobSocial = HttpSocialApiClient(http, baseUrl, bob.token)

        val search = aliceSocial.searchPlayers("dom")
        assertEquals(listOf("BobDom"), search.players.map { it.username })

        val sent = aliceSocial.sendFriendRequest(CreateFriendRequest(bob.player.playerId))
        assertEquals(SendFriendRequestOutcome.SENT, sent.outcome)
        assertNotNull(sent.request)

        val duplicate = aliceSocial.sendFriendRequest(CreateFriendRequest(bob.player.playerId))
        assertEquals(SendFriendRequestOutcome.ALREADY_PENDING, duplicate.outcome)

        val reciprocal = bobSocial.sendFriendRequest(CreateFriendRequest(alice.player.playerId))
        assertEquals(SendFriendRequestOutcome.INCOMING_REQUEST_PENDING, reciprocal.outcome)

        val selfReq = aliceSocial.sendFriendRequest(CreateFriendRequest(alice.player.playerId))
        assertEquals(SendFriendRequestOutcome.SELF_REQUEST, selfReq.outcome)

        val unknown = aliceSocial.sendFriendRequest(CreateFriendRequest(UUID.randomUUID().toString()))
        assertEquals(SendFriendRequestOutcome.RECIPIENT_NOT_FOUND, unknown.outcome)

        val alicePending = aliceSocial.pendingRequests()
        assertTrue(alicePending.incoming.isEmpty())
        assertEquals(listOf("BobDom"), alicePending.outgoing.map { it.recipient.username })

        val bobPending = bobSocial.pendingRequests()
        assertEquals(listOf("AliceDom"), bobPending.incoming.map { it.sender.username })
        assertTrue(bobPending.outgoing.isEmpty())
    }
}
