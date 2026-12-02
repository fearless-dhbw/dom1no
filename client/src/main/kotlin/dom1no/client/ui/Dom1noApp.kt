package dom1no.client.ui

import androidx.compose.runtime.Composable
import dom1no.client.social.FriendsViewModel

/**
 * App-level compose entry that wires FriendsViewModel to FriendsScreen.
 */
@Composable
fun Dom1noApp(viewModel: FriendsViewModel) {
    val state = viewModel.state.value
    FriendsScreen(
        uiState = state,
        onQueryChanged = viewModel::onQueryChanged,
        onSearch = viewModel::search,
        onSendFriendRequest = { row ->
            viewModel.sendFriendRequest(row.player.playerId, row.player.username)
        },
    )
}
