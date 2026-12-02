package dom1no.shared.gameplay

import kotlinx.serialization.Serializable
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.protobuf.ProtoNumber

/** Explicit, seat-ordered roster for an already arranged match; not matchmaking or invitations. */
@Serializable
data class CreateMatchRequest(
    @ProtoNumber(1) val configuration: MatchConfigurationDto,
    @ProtoNumber(2) val participantIds: List<String>,
)

@Serializable
data class CreatedMatch(@ProtoNumber(1) val matchId: String)

@Serializable
enum class MatchConfigurationDto {
    @ProtoNumber(0) TWO_PLAYER_INDIVIDUAL,
    @ProtoNumber(1) THREE_PLAYER_INDIVIDUAL,
    @ProtoNumber(2) FOUR_PLAYER_PARTNERSHIP,
}

@Serializable
enum class BoardEndDto {
    @ProtoNumber(0) LEFT,
    @ProtoNumber(1) RIGHT,
}

@Serializable
enum class MatchStatusDto {
    @ProtoNumber(0) WAITING,
    @ProtoNumber(1) ACTIVE,
    @ProtoNumber(2) FINISHED,
}

@Serializable
enum class EndReasonDto {
    @ProtoNumber(0) EMPTY_HAND,
    @ProtoNumber(1) BLOCKED,
}

@Serializable
enum class ParticipantOutcomeDto {
    @ProtoNumber(0) WIN,
    @ProtoNumber(1) LOSS,
    @ProtoNumber(2) DRAW,
}

@Serializable
enum class RejectionReasonDto {
    @ProtoNumber(0) UNKNOWN_MATCH,
    @ProtoNumber(1) NOT_PARTICIPANT,
    @ProtoNumber(2) STALE_VERSION,
    @ProtoNumber(3) MATCH_NOT_ACTIVE,
    @ProtoNumber(4) NOT_YOUR_TURN,
    @ProtoNumber(5) TILE_NOT_IN_HAND,
    @ProtoNumber(6) ILLEGAL_PLACEMENT,
    @ProtoNumber(7) PLACEMENT_AVAILABLE,
    @ProtoNumber(8) NOTHING_TO_DRAW,
    @ProtoNumber(9) MUST_DRAW,
}

@Serializable
data class TileDto(
    @ProtoNumber(1) val lowPip: Int,
    @ProtoNumber(2) val highPip: Int,
)

@Serializable
data class PlacedTileDto(
    @ProtoNumber(1) val leftPip: Int,
    @ProtoNumber(2) val rightPip: Int,
)

@Serializable
data class MatchParticipantDto(
    @ProtoNumber(1) val participantId: String,
    @ProtoNumber(2) val username: String = participantId,
    @ProtoNumber(3) val seatNumber: Int,
    @EncodeDefault(EncodeDefault.Mode.NEVER) @ProtoNumber(4) val teamNumber: Int? = null,
)

@Serializable
data class MatchResultDto(
    @ProtoNumber(1) val endReason: EndReasonDto,
    @ProtoNumber(2) val outcomes: Map<Int, ParticipantOutcomeDto>,
    @ProtoNumber(3) val remainingPips: Map<Int, Int> = emptyMap(),
)

/**
 * Typed client-to-server intents for authoritative DUC-01 gameplay over WebSockets.
 */
@Serializable
sealed interface MatchCommand {
    val matchId: String
    val expectedVersion: Long

    @Serializable
    data class PlaceTile(
        @ProtoNumber(1) override val matchId: String,
        @ProtoNumber(2) override val expectedVersion: Long,
        @ProtoNumber(3) val tile: TileDto,
        @ProtoNumber(4) val end: BoardEndDto,
        @ProtoNumber(5) val commandId: String = "",
    ) : MatchCommand

    @Serializable
    data class DrawTile(
        @ProtoNumber(1) override val matchId: String,
        @ProtoNumber(2) override val expectedVersion: Long,
        @ProtoNumber(3) val commandId: String = "",
    ) : MatchCommand

    @Serializable
    data class PassTurn(
        @ProtoNumber(1) override val matchId: String,
        @ProtoNumber(2) override val expectedVersion: Long,
        @ProtoNumber(3) val commandId: String = "",
    ) : MatchCommand
}

/**
 * Typed server-to-client frames for authoritative DUC-01 gameplay over WebSockets.
 */
@Serializable
sealed interface MatchServerMessage {
    val matchId: String

    /**
     * Participant-scoped projection: [ownHand] contains only the receiving player's tiles,
     * while [handCounts] exposes tile counts in seat order without leaking private hands.
     */
    @Serializable
    data class MatchState(
        @ProtoNumber(1) override val matchId: String,
        @ProtoNumber(2) val version: Long,
        @ProtoNumber(3) val configuration: MatchConfigurationDto,
        @ProtoNumber(4) val seatNumber: Int,
        @ProtoNumber(5) val seats: List<MatchParticipantDto>,
        @ProtoNumber(6) val ownHand: List<TileDto>,
        @ProtoNumber(7) val handCounts: List<Int>,
        @ProtoNumber(8) val boardTiles: List<PlacedTileDto>,
        @ProtoNumber(9) val boneyardCount: Int,
        @ProtoNumber(10) val activeSeatNumber: Int,
        @ProtoNumber(11) val consecutivePasses: Int,
        @ProtoNumber(12) val status: MatchStatusDto,
        @EncodeDefault(EncodeDefault.Mode.NEVER) @ProtoNumber(13) val result: MatchResultDto? = null,
        @ProtoNumber(14) val acceptedCommandId: String = "",
    ) : MatchServerMessage

    @Serializable
    data class ActionRejected(
        @ProtoNumber(1) override val matchId: String,
        @ProtoNumber(2) val reason: RejectionReasonDto,
        @ProtoNumber(3) val message: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER) @ProtoNumber(4) val currentVersion: Long? = null,
        @ProtoNumber(5) val commandId: String = "",
    ) : MatchServerMessage
}
