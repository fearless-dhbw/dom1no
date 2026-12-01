package dom1no.server.social

import dom1no.shared.social.FriendRequestStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "friend_requests")
class FriendRequest(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false, updatable = false)
    val sender: Player,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false, updatable = false)
    val recipient: Player,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: FriendRequestStatus = FriendRequestStatus.PENDING,

    @Id
    @Column(name = "request_id")
    val id: UUID = UUID.randomUUID(),

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    init {
        require(sender.id != recipient.id) { "A player cannot send a friend request to themselves" }
    }

    fun isPending(): Boolean = status == FriendRequestStatus.PENDING
}
