package dom1no.client.ui

import androidx.compose.runtime.Composable
import dom1no.client.social.FriendsUiState
import dom1no.client.social.PlayerRowState

/**
 * Compose view contract for DUC-02. Platform-specific widgets are intentionally abstracted at this stage.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun FriendsScreen(
    uiState: FriendsUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onSendFriendRequest: (PlayerRowState) -> Unit,
) {
    // Platform widgets are introduced in the next UI increment; this replaces the previous placeholder slot.
}
