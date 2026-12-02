package dom1no.server.gameplay

import dom1no.server.service.MatchView
import dom1no.server.domain.MatchConfiguration
import dom1no.server.domain.EndReason
import dom1no.server.domain.ParticipantOutcome
import jakarta.persistence.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Entity
@Table(name = "matches")
class MatchOutcomeRecord(
    @Id @Column(name = "match_id") val matchId: UUID,
    @Enumerated(EnumType.STRING) @Column(nullable = false) val configuration: MatchConfiguration,
    @Column(nullable = false) val status: String = "FINISHED",
    @Enumerated(EnumType.STRING) @Column(name = "end_reason", nullable = false) val endReason: EndReason,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "match_participants", joinColumns = [JoinColumn(name = "match_id")])
    val participants: Set<ParticipantResult>,
)

@Embeddable
data class ParticipantResult(
    @Column(name = "seat_number", nullable = false) val seatNumber: Int,
    @Column(name = "player_id", nullable = false) val playerId: UUID,
    @Column(name = "team_number") val teamNumber: Int?,
    @Column(name = "remaining_pips") val remainingPips: Int?,
    @Enumerated(EnumType.STRING) @Column(nullable = false) val outcome: ParticipantOutcome,
)

interface MatchRepository : JpaRepository<MatchOutcomeRecord, UUID>

/** Only terminal public results are durable. Hands, stock and move history never enter the database. */
@Repository
class MatchOutcomeRepository(private val records: MatchRepository) {
    @Transactional
    fun save(state: MatchView) {
        val result = requireNotNull(state.result)
        val id = UUID.fromString(state.matchId)
        if (records.existsById(id)) return
        records.saveAndFlush(MatchOutcomeRecord(
            id, state.configuration, endReason = result.endReason,
            participants = state.seats.map { seat ->
                ParticipantResult(
                    seat.seatNumber, UUID.fromString(seat.participantId), seat.teamNumber,
                    result.remainingPips[seat.seatNumber], result.outcomes.getValue(seat.seatNumber),
                )
            }.toSet(),
        ))
    }
}
