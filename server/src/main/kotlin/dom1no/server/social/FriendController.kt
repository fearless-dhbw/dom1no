package dom1no.server.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendListResponse
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import dom1no.server.security.PlayerPrincipal
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** DUC-02 HTTP endpoints. The acting player is always the authenticated principal, never a request field. */
@RestController
@RequestMapping("/api", produces = [PROTOBUF_MEDIA_TYPE])
class FriendController(private val friendService: FriendService) {

    @GetMapping("/players")
    fun searchPlayers(
        @AuthenticationPrincipal actor: PlayerPrincipal,
        @RequestParam("q") query: String,
    ): PlayerSearchResponse = PlayerSearchResponse(friendService.searchByUsername(actor.playerId, query))

    @PostMapping("/friend-requests", consumes = [PROTOBUF_MEDIA_TYPE])
    fun sendRequest(
        @AuthenticationPrincipal actor: PlayerPrincipal,
        @RequestBody body: CreateFriendRequest,
    ): ResponseEntity<SendFriendRequestResponse> {
        val recipientId = parseId(body.recipientId)
        val response = friendService.sendRequest(actor.playerId, recipientId)
        return ResponseEntity.status(statusFor(response.outcome)).body(response)
    }

    @GetMapping("/friend-requests")
    fun pendingRequests(@AuthenticationPrincipal actor: PlayerPrincipal): FriendRequestListResponse =
        friendService.pendingRequests(actor.playerId)

    @GetMapping("/friends")
    fun friends(@AuthenticationPrincipal actor: PlayerPrincipal): FriendListResponse =
        FriendListResponse(friendService.friendsOf(actor.playerId))

    /** A concurrent request for the same pair won the race against the pending-pair unique index. */
    @ExceptionHandler(DataIntegrityViolationException::class)
    fun onConcurrentDuplicate(): ResponseEntity<SendFriendRequestResponse> =
        ResponseEntity.status(HttpStatus.CONFLICT)
            .body(SendFriendRequestResponse(SendFriendRequestOutcome.ALREADY_PENDING))

    private fun parseId(raw: String): UUID =
        try {
            UUID.fromString(raw)
        } catch (_: IllegalArgumentException) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "recipientId must be a UUID")
        }

    private fun statusFor(outcome: SendFriendRequestOutcome): HttpStatus = when (outcome) {
        SendFriendRequestOutcome.SENT -> HttpStatus.CREATED
        SendFriendRequestOutcome.INCOMING_REQUEST_PENDING -> HttpStatus.OK
        SendFriendRequestOutcome.SELF_REQUEST -> HttpStatus.BAD_REQUEST
        SendFriendRequestOutcome.RECIPIENT_NOT_FOUND -> HttpStatus.NOT_FOUND
        SendFriendRequestOutcome.ALREADY_FRIENDS,
        SendFriendRequestOutcome.ALREADY_PENDING -> HttpStatus.CONFLICT
    }
}
