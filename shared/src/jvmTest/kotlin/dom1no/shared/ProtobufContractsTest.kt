package dom1no.shared

import dom1no.shared.auth.AuthCredentials
import dom1no.shared.auth.AuthSession
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.EndReasonDto
import dom1no.shared.gameplay.MatchCommand
import dom1no.shared.gameplay.MatchConfigurationDto
import dom1no.shared.gameplay.MatchParticipantDto
import dom1no.shared.gameplay.MatchResultDto
import dom1no.shared.gameplay.MatchServerMessage
import dom1no.shared.gameplay.MatchStatusDto
import dom1no.shared.gameplay.ParticipantOutcomeDto
import dom1no.shared.gameplay.PlacedTileDto
import dom1no.shared.gameplay.RejectionReasonDto
import dom1no.shared.gameplay.TileDto
import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendRequestDto
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.PlayerSummary
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ProtobufContractsTest {

    @Test
    fun `round-trips auth contracts`() {
        val credentials = AuthCredentials("PLAYER1", "secret-pass")
        assertEquals(credentials, ProtobufCodec.decode<AuthCredentials>(ProtobufCodec.encode(credentials)))

        val session = AuthSession(
            player = PlayerSummary("11111111-1111-1111-1111-111111111111", "PLAYER1"),
            token = "tok-123",
        )
        assertEquals(session, ProtobufCodec.decode<AuthSession>(ProtobufCodec.encode(session)))
    }

    @Test
    fun `round-trips polymorphic gameplay commands and server messages`() {
        val command: MatchCommand = MatchCommand.PlaceTile(
            matchId = "match-1",
            expectedVersion = 3L,
            tile = TileDto(3, 6),
            end = BoardEndDto.LEFT,
            commandId = "command-1",
        )
        assertEquals(command, ProtobufCodec.decode<MatchCommand>(ProtobufCodec.encode(command)))

        val state: MatchServerMessage = MatchServerMessage.MatchState(
            matchId = "match-1",
            version = 4L,
            configuration = MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP,
            seatNumber = 1,
            seats = listOf(
                MatchParticipantDto("p1", "PLAYER1", 1, 1),
                MatchParticipantDto("p2", "PLAYER2", 2, 2),
                MatchParticipantDto("p3", "PLAYER3", 3, 1),
                MatchParticipantDto("p4", "PLAYER4", 4, 2),
            ),
            ownHand = listOf(TileDto(0, 1), TileDto(2, 5)),
            handCounts = listOf(2, 5, 4, 6),
            boardTiles = listOf(PlacedTileDto(3, 6), PlacedTileDto(6, 6)),
            boneyardCount = 0,
            activeSeatNumber = 2,
            consecutivePasses = 0,
            status = MatchStatusDto.FINISHED,
            result = MatchResultDto(
                endReason = EndReasonDto.BLOCKED,
                outcomes = mapOf(
                    1 to ParticipantOutcomeDto.WIN,
                    2 to ParticipantOutcomeDto.LOSS,
                    3 to ParticipantOutcomeDto.WIN,
                    4 to ParticipantOutcomeDto.LOSS,
                ),
                remainingPips = mapOf(1 to 4, 2 to 7, 3 to 8, 4 to 9),
            ),
        )
        assertEquals(state, ProtobufCodec.decode<MatchServerMessage>(ProtobufCodec.encode(state)))

        val rejected: MatchServerMessage = MatchServerMessage.ActionRejected(
            matchId = "match-1",
            reason = RejectionReasonDto.ILLEGAL_PLACEMENT,
            message = "Tile 5|4 does not match open end 6.",
            currentVersion = 4L,
            commandId = "command-1",
        )
        assertEquals(rejected, ProtobufCodec.decode<MatchServerMessage>(ProtobufCodec.encode(rejected)))
    }

    @Test
    fun `round-trips social contracts`() {
        val p1 = PlayerSummary("p1", "PLAYER1")
        val p2 = PlayerSummary("p2", "PLAYER2")

        val search = PlayerSearchResponse(players = listOf(p2))
        assertEquals(search, ProtobufCodec.decode<PlayerSearchResponse>(ProtobufCodec.encode(search)))

        val create = CreateFriendRequest(recipientId = "p2")
        assertEquals(create, ProtobufCodec.decode<CreateFriendRequest>(ProtobufCodec.encode(create)))

        val response = SendFriendRequestResponse(
            outcome = SendFriendRequestOutcome.SENT,
            request = FriendRequestDto(
                requestId = "req-1",
                sender = p1,
                recipient = p2,
                status = FriendRequestStatus.PENDING,
                createdAtEpochMillis = 1_700_000_000_000L,
            ),
        )
        assertEquals(response, ProtobufCodec.decode<SendFriendRequestResponse>(ProtobufCodec.encode(response)))

        val rejection = SendFriendRequestResponse(outcome = SendFriendRequestOutcome.ALREADY_PENDING)
        assertEquals(rejection, ProtobufCodec.decode<SendFriendRequestResponse>(ProtobufCodec.encode(rejection)))
    }

    @Test
    fun `active individual snapshots omit absent protobuf fields`() {
        val state: MatchServerMessage = MatchServerMessage.MatchState(
            matchId = "match-1", version = 0,
            configuration = MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL,
            seatNumber = 1,
            seats = listOf(MatchParticipantDto("p1", seatNumber = 1), MatchParticipantDto("p2", seatNumber = 2)),
            ownHand = listOf(TileDto(0, 0)), handCounts = listOf(1, 7),
            boardTiles = listOf(PlacedTileDto(6, 6)), boneyardCount = 14,
            activeSeatNumber = 2, consecutivePasses = 0, status = MatchStatusDto.ACTIVE,
            acceptedCommandId = "command-1",
        )
        assertEquals(state, ProtobufCodec.decode<MatchServerMessage>(ProtobufCodec.encode(state)))
        val rejected: MatchServerMessage = MatchServerMessage.ActionRejected(
            "unknown", RejectionReasonDto.UNKNOWN_MATCH, "Unknown match",
        )
        assertEquals(rejected, ProtobufCodec.decode<MatchServerMessage>(ProtobufCodec.encode(rejected)))
        val request = dom1no.shared.gameplay.CreateMatchRequest(
            MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL, listOf("p1", "p2"),
        )
        assertEquals(request, ProtobufCodec.decode<dom1no.shared.gameplay.CreateMatchRequest>(ProtobufCodec.encode(request)))
    }
}
