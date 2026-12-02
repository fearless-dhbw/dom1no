package dom1no.server.gameplay

import dom1no.server.security.PlayerPrincipal
import dom1no.shared.gameplay.CreateMatchRequest
import dom1no.shared.gameplay.CreatedMatch
import dom1no.shared.auth.ApiErrorResponse
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/matches")
class MatchController(private val matches: MatchGateway) {
    @PostMapping(consumes = [PROTOBUF_MEDIA_TYPE], produces = [PROTOBUF_MEDIA_TYPE])
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal caller: PlayerPrincipal,
        @RequestBody request: CreateMatchRequest,
    ): CreatedMatch = matches.create(caller.playerId, request)

    @ExceptionHandler(ResponseStatusException::class)
    fun invalidRequest(error: ResponseStatusException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(error.statusCode).body(ApiErrorResponse("INVALID_MATCH", error.reason ?: "Invalid match"))
}
