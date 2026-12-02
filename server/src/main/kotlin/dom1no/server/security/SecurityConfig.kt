package dom1no.server.security

import dom1no.server.auth.AuthService
import dom1no.server.auth.BearerTokenAuthFilter
import dom1no.server.social.PlayerRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import java.util.UUID

/**
 * Stateless authentication supporting both Bearer session tokens (`/api/auth/login`, `/api/auth/register`)
 * and HTTP Basic against `players.password_hash`. Public deployments must terminate TLS (NFR-SEC-05).
 * CSRF protection is disabled because no cookie-based session exists.
 */
@Configuration
class SecurityConfig {
    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        authService: AuthService,
    ): SecurityFilterChain =
        http
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                    .requestMatchers("/ws/**").permitAll() // Authenticated by WebSocketAuthHandshakeInterceptor
                    .anyRequest().authenticated()
            }
            .httpBasic(Customizer.withDefaults())
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .addFilterBefore(BearerTokenAuthFilter(authService), UsernamePasswordAuthenticationFilter::class.java)
            .build()

    /** Stores `{bcrypt}`-prefixed hashes (NFR-SEC-01) while allowing a future algorithm change. */
    @Bean
    fun passwordEncoder(): PasswordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()

    @Bean
    fun userDetailsService(players: PlayerRepository) = UserDetailsService { username ->
        val player = players.findByUsername(username) ?: throw UsernameNotFoundException("Unknown player")
        PlayerPrincipal(player.id, player.username, player.passwordHash)
    }
}

class PlayerPrincipal(
    val playerId: UUID,
    private val username: String,
    private val passwordHash: String,
) : UserDetails {
    override fun getUsername(): String = username
    override fun getPassword(): String = passwordHash
    override fun getAuthorities(): Collection<GrantedAuthority> = emptyList()
}
