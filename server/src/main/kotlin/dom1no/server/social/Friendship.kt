package dom1no.server.social

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** Stored once per pair with `playerLow.id < playerHigh.id`; use [Friendship.between] to build one. */
@Entity
@Table(name = "friendships")
class Friendship protected constructor(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_low_id", nullable = false, updatable = false)
    val playerLow: Player,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_high_id", nullable = false, updatable = false)
    val playerHigh: Player,

    @Id
    @Column(name = "friendship_id")
    val id: UUID = UUID.randomUUID(),

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun otherThan(playerId: UUID): Player = if (playerLow.id == playerId) playerHigh else playerLow

    companion object {
        fun between(a: Player, b: Player): Friendship {
            val (low, high) = orderedPair(a.id, b.id)
            return if (low == a.id) Friendship(a, b) else Friendship(b, a)
        }

        /**
         * Orders two IDs the way PostgreSQL compares UUIDs (unsigned, byte by byte). [UUID.compareTo]
         * uses signed longs and can disagree, so the canonical lowercase strings are compared instead.
         */
        fun orderedPair(a: UUID, b: UUID): Pair<UUID, UUID> {
            require(a != b) { "A friendship needs two different players" }
            return if (a.toString() < b.toString()) a to b else b to a
        }
    }
}
