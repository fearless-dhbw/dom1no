package dom1no.server.websocket

import dom1no.server.auth.AuthService
import dom1no.server.security.PlayerPrincipal
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.web.socket.WebSocketHandler
import org.springframework.web.socket.config.annotation.EnableWebSocket
import org.springframework.web.socket.config.annotation.WebSocketConfigurer
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry
import org.springframework.web.socket.handler.BinaryWebSocketHandler
import org.springframework.web.socket.server.HandshakeInterceptor
import org.springframework.web.util.UriComponentsBuilder

/**
 * Marker interface for the authoritative DUC-01 gameplay WebSocket handler implemented in DOM-47.
 */
interface MatchWebSocketEndpoint : WebSocketHandler

/**
 * Authenticates WebSocket handshakes using `Authorization: Bearer <token>` or `?token=<token>`
 * and attaches [PlayerPrincipal] under [PRINCIPAL_ATTRIBUTE].
 */
class WebSocketAuthHandshakeInterceptor(
    private val authService: AuthService,
) : HandshakeInterceptor {

    override fun beforeHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        attributes: MutableMap<String, Any>,
    ): Boolean {
        val headerToken = request.headers.getFirst(HttpHeaders.AUTHORIZATION)
            ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
            ?.substring(7)
            ?.trim()
        val queryToken = UriComponentsBuilder.fromUri(request.uri)
            .build()
            .queryParams
            .getFirst("token")
            ?.trim()
        val token = headerToken ?: queryToken
        val player = token?.let { authService.resolveSession(it) }
        if (player == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED)
            return false
        }
        attributes[PRINCIPAL_ATTRIBUTE] = PlayerPrincipal(player.playerId, player.username, player.passwordHash)
        return true
    }

    override fun afterHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        exception: Exception?,
    ) = Unit

    companion object {
        const val PRINCIPAL_ATTRIBUTE = "dom1no.principal"
    }
}

@Configuration
@EnableWebSocket
class WebSocketConfig(
    private val authService: AuthService,
    private val matchWebSocketEndpoint: MatchWebSocketEndpoint,
    @param:Value("\${dom1no.websocket.allowed-origins:http://localhost:*,http://127.0.0.1:*}")
    private val allowedOriginPatterns: Array<String>,
) : WebSocketConfigurer {

    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(matchWebSocketEndpoint, "/ws/matches")
            .addInterceptors(WebSocketAuthHandshakeInterceptor(authService))
            .setAllowedOriginPatterns(*allowedOriginPatterns)
    }
}

@Configuration
class DefaultMatchWebSocketConfig {
    @Bean
    @ConditionalOnMissingBean(MatchWebSocketEndpoint::class)
    fun defaultMatchWebSocketEndpoint(): MatchWebSocketEndpoint =
        object : BinaryWebSocketHandler(), MatchWebSocketEndpoint {}
}
