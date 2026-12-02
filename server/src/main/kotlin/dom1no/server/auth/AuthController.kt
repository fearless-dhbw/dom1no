package dom1no.server.auth

import dom1no.server.security.PlayerPrincipal
import dom1no.shared.auth.ApiErrorResponse
import dom1no.shared.auth.AuthCredentials
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import dom1no.shared.social.PlayerSummary
import jakarta.servlet.http.HttpServletRequest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService,
) {
    @PostMapping(
        "/register",
        consumes = [PROTOBUF_MEDIA_TYPE],
        produces = [PROTOBUF_MEDIA_TYPE],
    )
    fun register(@RequestBody credentials: AuthCredentials): ResponseEntity<ByteArray> =
        when (val result = authService.register(credentials.username, credentials.password)) {
            is AuthResult.Success -> ResponseEntity.status(HttpStatus.CREATED).body(ProtobufCodec.encode(result.session))
            is AuthResult.Failure -> {
                val status = if (result.code == "USERNAME_TAKEN") HttpStatus.CONFLICT else HttpStatus.BAD_REQUEST
                ResponseEntity.status(status).body(ProtobufCodec.encode(ApiErrorResponse(result.code, result.message)))
            }
        }

    @PostMapping(
        "/login",
        consumes = [PROTOBUF_MEDIA_TYPE],
        produces = [PROTOBUF_MEDIA_TYPE],
    )
    fun login(@RequestBody credentials: AuthCredentials): ResponseEntity<ByteArray> =
        when (val result = authService.login(credentials.username, credentials.password)) {
            is AuthResult.Success -> ResponseEntity.ok(ProtobufCodec.encode(result.session))
            is AuthResult.Failure ->
                ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ProtobufCodec.encode(ApiErrorResponse(result.code, result.message)))
        }

    @PostMapping("/logout")
    fun logout(request: HttpServletRequest): ResponseEntity<Void> {
        val token = BearerTokenAuthFilter.extractBearerToken(request)
        if (token != null) {
            authService.logout(token)
        }
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/me", produces = [PROTOBUF_MEDIA_TYPE])
    fun me(@AuthenticationPrincipal principal: PlayerPrincipal): PlayerSummary =
        PlayerSummary(
            playerId = principal.playerId.toString(),
            username = principal.username,
        )

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun onDuplicateUsername(): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiErrorResponse("USERNAME_TAKEN", "Username is already registered."))
}
