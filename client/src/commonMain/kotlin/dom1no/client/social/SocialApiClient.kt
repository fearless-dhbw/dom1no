package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestResponse

/**
 * Backend contract used by [FriendsViewModel] for DUC-02 player search and friend-request operations.
 */
interface SocialApiClient {
    suspend fun searchPlayers(query: String): PlayerSearchResponse
    suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse
    suspend fun pendingRequests(): FriendRequestListResponse
}
