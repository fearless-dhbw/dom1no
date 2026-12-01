package dom1no.client.social

import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome

data class FriendsUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val players: List<PlayerRowState> = emptyList(),
    val feedback: String? = null,
)

data class PlayerRowState(
    val player: PlayerSummary,
    val actionEnabled: Boolean,
    val actionLabel: String,
)

fun SendFriendRequestOutcome.toFeedback(username: String): String = when (this) {
    SendFriendRequestOutcome.SENT -> "Request sent to $username."
    SendFriendRequestOutcome.INCOMING_REQUEST_PENDING -> "Incoming request from $username already exists."
    SendFriendRequestOutcome.SELF_REQUEST -> "You cannot send a request to yourself."
    SendFriendRequestOutcome.ALREADY_FRIENDS -> "$username is already your friend."
    SendFriendRequestOutcome.ALREADY_PENDING -> "A request to $username is already pending."
    SendFriendRequestOutcome.RECIPIENT_NOT_FOUND -> "The selected account no longer exists."
}
