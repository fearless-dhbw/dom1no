package dom1no.server.gameplay

import dom1no.server.service.MatchView
import dom1no.server.service.ServiceRejection
import dom1no.shared.gameplay.*

internal fun MatchView.toMessage() = MatchServerMessage.MatchState(
    matchId = matchId,
    version = version,
    configuration = MatchConfigurationDto.valueOf(configuration.name),
    seatNumber = seatNumber,
    seats = seats.map { MatchParticipantDto(it.participantId, seatNumber = it.seatNumber, teamNumber = it.teamNumber) },
    ownHand = hand.map { TileDto(it.lowPip, it.highPip) },
    handCounts = handCounts,
    boardTiles = board.placedTiles.map { PlacedTileDto(it.leftPip, it.rightPip) },
    boneyardCount = boneyardCount,
    activeSeatNumber = activeSeatNumber,
    consecutivePasses = consecutivePasses,
    status = MatchStatusDto.valueOf(status.name),
    result = result?.let { result ->
        MatchResultDto(
            EndReasonDto.valueOf(result.endReason.name),
            result.outcomes.mapValues { ParticipantOutcomeDto.valueOf(it.value.name) },
            result.remainingPips,
        )
    },
)

internal fun ServiceRejection.toDto(): RejectionReasonDto = when (this) {
    ServiceRejection.UNKNOWN_MATCH -> RejectionReasonDto.UNKNOWN_MATCH
    ServiceRejection.NOT_PARTICIPANT -> RejectionReasonDto.NOT_PARTICIPANT
    ServiceRejection.STALE_VERSION -> RejectionReasonDto.STALE_VERSION
    is ServiceRejection.Game -> RejectionReasonDto.valueOf(reason.name)
}
