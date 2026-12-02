package dom1no.client.transport

import dom1no.shared.auth.ApiErrorResponse
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.CreateMatchRequest
import dom1no.shared.gameplay.CreatedMatch
import dom1no.shared.gameplay.MatchCommand
import dom1no.shared.gameplay.MatchServerMessage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.*
import io.ktor.client.statement.readRawBytes
import io.ktor.http.*
import io.ktor.websocket.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface MatchApiClient {
    suspend fun create(request: CreateMatchRequest, token: String): ClientResult<CreatedMatch>
}

class HttpMatchApiClient(
    private val http: HttpClient,
    private val baseUrl: String,
) : MatchApiClient {
    override suspend fun create(request: CreateMatchRequest, token: String): ClientResult<CreatedMatch> = try {
        val response = http.post("${baseUrl.trimEnd('/')}/api/matches") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.parse(ProtobufCodec.CONTENT_TYPE))
            accept(ContentType.parse(ProtobufCodec.CONTENT_TYPE))
            setBody(ProtobufCodec.encode(request))
        }
        val bytes = response.readRawBytes()
        if (response.status.isSuccess()) ClientResult.Success(ProtobufCodec.decode<CreatedMatch>(bytes))
        else ClientResult.Failure(
            runCatching { ProtobufCodec.decode<ApiErrorResponse>(bytes).message }.getOrNull()
                ?: "Match creation failed (${response.status.value}).",
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ClientResult.Failure("No confirmed creation response. A match may have been created; do not assume rejection.")
    }
}

class KtorMatchSocketClient(
    private val http: HttpClient,
    private val baseUrl: String,
) : MatchSocketClient {
    private var session: DefaultClientWebSocketSession? = null

    override suspend fun connect(matchId: String, token: String) {
        disconnect()
        val url = URLBuilder(baseUrl).apply {
            protocol = if (protocol == URLProtocol.HTTPS) URLProtocol.WSS else URLProtocol.WS
            encodedPath = "/ws/matches"
            parameters.append("matchId", matchId)
        }.buildString()
        session = http.webSocketSession(url) { header(HttpHeaders.Authorization, "Bearer $token") }
    }

    override suspend fun sendCommand(command: MatchCommand): CommandSendResult {
        val socket = session ?: return CommandSendResult.NotSent("Not connected. The action was not sent.")
        val bytes = try {
            ProtobufCodec.encode<MatchCommand>(command)
        } catch (_: Exception) {
            return CommandSendResult.NotSent("The action could not be encoded and was not sent.")
        }
        return try {
            socket.send(Frame.Binary(true, bytes))
            CommandSendResult.Sent
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Once enqueueing has been attempted, a failed send cannot prove non-delivery.
            CommandSendResult.Unconfirmed("Connection failed during sending. Acceptance is unconfirmed.")
        }
    }

    override fun receiveMessages(): Flow<MatchServerMessage> = flow {
        val socket = session ?: error("Not connected")
        for (frame in socket.incoming) {
            when (frame) {
                is Frame.Binary -> emit(ProtobufCodec.decode<MatchServerMessage>(frame.readBytes()))
                else -> error("Unexpected match frame")
            }
        }
        error("Match connection closed")
    }

    override suspend fun disconnect() {
        val old = session
        session = null
        old?.cancel()
    }
}
