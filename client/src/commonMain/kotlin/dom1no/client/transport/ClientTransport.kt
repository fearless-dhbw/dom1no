package dom1no.client.transport

import dom1no.shared.auth.ApiErrorResponse
import dom1no.shared.auth.AuthCredentials
import dom1no.shared.auth.AuthSession
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.MatchCommand
import dom1no.shared.gameplay.MatchServerMessage
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.Flow

sealed interface ClientResult<out T> {
    data class Success<T>(val value: T) : ClientResult<T>
    data class Failure(val message: String) : ClientResult<Nothing>
}

interface AuthApiClient {
    suspend fun register(username: String, password: String): ClientResult<AuthSession>
    suspend fun login(username: String, password: String): ClientResult<AuthSession>
    suspend fun logout(token: String)
}

/**
 * Contract for DUC-01 real-time WebSocket transport (implemented in DOM-48).
 */
interface MatchSocketClient {
    suspend fun connect(matchId: String, token: String)
    suspend fun sendCommand(command: MatchCommand): CommandSendResult
    fun receiveMessages(): Flow<MatchServerMessage>
    suspend fun disconnect()
}

sealed interface CommandSendResult {
    data object Sent : CommandSendResult
    data class NotSent(val message: String) : CommandSendResult
    data class Unconfirmed(val message: String) : CommandSendResult
}

class HttpAuthApiClient(
    private val httpClient: HttpClient,
    private val baseUrl: String = "http://localhost:8080",
) : AuthApiClient {

    private val protobufContentType = ContentType.parse(ProtobufCodec.CONTENT_TYPE)

    override suspend fun register(username: String, password: String): ClientResult<AuthSession> =
        postCredentials("/api/auth/register", username, password)

    override suspend fun login(username: String, password: String): ClientResult<AuthSession> =
        postCredentials("/api/auth/login", username, password)

    override suspend fun logout(token: String) {
        runCatching {
            httpClient.post("$baseUrl/api/auth/logout") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
        }
    }

    private suspend fun postCredentials(
        path: String,
        username: String,
        password: String,
    ): ClientResult<AuthSession> = try {
        val response = httpClient.post("$baseUrl$path") {
            contentType(protobufContentType)
            header(HttpHeaders.Accept, ProtobufCodec.CONTENT_TYPE)
            setBody(ProtobufCodec.encode(AuthCredentials(username, password)))
        }
        val bytes = response.readRawBytes()
        if (response.status.isSuccess()) {
            ClientResult.Success(ProtobufCodec.decode<AuthSession>(bytes))
        } else {
            val error = runCatching { ProtobufCodec.decode<ApiErrorResponse>(bytes) }.getOrNull()
            ClientResult.Failure(error?.message ?: "Request failed (${response.status.value}).")
        }
    } catch (e: Exception) {
        ClientResult.Failure(e.message ?: "Unable to reach server.")
    }
}
