package dom1no.server.gameplay

import dom1no.server.domain.BoardEnd
import dom1no.server.domain.MatchConfiguration
import dom1no.server.domain.MatchStatus
import dom1no.server.domain.Tile
import dom1no.server.service.MatchActionResult
import dom1no.server.service.MatchService
import dom1no.server.service.MatchView
import dom1no.server.social.PlayerRepository
import dom1no.shared.gameplay.*
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Serializes action + result persistence + delivery per match, without changing engine rules.
 * The callback always receives a fresh projection for that recipient, never the actor's hand.
 */
@Service
class MatchGateway(
    private val players: PlayerRepository,
    private val outcomes: MatchOutcomeRepository,
) {
    internal val service = MatchService()
    private val locks = ConcurrentHashMap<String, Any>()

    fun create(caller: UUID, request: CreateMatchRequest): CreatedMatch {
        val ids = request.participantIds.map {
            runCatching { UUID.fromString(it) }.getOrNull()
                ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid participant ID")
        }
        val configuration = MatchConfiguration.valueOf(request.configuration.name)
        if (ids.size != configuration.seatCount || ids.distinct().size != ids.size) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide one distinct player per seat")
        }
        if (caller !in ids) throw ResponseStatusException(HttpStatus.FORBIDDEN, "Creator must participate")
        if (players.findAllById(ids).count() != ids.size) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "All participants must be registered players")
        }
        val matchId = UUID.randomUUID().toString()
        locks[matchId] = Any()
        service.startMatch(matchId, configuration, ids.map(UUID::toString))
        return CreatedMatch(matchId)
    }

    internal fun <T> withMatch(matchId: String, block: () -> T): T =
        synchronized(locks[matchId] ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown match"), block)

    internal fun view(matchId: String, participant: String): MatchView? {
        val state = service.view(matchId, participant) ?: return null
        // A failed terminal write leaves the accepted action unconfirmed. Retry the write before
        // any later snapshot/delivery; never roll back an already authoritative engine transition.
        if (state.status == MatchStatus.FINISHED) outcomes.save(state)
        return state
    }

    internal fun act(participant: String, command: MatchCommand): MatchActionResult =
        when (command) {
            is MatchCommand.PlaceTile -> service.place(
                command.matchId, participant, command.expectedVersion,
                Tile(command.tile.lowPip, command.tile.highPip), BoardEnd.valueOf(command.end.name),
            )
            is MatchCommand.DrawTile -> service.draw(command.matchId, participant, command.expectedVersion)
            is MatchCommand.PassTurn -> service.pass(command.matchId, participant, command.expectedVersion)
        }
}
