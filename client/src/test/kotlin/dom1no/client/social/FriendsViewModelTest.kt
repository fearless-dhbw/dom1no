package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FriendsViewModelTest {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `search fills results and send updates state`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val api = FakeSocialApiClient()
        val viewModel = FriendsViewModel(
            api = api,
            scope = CoroutineScope(SupervisorJob() + dispatcher),
        )

        viewModel.onQueryChanged("player")
        viewModel.search()
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.players.size)
        assertEquals("Send request", viewModel.state.value.players.first().actionLabel)

        val first = viewModel.state.value.players.first()
        viewModel.sendFriendRequest(first.player.playerId, first.player.username)
        advanceUntilIdle()

        assertEquals("Request pending", viewModel.state.value.players.first().actionLabel)
        assertFalse(viewModel.state.value.players.first().actionEnabled)
        assertEquals("Request sent to PLAYER2.", viewModel.state.value.feedback)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `blank query asks for input`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = FriendsViewModel(
            api = FakeSocialApiClient(),
            scope = CoroutineScope(SupervisorJob() + dispatcher),
        )

        viewModel.onQueryChanged("   ")
        viewModel.search()

        assertEquals("Enter a username to search.", viewModel.state.value.feedback)
        assertTrue(viewModel.state.value.players.isEmpty())
    }
}

private class FakeSocialApiClient : SocialApiClient {
    private val player2 = PlayerSummary(playerId = "00000000-0000-4000-8000-000000000002", username = "PLAYER2")
    private val other = PlayerSummary(playerId = "00000000-0000-4000-8000-000000000003", username = "OTHER")

    override suspend fun searchPlayers(query: String): PlayerSearchResponse =
        if (query.equals("player", ignoreCase = true)) {
            PlayerSearchResponse(listOf(player2, other))
        } else {
            PlayerSearchResponse(emptyList())
        }

    override suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse =
        SendFriendRequestResponse(SendFriendRequestOutcome.SENT)

    override suspend fun pendingRequests(): FriendRequestListResponse = FriendRequestListResponse()
}
