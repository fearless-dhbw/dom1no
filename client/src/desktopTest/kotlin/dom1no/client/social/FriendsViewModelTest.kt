package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestDto
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FriendsViewModelTest {

    private val player1 = PlayerSummary(playerId = "00000000-0000-4000-8000-000000000001", username = "PLAYER1")
    private val player2 = PlayerSummary(playerId = "00000000-0000-4000-8000-000000000002", username = "PLAYER2")
    private val player3 = PlayerSummary(playerId = "00000000-0000-4000-8000-000000000003", username = "PLAYER3")

    @Test
    fun `search fills results with enabled send actions`() = runTest {
        val api = FakeSocialApiClient(
            searchResults = mapOf("player" to listOf(player2, player3)),
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("  player  ")
        viewModel.search()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNull(state.feedback)
        assertEquals(listOf("PLAYER2", "PLAYER3"), state.players.map { it.player.username })
        assertTrue(state.players.all { it.actionEnabled && it.actionLabel == "Send request" && !it.hasIncomingRequest })
    }

    @Test
    fun `blank query asks for input and clears previous results without calling api`() = runTest {
        val api = FakeSocialApiClient(
            searchResults = mapOf("player" to listOf(player2)),
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player")
        viewModel.search()
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.players.size)

        viewModel.onQueryChanged("   ")
        viewModel.search()
        advanceUntilIdle()

        assertEquals(1, api.searchCalls)
        assertEquals("Enter a username to search.", viewModel.state.value.feedback)
        assertTrue(viewModel.state.value.players.isEmpty())
    }

    @Test
    fun `empty search results show empty feedback`() = runTest {
        val api = FakeSocialApiClient()
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("nobody")
        viewModel.search()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.players.isEmpty())
        assertEquals("No matching account found.", viewModel.state.value.feedback)
    }

    @Test
    fun `send friend request SENT disables row and records outgoing request`() = runTest {
        val created = FriendRequestDto(
            requestId = "req-1",
            sender = player1,
            recipient = player2,
            status = FriendRequestStatus.PENDING,
            createdAtEpochMillis = 1_700_000_000_000L,
        )
        val api = FakeSocialApiClient(
            searchResults = mapOf("player2" to listOf(player2)),
            sendHandler = { SendFriendRequestResponse(SendFriendRequestOutcome.SENT, created) },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player2")
        viewModel.search()
        advanceUntilIdle()

        viewModel.sendFriendRequest(player2.playerId, player2.username)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("Request pending", state.players.single().actionLabel)
        assertFalse(state.players.single().actionEnabled)
        assertEquals("Request sent to PLAYER2.", state.feedback)
        assertEquals(listOf(created), state.outgoingRequests)
    }

    @Test
    fun `send friend request ALREADY_PENDING disables row with pending label`() = runTest {
        val api = FakeSocialApiClient(
            searchResults = mapOf("player2" to listOf(player2)),
            sendHandler = { SendFriendRequestResponse(SendFriendRequestOutcome.ALREADY_PENDING) },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player2")
        viewModel.search()
        advanceUntilIdle()

        viewModel.sendFriendRequest(player2.playerId, player2.username)
        advanceUntilIdle()

        val row = viewModel.state.value.players.single()
        assertEquals("Request pending", row.actionLabel)
        assertFalse(row.actionEnabled)
        assertEquals("A request to PLAYER2 is already pending.", viewModel.state.value.feedback)
    }

    @Test
    fun `send friend request ALREADY_FRIENDS disables row with friends label`() = runTest {
        val api = FakeSocialApiClient(
            searchResults = mapOf("player2" to listOf(player2)),
            sendHandler = { SendFriendRequestResponse(SendFriendRequestOutcome.ALREADY_FRIENDS) },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player2")
        viewModel.search()
        advanceUntilIdle()

        viewModel.sendFriendRequest(player2.playerId, player2.username)
        advanceUntilIdle()

        val row = viewModel.state.value.players.single()
        assertEquals("Already friends", row.actionLabel)
        assertFalse(row.actionEnabled)
        assertEquals("PLAYER2 is already your friend.", viewModel.state.value.feedback)
    }

    @Test
    fun `send friend request INCOMING_REQUEST_PENDING keeps row actionable and records incoming request`() = runTest {
        val existingIncoming = FriendRequestDto(
            requestId = "req-incoming-1",
            sender = player2,
            recipient = player1,
            status = FriendRequestStatus.PENDING,
            createdAtEpochMillis = 1_700_000_000_123L,
        )
        val api = FakeSocialApiClient(
            searchResults = mapOf("player2" to listOf(player2)),
            sendHandler = { SendFriendRequestResponse(SendFriendRequestOutcome.INCOMING_REQUEST_PENDING, existingIncoming) },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player2")
        viewModel.search()
        advanceUntilIdle()

        viewModel.sendFriendRequest(player2.playerId, player2.username)
        advanceUntilIdle()

        val state = viewModel.state.value
        val row = state.players.single()
        assertEquals("View incoming request", row.actionLabel)
        assertTrue(row.actionEnabled)
        assertTrue(row.hasIncomingRequest)
        assertEquals("Incoming request from PLAYER2 already exists.", state.feedback)
        assertEquals(listOf(existingIncoming), state.incomingRequests)
    }

    @Test
    fun `send friend request SELF_REQUEST surfaces domain feedback`() = runTest {
        val api = FakeSocialApiClient(
            searchResults = mapOf("player1" to listOf(player1)),
            sendHandler = { SendFriendRequestResponse(SendFriendRequestOutcome.SELF_REQUEST) },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player1")
        viewModel.search()
        advanceUntilIdle()

        viewModel.sendFriendRequest(player1.playerId, player1.username)
        advanceUntilIdle()

        val row = viewModel.state.value.players.single()
        assertEquals("Send request", row.actionLabel)
        assertTrue(row.actionEnabled)
        assertEquals("You cannot send a request to yourself.", viewModel.state.value.feedback)
    }

    @Test
    fun `send friend request network failure reports unconfirmed status without false confirmation`() = runTest {
        val api = FakeSocialApiClient(
            searchResults = mapOf("player2" to listOf(player2)),
            sendHandler = { throw IllegalStateException("Connection dropped") },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.onQueryChanged("player2")
        viewModel.search()
        advanceUntilIdle()

        viewModel.sendFriendRequest(player2.playerId, player2.username)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals("Send request", state.players.single().actionLabel)
        assertTrue(state.players.single().actionEnabled)
        assertTrue(state.feedback?.contains("unconfirmed", ignoreCase = true) == true)
    }

    @Test
    fun `refreshPendingRequests loads incoming and outgoing lists and handles errors`() = runTest {
        val incoming = FriendRequestDto(
            requestId = "req-in",
            sender = player2,
            recipient = player1,
            status = FriendRequestStatus.PENDING,
            createdAtEpochMillis = 1_700_000_001_000L,
        )
        val outgoing = FriendRequestDto(
            requestId = "req-out",
            sender = player1,
            recipient = player3,
            status = FriendRequestStatus.PENDING,
            createdAtEpochMillis = 1_700_000_002_000L,
        )
        var failPending = false
        val api = FakeSocialApiClient(
            pendingHandler = {
                if (failPending) throw IllegalStateException("Unavailable")
                FriendRequestListResponse(incoming = listOf(incoming), outgoing = listOf(outgoing))
            },
        )
        val viewModel = FriendsViewModel(api = api, scope = this)

        viewModel.refreshPendingRequests()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoadingRequests)
        assertNull(viewModel.state.value.requestsError)
        assertEquals(listOf(incoming), viewModel.state.value.incomingRequests)
        assertEquals(listOf(outgoing), viewModel.state.value.outgoingRequests)

        failPending = true
        viewModel.refreshPendingRequests()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoadingRequests)
        assertEquals("Could not load pending requests. Please try again.", viewModel.state.value.requestsError)
    }

    private class FakeSocialApiClient(
        private val searchResults: Map<String, List<PlayerSummary>> = emptyMap(),
        private val sendHandler: suspend (CreateFriendRequest) -> SendFriendRequestResponse = {
            SendFriendRequestResponse(SendFriendRequestOutcome.SENT)
        },
        private val pendingHandler: suspend () -> FriendRequestListResponse = {
            FriendRequestListResponse()
        },
    ) : SocialApiClient {
        var searchCalls: Int = 0
            private set

        override suspend fun searchPlayers(query: String): PlayerSearchResponse {
            searchCalls += 1
            return PlayerSearchResponse(searchResults[query.lowercase()].orEmpty())
        }

        override suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse =
            sendHandler(body)

        override suspend fun pendingRequests(): FriendRequestListResponse =
            pendingHandler()
    }
}
