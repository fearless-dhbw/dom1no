package dom1no.client.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestResponse
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * JVM implementation of the DUC-02 API client using HTTP + protobuf contracts from `:shared`.
 */
@OptIn(ExperimentalSerializationApi::class)
class JvmHttpSocialApiClient(
    private val baseUrl: String,
    username: String,
    password: String,
    private val httpClient: HttpClient = HttpClient.newHttpClient(),
) : SocialApiClient {
    private val authHeader = "Basic " + Base64.getEncoder().encodeToString("$username:$password".toByteArray())

    override suspend fun searchPlayers(query: String): PlayerSearchResponse {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8)
        val request = requestBuilder("/api/players?q=$encoded")
            .GET()
            .build()
        val response = send(request)
        return decode(response.body())
    }

    override suspend fun sendFriendRequest(body: CreateFriendRequest): SendFriendRequestResponse {
        val payload = ProtoBuf.encodeToByteArray(body)
        val request = requestBuilder("/api/friend-requests")
            .header("Content-Type", PROTOBUF_MEDIA_TYPE)
            .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
            .build()
        val response = send(request)
        return decode(response.body())
    }

    override suspend fun pendingRequests(): FriendRequestListResponse {
        val request = requestBuilder("/api/friend-requests")
            .GET()
            .build()
        val response = send(request)
        return decode(response.body())
    }

    private fun requestBuilder(pathAndQuery: String): HttpRequest.Builder =
        HttpRequest.newBuilder(resolve(pathAndQuery))
            .header("Authorization", authHeader)
            .header("Accept", PROTOBUF_MEDIA_TYPE)

    private fun resolve(pathAndQuery: String): URI = URI.create(baseUrl.trimEnd('/') + pathAndQuery)

    private suspend fun send(request: HttpRequest): HttpResponse<ByteArray> {
        val response = httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).await()
        if (response.statusCode() !in 200..299) {
            throw IOException("Social API request failed: ${response.statusCode()} ${request.uri()}")
        }
        return response
    }

    private inline fun <reified T> decode(payload: ByteArray): T = ProtoBuf.decodeFromByteArray(payload)
}

private suspend fun <T> java.util.concurrent.CompletableFuture<T>.await(): T =
    kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        whenComplete { value, error ->
            if (error == null) {
                continuation.resumeWith(Result.success(value))
            } else {
                continuation.resumeWith(Result.failure(error))
            }
        }
    }
