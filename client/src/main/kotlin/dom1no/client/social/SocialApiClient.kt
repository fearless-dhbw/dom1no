package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestResponse

/**
 * Backend contract used by FriendsViewModel. A concrete HTTP/Protobuf implementation is added next.
 */
interface SocialApiClient {
    suspend fun searchPlayers(query: String): PlayerSearchResponse
    suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse
    suspend fun pendingRequests(): FriendRequestListResponse
}
