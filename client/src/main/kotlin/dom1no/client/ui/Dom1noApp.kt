package dom1no.client.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dom1no.client.social.FriendsViewModel

/**
 * App-level compose entry that wires FriendsViewModel to FriendsScreen.
 */
@Composable
fun Dom1noApp(viewModel: FriendsViewModel) {
    val state by viewModel.state.collectAsState()
    FriendsScreen(
        uiState = state,
        onQueryChanged = viewModel::onQueryChanged,
        onSearch = viewModel::search,
        onSendFriendRequest = { row ->
            viewModel.sendFriendRequest(row.player.playerId, row.player.username)
        },
    )
}
