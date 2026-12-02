package dom1no.server.auth

import dom1no.server.security.PlayerPrincipal
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class BearerTokenAuthFilter(
    private val authService: AuthService,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val token = extractBearerToken(request)
        if (token != null && SecurityContextHolder.getContext().authentication == null) {
            val resolved = authService.resolveSession(token)
            if (resolved != null) {
                val principal = PlayerPrincipal(resolved.playerId, resolved.username, resolved.passwordHash)
                val authentication = UsernamePasswordAuthenticationToken(
                    principal,
                    token,
                    principal.authorities,
                )
                SecurityContextHolder.getContext().authentication = authentication
            }
        }
        filterChain.doFilter(request, response)
    }

    companion object {
        fun extractBearerToken(request: HttpServletRequest): String? =
            request.getHeader(HttpHeaders.AUTHORIZATION)
                ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
                ?.substring(7)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
    }
}
