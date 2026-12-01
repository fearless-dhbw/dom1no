package dom1no.server.auth

import dom1no.server.social.Player
import dom1no.server.social.PlayerRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import java.lang.reflect.Proxy

class AuthServiceTest {

    private val storedPlayers = mutableListOf<Player>()
    private val playerRepository: PlayerRepository = Proxy.newProxyInstance(
        PlayerRepository::class.java.classLoader,
        arrayOf(PlayerRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "existsByUsernameIgnoreCase" ->
                storedPlayers.any { it.username.equals(args[0] as String, ignoreCase = true) }
            "findByUsernameIgnoreCase" ->
                storedPlayers.firstOrNull { it.username.equals(args[0] as String, ignoreCase = true) }
            "save" -> (args[0] as Player).also { storedPlayers.add(it) }
            else -> throw UnsupportedOperationException("Unexpected repository call: ${method.name}")
        }
    } as PlayerRepository

    private val authService = AuthService(playerRepository, PasswordEncoderFactories.createDelegatingPasswordEncoder())

    @Test
    fun `registers, hashes password, resolves bearer session, and invalidates on logout`() {
        val reg = authService.register("PLAYER1", "s3cret-pass") as AuthResult.Success
        assertEquals("PLAYER1", reg.session.player.username)
        assertTrue(reg.session.token.isNotBlank())

        val stored = storedPlayers.single()
        assertNotEquals("s3cret-pass", stored.passwordHash)
        assertTrue(stored.passwordHash.startsWith("{bcrypt}"))

        val dup = authService.register("player1", "other-pass") as AuthResult.Failure
        assertEquals("USERNAME_TAKEN", dup.code)

        assertNotNull(authService.resolveSession(reg.session.token))
        assertTrue(authService.logout(reg.session.token))
        assertNull(authService.resolveSession(reg.session.token))
    }

    @Test
    fun `authenticates valid credentials and rejects wrong password`() {
        authService.register("PLAYER2", "correct-pass")

        val bad = authService.login("PLAYER2", "wrong-pass") as AuthResult.Failure
        assertEquals("INVALID_CREDENTIALS", bad.code)

        val ok = authService.login("player2", "correct-pass") as AuthResult.Success
        assertEquals("PLAYER2", ok.session.player.username)
    }
}
