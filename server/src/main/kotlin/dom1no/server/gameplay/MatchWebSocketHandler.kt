package dom1no.server.gameplay

import dom1no.server.auth.AuthService
import dom1no.server.security.PlayerPrincipal
import dom1no.server.service.MatchActionResult
import dom1no.server.websocket.MatchWebSocketEndpoint
import dom1no.server.websocket.WebSocketAuthHandshakeInterceptor
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.MatchCommand
import dom1no.shared.gameplay.MatchServerMessage
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.socket.*
import org.springframework.web.socket.handler.BinaryWebSocketHandler
import org.springframework.web.util.UriComponentsBuilder
import java.util.concurrent.ConcurrentHashMap

@Component
class MatchWebSocketHandler(
    private val matches: MatchGateway,
    private val authService: AuthService,
) : BinaryWebSocketHandler(), MatchWebSocketEndpoint {
    private val logger = LoggerFactory.getLogger(javaClass)
    private data class Connection(
        val session: WebSocketSession,
        val matchId: String,
        val participant: String,
        val token: String,
    )
    private val connections = ConcurrentHashMap<String, Connection>()

    override fun afterConnectionEstablished(session: WebSocketSession) {
        session.setBinaryMessageSizeLimit(16 * 1024)
        val principal = session.attributes[WebSocketAuthHandshakeInterceptor.PRINCIPAL_ATTRIBUTE] as? PlayerPrincipal
        val token = session.attributes[WebSocketAuthHandshakeInterceptor.TOKEN_ATTRIBUTE] as? String
        val matchId = session.uri?.let { UriComponentsBuilder.fromUri(it).build().queryParams.getFirst("matchId") }
        if (principal == null || token == null || matchId.isNullOrBlank()) {
            session.close(CloseStatus.POLICY_VIOLATION)
            return
        }
        try {
            matches.withMatch(matchId) {
                val state = matches.view(matchId, principal.playerId.toString())
                if (state == null) {
                    session.close(CloseStatus.POLICY_VIOLATION)
                } else {
                    val connection = Connection(session, matchId, principal.playerId.toString(), token)
                    connections[session.id] = connection
                    send(connection, state.toMessage())
                }
            }
        } catch (_: ResponseStatusException) {
            session.close(CloseStatus.POLICY_VIOLATION)
        } catch (error: Exception) {
            logger.warn("Unable to initialize match socket", error)
            connections.remove(session.id)
            session.close(CloseStatus.SERVER_ERROR)
        }
    }

    /** A revoked bearer session must neither act through nor read from an existing socket. */
    private fun revalidate(connection: Connection): Boolean {
        if (authService.resolveSession(connection.token)?.playerId?.toString() == connection.participant) return true
        connections.remove(connection.session.id)
        runCatching { connection.session.close(CloseStatus.POLICY_VIOLATION) }
        return false
    }

    override fun handleBinaryMessage(session: WebSocketSession, message: BinaryMessage) {
        val connection = connections[session.id] ?: return
        if (!revalidate(connection)) return
        val command = try {
            val bytes = ByteArray(message.payload.remaining())
            message.payload.get(bytes)
            ProtobufCodec.decode<MatchCommand>(bytes)
        } catch (_: SerializationException) {
            session.close(CloseStatus.BAD_DATA)
            return
        } catch (_: IllegalArgumentException) {
            session.close(CloseStatus.BAD_DATA)
            return
        }
        // A socket is bound to exactly one authorized match. Never allow cross-match routing.
        if (command.matchId != connection.matchId) {
            session.close(CloseStatus.POLICY_VIOLATION)
            return
        }
        try {
            matches.withMatch(connection.matchId) {
                val commandId = when (command) {
                    is MatchCommand.PlaceTile -> command.commandId
                    is MatchCommand.DrawTile -> command.commandId
                    is MatchCommand.PassTurn -> command.commandId
                }
                when (val result = matches.act(connection.participant, command)) {
                    is MatchActionResult.Rejected -> {
                        val reason = result.reason.toDto()
                        val state = matches.view(connection.matchId, connection.participant)
                        send(connection, MatchServerMessage.ActionRejected(
                            command.matchId, reason, reason.name.lowercase().replace('_', ' '), state?.version, commandId,
                        ))
                    }
                    is MatchActionResult.Accepted -> {
                        // Persist a terminal result before telling anyone the move is confirmed.
                        matches.view(connection.matchId, connection.participant)
                        connections.values.filter { it.matchId == connection.matchId }.forEach { recipient ->
                            if (revalidate(recipient)) {
                                matches.view(recipient.matchId, recipient.participant)?.let {
                                    send(recipient, it.toMessage().copy(acceptedCommandId = commandId))
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: IllegalArgumentException) {
            // Invalid tile values are malformed input, not a game-rule rejection.
            session.close(CloseStatus.BAD_DATA)
        } catch (error: Exception) {
            logger.warn("Match action outcome could not be delivered", error)
            // The action may already be accepted. Closing means unconfirmed, never "rejected".
            session.close(CloseStatus.SERVER_ERROR)
        }
    }

    private fun send(connection: Connection, message: MatchServerMessage) {
        try {
            synchronized(connection.session) {
                if (connection.session.isOpen) {
                    connection.session.sendMessage(BinaryMessage(ProtobufCodec.encode<MatchServerMessage>(message)))
                }
            }
        } catch (error: Exception) {
            logger.debug("Match recipient disconnected during delivery", error)
            connections.remove(connection.session.id)
            runCatching { connection.session.close(CloseStatus.SERVER_ERROR) }
        }
    }

    override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) {
        connections.remove(session.id)
    }
}
