package dom1no.client

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dom1no.client.social.FriendsViewModel
import dom1no.client.social.SocialApiClient
import dom1no.client.ui.Dom1noApp
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse

fun main() = application {
    val viewModel = FriendsViewModel(PreviewSocialApiClient())
    Window(onCloseRequest = ::exitApplication, title = "dom1no - Friends") {
        App(viewModel)
    }
}

@Composable
private fun App(viewModel: FriendsViewModel) {
    MaterialTheme {
        Dom1noApp(viewModel)
    }
}

private class PreviewSocialApiClient : SocialApiClient {
    private val catalog = listOf(
        PlayerSummary("00000000-0000-4000-8000-000000000002", "PLAYER2"),
        PlayerSummary("00000000-0000-4000-8000-000000000003", "ALEX"),
        PlayerSummary("00000000-0000-4000-8000-000000000004", "JAMIE"),
    )

    override suspend fun searchPlayers(query: String): PlayerSearchResponse {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return PlayerSearchResponse(emptyList())
        return PlayerSearchResponse(catalog.filter { it.username.lowercase().contains(q) })
    }

    override suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse =
        SendFriendRequestResponse(SendFriendRequestOutcome.SENT)

    override suspend fun pendingRequests(): FriendRequestListResponse = FriendRequestListResponse()
}
