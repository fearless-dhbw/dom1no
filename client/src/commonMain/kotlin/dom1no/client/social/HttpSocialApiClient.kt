package dom1no.client.social

import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess

class HttpSocialApiClient(
    private val httpClient: HttpClient,
    baseUrl: String = "http://localhost:8080",
    private val token: String,
) : SocialApiClient {

    private val normalizedBaseUrl = baseUrl.trimEnd('/')
    private val protobufContentType = ContentType.parse(ProtobufCodec.CONTENT_TYPE)

    override suspend fun searchPlayers(query: String): PlayerSearchResponse {
        val response = httpClient.get("$normalizedBaseUrl/api/players") {
            header(HttpHeaders.Authorization, "Bearer $token")
            accept(protobufContentType)
            parameter("q", query)
        }
        check(response.status.isSuccess()) {
            "Player search failed with status ${response.status.value}."
        }
        return ProtobufCodec.decode(response.readRawBytes())
    }

    override suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse {
        val response = httpClient.post("$normalizedBaseUrl/api/friend-requests") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(protobufContentType)
            accept(protobufContentType)
            setBody(ProtobufCodec.encode(body))
        }
        check(response.status in DECODABLE_SEND_STATUSES) {
            "Send friend request failed with status ${response.status.value}."
        }
        val responseContentType = response.contentType()?.withoutParameters()
        check(responseContentType == null || responseContentType == protobufContentType) {
            "Unexpected friend request response media type: $responseContentType."
        }
        return ProtobufCodec.decode(response.readRawBytes())
    }

    override suspend fun pendingRequests(): FriendRequestListResponse {
        val response = httpClient.get("$normalizedBaseUrl/api/friend-requests") {
            header(HttpHeaders.Authorization, "Bearer $token")
            accept(protobufContentType)
        }
        check(response.status.isSuccess()) {
            "Pending requests lookup failed with status ${response.status.value}."
        }
        return ProtobufCodec.decode(response.readRawBytes())
    }

    private companion object {
        val DECODABLE_SEND_STATUSES = setOf(
            HttpStatusCode.OK,
            HttpStatusCode.Created,
            HttpStatusCode.BadRequest,
            HttpStatusCode.NotFound,
            HttpStatusCode.Conflict,
        )
    }
}
