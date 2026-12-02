package dom1no.shared.social

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/** Media type of every DUC-02 request and response body. */
const val PROTOBUF_MEDIA_TYPE = "application/x-protobuf"

/** Public identifying information of an account; never contains credentials. */
@Serializable
data class PlayerSummary(
    @ProtoNumber(1) val playerId: String,
    @ProtoNumber(2) val username: String,
)

@Serializable
data class PlayerSearchResponse(
    @ProtoNumber(1) val players: List<PlayerSummary> = emptyList(),
)

@Serializable
enum class FriendRequestStatus {
    @ProtoNumber(0) PENDING,
    @ProtoNumber(1) ACCEPTED,
    @ProtoNumber(2) DECLINED,
}

@Serializable
data class FriendRequestDto(
    @ProtoNumber(1) val requestId: String,
    @ProtoNumber(2) val sender: PlayerSummary,
    @ProtoNumber(3) val recipient: PlayerSummary,
    @ProtoNumber(4) val status: FriendRequestStatus,
    @ProtoNumber(5) val createdAtEpochMillis: Long,
)

/** Body of `POST /api/friend-requests`. The sender is always the authenticated caller. */
@Serializable
data class CreateFriendRequest(
    @ProtoNumber(1) val recipientId: String,
)

@Serializable
enum class SendFriendRequestOutcome {
    /** A new pending request was stored for the recipient. */
    @ProtoNumber(0) SENT,

    /** The recipient already sent a pending request; it is returned instead of creating another. */
    @ProtoNumber(1) INCOMING_REQUEST_PENDING,
    @ProtoNumber(2) SELF_REQUEST,
    @ProtoNumber(3) ALREADY_FRIENDS,
    @ProtoNumber(4) ALREADY_PENDING,
    @ProtoNumber(5) RECIPIENT_NOT_FOUND,
}

/** [request] is the new request for SENT, the existing incoming request for INCOMING_REQUEST_PENDING, otherwise null. */
@Serializable
data class SendFriendRequestResponse(
    @ProtoNumber(1) val outcome: SendFriendRequestOutcome,
    @EncodeDefault(EncodeDefault.Mode.NEVER) @ProtoNumber(2) val request: FriendRequestDto? = null,
)

@Serializable
data class FriendRequestListResponse(
    @ProtoNumber(1) val incoming: List<FriendRequestDto> = emptyList(),
    @ProtoNumber(2) val outgoing: List<FriendRequestDto> = emptyList(),
)

@Serializable
data class FriendListResponse(
    @ProtoNumber(1) val friends: List<PlayerSummary> = emptyList(),
)
