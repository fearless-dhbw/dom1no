package dom1no.client.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import dom1no.client.audio.LocalGameAudio
import dom1no.client.audio.NoOpGameAudio
import dom1no.client.social.FriendsUiState
import dom1no.client.social.PlayerRowState
import dom1no.client.ui.theme.TabletopBackdrop
import dom1no.client.viewmodel.ActionStatus
import dom1no.client.viewmodel.AppTab
import dom1no.client.viewmodel.MatchUiState
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.EndReasonDto
import dom1no.shared.gameplay.MatchConfigurationDto
import dom1no.shared.gameplay.MatchParticipantDto
import dom1no.shared.gameplay.MatchResultDto
import dom1no.shared.gameplay.MatchServerMessage
import dom1no.shared.gameplay.MatchStatusDto
import dom1no.shared.gameplay.ParticipantOutcomeDto
import dom1no.shared.gameplay.PlacedTileDto
import dom1no.shared.gameplay.TileDto
import dom1no.shared.social.FriendRequestDto
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PlayerSummary
import org.jetbrains.skia.EncodedImageFormat
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Headless Compose Desktop rendering smoke test that exercises every revamped screen
 * at the 900x700 side-by-side Zoom demo resolution. When `-Ddom1no.screenshots.dir=<path>`
 * is provided, writes PNG renders for visual inspection.
 */
class UiScreenRenderTest {

    private val alice = PlayerSummary("7c9e6679-7425-40de-944b-e07fc1f90ae7", "Alice")
    private val bob = PlayerSummary("3fa85f64-5717-4562-b3fc-2c963f66afa6", "Bob")
    private val clara = PlayerSummary("a1b2c3d4-1111-4222-8333-000000000003", "Clara")
    private val dario = PlayerSummary("d4c3b2a1-4444-4555-8666-000000000004", "Dario")
    private val session = AuthSession(alice, "demo-token")

    @Test
    fun `all revamped screens render cleanly at 900x700 demo resolution`() {
        val outDir = System.getProperty("dom1no.screenshots.dir")?.takeIf(String::isNotBlank)?.let(::File)
        outDir?.mkdirs()

        // 1. Auth Screen (with subtle error feedback example)
        renderScene("01-auth.png", outDir) {
            CompositionLocalProvider(LocalGameAudio provides NoOpGameAudio) {
                TabletopBackdrop(emeraldGlow = true) {
                    AuthScreen(
                        isSubmitting = false,
                        errorMessage = "Invalid username or password. Please verify your credentials.",
                        onLogin = { _, _ -> },
                        onRegister = { _, _ -> },
                    )
                }
            }
        }

        // 2. Match Lobby / Setup Screen
        renderScene("02-lobby.png", outDir) {
            AppShell(activeTab = AppTab.MATCH) {
                MatchScreenContent(
                    session = session,
                    state = MatchUiState(),
                    onConnect = {},
                    onCreate = { _, _ -> },
                    onDisconnect = {},
                    onSelectTile = {},
                    onSelectEnd = {},
                    onPlace = {},
                    onDraw = {},
                    onPass = {},
                    onLeaveMatch = {},
                )
            }
        }

        // 3. Active 2P Mid-Game Table with selected tile, snaking board & ghost placement slots
        val active2p = MatchServerMessage.MatchState(
            matchId = "match-9f2c8b10-44aa",
            version = 14,
            configuration = MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL,
            seatNumber = 1,
            seats = listOf(
                MatchParticipantDto(alice.playerId, alice.username, 1, null),
                MatchParticipantDto(bob.playerId, bob.username, 2, null),
            ),
            ownHand = listOf(
                TileDto(1, 4),
                TileDto(2, 5),
                TileDto(3, 5),
                TileDto(0, 6),
                TileDto(4, 4),
            ),
            handCounts = listOf(5, 4),
            boardTiles = listOf(
                PlacedTileDto(3, 6),
                PlacedTileDto(6, 6),
                PlacedTileDto(6, 2),
                PlacedTileDto(2, 4),
                PlacedTileDto(4, 4),
                PlacedTileDto(4, 0),
                PlacedTileDto(0, 2),
                PlacedTileDto(2, 1),
            ),
            boneyardCount = 11,
            activeSeatNumber = 1,
            consecutivePasses = 0,
            status = MatchStatusDto.ACTIVE,
        )
        renderScene("03-active-2p.png", outDir) {
            AppShell(activeTab = AppTab.MATCH) {
                MatchScreenContent(
                    session = session,
                    state = MatchUiState(
                        matchId = active2p.matchId,
                        match = active2p,
                        connected = true,
                        selectedTile = TileDto(3, 5),
                        selectedEnd = BoardEndDto.LEFT,
                        action = ActionStatus.CONFIRMED,
                        feedback = "Action confirmed by the server.",
                    ),
                    onConnect = {},
                    onCreate = { _, _ -> },
                    onDisconnect = {},
                    onSelectTile = {},
                    onSelectEnd = {},
                    onPlace = {},
                    onDraw = {},
                    onPass = {},
                    onLeaveMatch = {},
                )
            }
        }

        // 4. Active 4P Partnership Table with long snaking chain + Rejected move feedback
        val active4p = MatchServerMessage.MatchState(
            matchId = "match-4p-club-8821",
            version = 23,
            configuration = MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP,
            seatNumber = 1,
            seats = listOf(
                MatchParticipantDto(alice.playerId, alice.username, 1, 1),
                MatchParticipantDto(bob.playerId, bob.username, 2, 2),
                MatchParticipantDto(clara.playerId, clara.username, 3, 1),
                MatchParticipantDto(dario.playerId, dario.username, 4, 2),
            ),
            ownHand = listOf(
                TileDto(6, 6),
                TileDto(0, 4),
                TileDto(2, 3),
                TileDto(1, 5),
            ),
            handCounts = listOf(4, 3, 5, 4),
            boardTiles = listOf(
                PlacedTileDto(3, 6), PlacedTileDto(6, 5), PlacedTileDto(5, 5), PlacedTileDto(5, 2),
                PlacedTileDto(2, 4), PlacedTileDto(4, 4), PlacedTileDto(4, 1), PlacedTileDto(1, 6),
                PlacedTileDto(6, 0), PlacedTileDto(0, 0), PlacedTileDto(0, 3), PlacedTileDto(3, 1),
            ),
            boneyardCount = 0,
            activeSeatNumber = 1,
            consecutivePasses = 1,
            status = MatchStatusDto.ACTIVE,
        )
        renderScene("04-active-4p-rejected.png", outDir) {
            AppShell(activeTab = AppTab.MATCH) {
                MatchScreenContent(
                    session = session,
                    state = MatchUiState(
                        matchId = active4p.matchId,
                        match = active4p,
                        connected = true,
                        selectedTile = TileDto(6, 6),
                        selectedEnd = BoardEndDto.RIGHT,
                        action = ActionStatus.REJECTED,
                        feedback = "Rejected: Tile 6|6 does not match right open end 1. Hand and turn unchanged.",
                    ),
                    onConnect = {},
                    onCreate = { _, _ -> },
                    onDisconnect = {},
                    onSelectTile = {},
                    onSelectEnd = {},
                    onPlace = {},
                    onDraw = {},
                    onPass = {},
                    onLeaveMatch = {},
                )
            }
        }

        // 5. Disconnected / Unconfirmed State
        renderScene("05-unconfirmed-offline.png", outDir) {
            AppShell(activeTab = AppTab.MATCH) {
                MatchScreenContent(
                    session = session,
                    state = MatchUiState(
                        matchId = active2p.matchId,
                        match = active2p.copy(activeSeatNumber = 2),
                        connected = false,
                        action = ActionStatus.UNCONFIRMED,
                        feedback = "Connection lost. Acceptance is unconfirmed; the board or turn may have changed.",
                    ),
                    onConnect = {},
                    onCreate = { _, _ -> },
                    onDisconnect = {},
                    onSelectTile = {},
                    onSelectEnd = {},
                    onPlace = {},
                    onDraw = {},
                    onPass = {},
                    onLeaveMatch = {},
                )
            }
        }

        // 6. Finished Match Victory Overlay (Blocked Partnership Result)
        val finished4p = active4p.copy(
            status = MatchStatusDto.FINISHED,
            result = MatchResultDto(
                endReason = EndReasonDto.BLOCKED,
                outcomes = mapOf(
                    1 to ParticipantOutcomeDto.WIN,
                    2 to ParticipantOutcomeDto.LOSS,
                    3 to ParticipantOutcomeDto.WIN,
                    4 to ParticipantOutcomeDto.LOSS,
                ),
                remainingPips = mapOf(1 to 5, 2 to 11, 3 to 4, 4 to 9),
            ),
        )
        renderScene("06-finished-match.png", outDir) {
            AppShell(activeTab = AppTab.MATCH) {
                MatchScreenContent(
                    session = session,
                    state = MatchUiState(
                        matchId = finished4p.matchId,
                        match = finished4p,
                        connected = true,
                        action = ActionStatus.CONFIRMED,
                        feedback = "Action confirmed by the server.",
                    ),
                    onConnect = {},
                    onCreate = { _, _ -> },
                    onDisconnect = {},
                    onSelectTile = {},
                    onSelectEnd = {},
                    onPlace = {},
                    onDraw = {},
                    onPass = {},
                    onLeaveMatch = {},
                )
            }
        }

        // 7. Friends Directory Screen
        val friendsState = FriendsUiState(
            query = "player",
            players = listOf(
                PlayerRowState(bob, actionEnabled = true, actionLabel = "Send request"),
                PlayerRowState(clara, actionEnabled = true, actionLabel = "View incoming request", hasIncomingRequest = true),
                PlayerRowState(dario, actionEnabled = false, actionLabel = "Request pending"),
            ),
            feedback = "Request sent to Dario.",
            incomingRequests = listOf(
                FriendRequestDto("req-in-1", clara, alice, FriendRequestStatus.PENDING, 1_700_000_000_000L),
            ),
            outgoingRequests = listOf(
                FriendRequestDto("req-out-1", alice, dario, FriendRequestStatus.PENDING, 1_700_000_000_100L),
            ),
        )
        renderScene("07-friends.png", outDir) {
            AppShell(activeTab = AppTab.FRIENDS) {
                FriendsScreenContent(
                    state = friendsState,
                    onQueryChanged = {},
                    onSearch = {},
                    onSendRequest = { _, _ -> },
                    onRefreshPending = {},
                )
            }
        }
    }

    @Composable
    private fun AppShell(activeTab: AppTab, content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalGameAudio provides NoOpGameAudio) {
            TabletopBackdrop {
                Column(modifier = Modifier.fillMaxSize()) {
                    GameTopBar(
                        username = alice.username,
                        activeTab = activeTab,
                        onSelectTab = {},
                        onLogout = {},
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content()
                    }
                }
            }
        }
    }

    private fun renderScene(
        filename: String,
        outDir: File?,
        width: Int = 900,
        height: Int = 700,
        content: @Composable () -> Unit,
    ) {
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f),
            content = content,
        )
        try {
            val image = scene.render(nanoTime = 1_000_000_000L)
            val png = image.encodeToData(EncodedImageFormat.PNG)?.bytes
            assertTrue(png != null && png.isNotEmpty(), "Rendered PNG for $filename must not be empty")
            if (outDir != null && png != null) {
                File(outDir, filename).writeBytes(png)
            }
        } finally {
            scene.close()
        }
    }
}
