package dom1no.server.social

import dom1no.shared.social.FriendRequestStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PlayerRepository : JpaRepository<Player, UUID> {
    fun findByUsername(username: String): Player?
    fun existsByUsernameIgnoreCase(username: String): Boolean
    fun findByUsernameIgnoreCase(username: String): Player?

    /** Case-insensitive substring search; Spring Data escapes `%` and `_` in [query]. */
    fun findTop20ByUsernameContainingIgnoreCaseAndIdNotOrderByUsernameAsc(query: String, excludedId: UUID): List<Player>
}

interface FriendRequestRepository : JpaRepository<FriendRequest, UUID> {
    @Query(
        """
        select r from FriendRequest r
        join fetch r.sender join fetch r.recipient
        where r.status = :status
          and ((r.sender.id = :a and r.recipient.id = :b) or (r.sender.id = :b and r.recipient.id = :a))
        """,
    )
    fun findBetween(
        @Param("a") a: UUID,
        @Param("b") b: UUID,
        @Param("status") status: FriendRequestStatus,
    ): FriendRequest?

    @Query(
        """
        select r from FriendRequest r
        join fetch r.sender join fetch r.recipient
        where r.status = :status and (r.sender.id = :playerId or r.recipient.id = :playerId)
        order by r.createdAt
        """,
    )
    fun findInvolving(
        @Param("playerId") playerId: UUID,
        @Param("status") status: FriendRequestStatus,
    ): List<FriendRequest>
}

interface FriendshipRepository : JpaRepository<Friendship, UUID> {
    fun existsByPlayerLow_IdAndPlayerHigh_Id(lowId: UUID, highId: UUID): Boolean

    @Query(
        """
        select f from Friendship f
        join fetch f.playerLow join fetch f.playerHigh
        where f.playerLow.id = :playerId or f.playerHigh.id = :playerId
        """,
    )
    fun findAllForPlayer(@Param("playerId") playerId: UUID): List<Friendship>
}

fun FriendshipRepository.existsBetween(a: UUID, b: UUID): Boolean {
    val (low, high) = Friendship.orderedPair(a, b)
    return existsByPlayerLow_IdAndPlayerHigh_Id(low, high)
}
