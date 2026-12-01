package dom1no.server.social

import dom1no.shared.social.FriendRequestDto
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class FriendService(
    private val players: PlayerRepository,
    private val friendRequests: FriendRequestRepository,
    private val friendships: FriendshipRepository,
) {
    /** Case-insensitive username substring search that never returns the caller (FR-FRD-01). */
    @Transactional(readOnly = true)
    fun searchByUsername(actorId: UUID, query: String): List<PlayerSummary> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return players.findTop20ByUsernameContainingIgnoreCaseAndIdNotOrderByUsernameAsc(trimmed, actorId)
            .map { it.toSummary() }
    }

    /**
     * Applies the DUC-02 rules (FR-FRD-03, FR-FRD-04). Concurrent duplicates that slip past these checks are
     * rejected by the database's pending-pair unique index and surface as a DataIntegrityViolationException.
     */
    @Transactional
    fun sendRequest(senderId: UUID, recipientId: UUID): SendFriendRequestResponse {
        if (senderId == recipientId) return SendFriendRequestResponse(SendFriendRequestOutcome.SELF_REQUEST)

        val recipient = players.findById(recipientId).orElse(null)
            ?: return SendFriendRequestResponse(SendFriendRequestOutcome.RECIPIENT_NOT_FOUND)

        if (friendships.existsBetween(senderId, recipientId)) {
            return SendFriendRequestResponse(SendFriendRequestOutcome.ALREADY_FRIENDS)
        }

        friendRequests.findBetween(senderId, recipientId, FriendRequestStatus.PENDING)?.let { existing ->
            val outcome = if (existing.sender.id == senderId) {
                SendFriendRequestOutcome.ALREADY_PENDING
            } else {
                SendFriendRequestOutcome.INCOMING_REQUEST_PENDING
            }
            return SendFriendRequestResponse(outcome, existing.toDto())
        }

        val sender = players.findById(senderId).orElseThrow()
        val saved = friendRequests.saveAndFlush(FriendRequest(sender = sender, recipient = recipient))
        return SendFriendRequestResponse(SendFriendRequestOutcome.SENT, saved.toDto())
    }

    @Transactional(readOnly = true)
    fun pendingRequests(actorId: UUID): FriendRequestListResponse {
        val (outgoing, incoming) = friendRequests.findInvolving(actorId, FriendRequestStatus.PENDING)
            .partition { it.sender.id == actorId }
        return FriendRequestListResponse(
            incoming = incoming.map { it.toDto() },
            outgoing = outgoing.map { it.toDto() },
        )
    }

    @Transactional(readOnly = true)
    fun friendsOf(actorId: UUID): List<PlayerSummary> =
        friendships.findAllForPlayer(actorId)
            .map { it.otherThan(actorId).toSummary() }
            .sortedBy { it.username }
}

fun Player.toSummary() = PlayerSummary(playerId = id.toString(), username = username)

fun FriendRequest.toDto() = FriendRequestDto(
    requestId = id.toString(),
    sender = sender.toSummary(),
    recipient = recipient.toSummary(),
    status = status,
    createdAtEpochMillis = createdAt.toEpochMilli(),
)
