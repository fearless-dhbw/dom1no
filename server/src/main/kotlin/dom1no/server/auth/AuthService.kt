package dom1no.server.auth

import dom1no.server.social.Player
import dom1no.server.social.PlayerRepository
import dom1no.shared.auth.AuthSession
import dom1no.shared.social.PlayerSummary
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult
    data class Failure(val code: String, val message: String) : AuthResult
}

data class ResolvedPlayer(
    val playerId: UUID,
    val username: String,
    val passwordHash: String,
)

@Service
class AuthService(
    private val playerRepository: PlayerRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    private val sessions = ConcurrentHashMap<String, ResolvedPlayer>()
    private val random = SecureRandom()

    fun register(rawUsername: String, rawPassword: String): AuthResult {
        val username = rawUsername.trim()
        if (username.length !in 3..32) {
            return AuthResult.Failure("INVALID_USERNAME", "Username must be between 3 and 32 characters.")
        }
        if (rawPassword.length < 6) {
            return AuthResult.Failure("INVALID_PASSWORD", "Password must be at least 6 characters.")
        }
        if (playerRepository.existsByUsernameIgnoreCase(username)) {
            return AuthResult.Failure("USERNAME_TAKEN", "Username '$username' is already registered.")
        }

        val encoded = checkNotNull(passwordEncoder.encode(rawPassword)) { "Password encoder returned null" }
        val player = playerRepository.save(
            Player(
                username = username,
                passwordHash = encoded,
            ),
        )
        return AuthResult.Success(issueSession(player))
    }

    fun login(rawUsername: String, rawPassword: String): AuthResult {
        val username = rawUsername.trim()
        val player = playerRepository.findByUsernameIgnoreCase(username)
            ?: return AuthResult.Failure("INVALID_CREDENTIALS", "Invalid username or password.")

        if (!passwordEncoder.matches(rawPassword, player.passwordHash)) {
            return AuthResult.Failure("INVALID_CREDENTIALS", "Invalid username or password.")
        }

        return AuthResult.Success(issueSession(player))
    }

    fun resolveSession(token: String): ResolvedPlayer? = sessions[token]

    fun logout(token: String): Boolean = sessions.remove(token) != null

    private fun issueSession(player: Player): AuthSession {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        sessions[token] = ResolvedPlayer(player.id, player.username, player.passwordHash)
        return AuthSession(
            player = PlayerSummary(
                playerId = player.id.toString(),
                username = player.username,
            ),
            token = token,
        )
    }
}
