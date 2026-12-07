package dom1no.client.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dom1no.client.audio.LocalGameAudio
import dom1no.client.audio.SoundEffect
import dom1no.client.ui.components.BadgeTone
import dom1no.client.ui.components.CheckIcon
import dom1no.client.ui.components.ClockIcon
import dom1no.client.ui.components.CloseIcon
import dom1no.client.ui.components.CopyableIdPill
import dom1no.client.ui.components.CrownIcon
import dom1no.client.ui.components.DrawStackIcon
import dom1no.client.ui.components.GameButton
import dom1no.client.ui.components.GameButtonStyle
import dom1no.client.ui.components.GameChoiceCard
import dom1no.client.ui.components.GamePanel
import dom1no.client.ui.components.GameProgressShimmer
import dom1no.client.ui.components.GameTextField
import dom1no.client.ui.components.PassIcon
import dom1no.client.ui.components.PlayerMedallion
import dom1no.client.ui.components.PlugIcon
import dom1no.client.ui.components.RefreshIcon
import dom1no.client.ui.components.StatusBadge
import dom1no.client.ui.components.TableIcon
import dom1no.client.ui.components.TrophyIcon
import dom1no.client.ui.components.WarningIcon
import dom1no.client.ui.components.WoodDivider
import dom1no.client.ui.domino.BoneyardStackIcon
import dom1no.client.ui.domino.DominoHandTile
import dom1no.client.ui.domino.FannedTileBacks
import dom1no.client.ui.domino.GhostSlotPlacement
import dom1no.client.ui.domino.computeBoardLayout
import dom1no.client.ui.domino.drawDominoTile
import dom1no.client.ui.domino.drawGhostDominoSlot
import dom1no.client.ui.theme.DominoPalette
import dom1no.client.ui.theme.DominoTypography
import dom1no.client.viewmodel.ActionStatus
import dom1no.client.viewmodel.MatchUiState
import dom1no.client.viewmodel.MatchViewModel
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.EndReasonDto
import dom1no.shared.gameplay.MatchConfigurationDto
import dom1no.shared.gameplay.MatchParticipantDto
import dom1no.shared.gameplay.MatchServerMessage
import dom1no.shared.gameplay.MatchStatusDto
import dom1no.shared.gameplay.ParticipantOutcomeDto
import dom1no.shared.gameplay.TileDto
import kotlin.math.roundToInt

internal fun configurationLabel(configuration: MatchConfigurationDto): String = when (configuration) {
    MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> "2 players · individual draw"
    MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> "3 players · individual draw"
    MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> "4 players · partnership block"
}

internal fun resultText(state: MatchServerMessage.MatchState): String {
    val result = state.result ?: return ""
    val winners = result.outcomes.filterValues { it == ParticipantOutcomeDto.WIN }.keys
    val drawn = result.outcomes.filterValues { it == ParticipantOutcomeDto.DRAW }.keys
    val heading = when {
        drawn.isNotEmpty() -> "Draw"
        state.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> {
            val team = state.seats.firstOrNull { it.seatNumber in winners }?.teamNumber
            "Team $team wins"
        }
        else -> "Seat ${winners.joinToString()} wins"
    }
    val reason = if (result.endReason == EndReasonDto.EMPTY_HAND) "empty hand" else "blocked game"
    val totals = if (result.endReason == EndReasonDto.BLOCKED) {
        if (state.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP) {
            state.seats.groupBy { it.teamNumber }.entries.joinToString { (team, seats) ->
                "Team $team: ${seats.sumOf { result.remainingPips[it.seatNumber] ?: 0 }} pips"
            }
        } else result.remainingPips.entries.joinToString { "Seat ${it.key}: ${it.value} pips" }
    } else ""
    return listOf(heading, reason, totals).filter(String::isNotBlank).joinToString(" — ")
}

@Composable
fun MatchScreen(session: AuthSession, viewModel: MatchViewModel) {
    val state by viewModel.uiState.collectAsState()
    MatchScreenContent(
        session = session,
        state = state,
        onConnect = viewModel::connect,
        onCreate = viewModel::create,
        onDisconnect = viewModel::disconnect,
        onSelectTile = viewModel::selectTile,
        onSelectEnd = viewModel::selectEnd,
        onPlace = viewModel::place,
        onDraw = viewModel::draw,
        onPass = viewModel::pass,
        onLeaveMatch = viewModel::leaveMatch,
    )
}

@Composable
internal fun MatchScreenContent(
    session: AuthSession,
    state: MatchUiState,
    onConnect: (String) -> Unit,
    onCreate: (MatchConfigurationDto, String) -> Unit,
    onDisconnect: () -> Unit,
    onSelectTile: (TileDto) -> Unit,
    onSelectEnd: (BoardEndDto) -> Unit,
    onPlace: () -> Unit,
    onDraw: () -> Unit,
    onPass: () -> Unit,
    onLeaveMatch: () -> Unit,
) {
    MatchAudioEffects(state)

    val match = state.match
    if (match == null) {
        MatchLobbyView(
            session = session,
            state = state,
            onConnect = onConnect,
            onCreate = onCreate,
        )
    } else {
        ActiveDominoTableView(
            session = session,
            state = state,
            match = match,
            onReconnect = { onConnect(match.matchId) },
            onDisconnect = onDisconnect,
            onSelectTile = onSelectTile,
            onSelectEnd = onSelectEnd,
            onPlace = onPlace,
            onDraw = onDraw,
            onPass = onPass,
            onLeaveMatch = onLeaveMatch,
        )
    }
}

/**
 * Triggers crisp procedural tabletop sound cues when authoritative match snapshots change.
 */
@Composable
private fun MatchAudioEffects(state: MatchUiState) {
    val audio = LocalGameAudio.current
    val match = state.match

    var previousMatchId by remember { mutableStateOf<String?>(null) }
    var previousBoardSize by remember { mutableStateOf<Int?>(null) }
    var previousHandSize by remember { mutableStateOf<Int?>(null) }
    var previousPasses by remember { mutableStateOf<Int?>(null) }
    var previousActiveSeat by remember { mutableStateOf<Int?>(null) }
    var previousStatus by remember { mutableStateOf<MatchStatusDto?>(null) }
    var previousAction by remember { mutableStateOf(state.action) }
    var previousFeedback by remember { mutableStateOf(state.feedback) }

    LaunchedEffect(
        match?.matchId,
        match?.version,
        match?.boardTiles?.size,
        match?.ownHand?.size,
        match?.consecutivePasses,
        match?.activeSeatNumber,
        match?.status,
    ) {
        if (match == null) {
            previousMatchId = null
            previousBoardSize = null
            previousHandSize = null
            previousPasses = null
            previousActiveSeat = null
            previousStatus = null
            return@LaunchedEffect
        }
        val sameMatch = previousMatchId == match.matchId
        if (sameMatch) {
            val boardGrew = previousBoardSize != null && match.boardTiles.size > previousBoardSize!!
            val handGrew = previousHandSize != null && match.ownHand.size > previousHandSize!!
            val passesGrew = previousPasses != null && match.consecutivePasses > previousPasses!!
            val justFinished = previousStatus != MatchStatusDto.FINISHED && match.status == MatchStatusDto.FINISHED
            val becameMyTurn = match.status == MatchStatusDto.ACTIVE &&
                previousActiveSeat != null &&
                previousActiveSeat != match.seatNumber &&
                match.activeSeatNumber == match.seatNumber

            when {
                justFinished -> {
                    val myOutcome = match.result?.outcomes?.get(match.seatNumber)
                    when (myOutcome) {
                        ParticipantOutcomeDto.WIN -> audio.play(SoundEffect.MATCH_WIN)
                        ParticipantOutcomeDto.LOSS -> audio.play(SoundEffect.MATCH_LOSS)
                        ParticipantOutcomeDto.DRAW, null -> audio.play(SoundEffect.MATCH_DRAW)
                    }
                }
                boardGrew -> {
                    audio.play(SoundEffect.TILE_PLACE)
                    if (becameMyTurn) audio.play(SoundEffect.TURN_CHIME)
                }
                handGrew -> audio.play(SoundEffect.TILE_DRAW)
                passesGrew -> {
                    audio.play(SoundEffect.PASS_WHOOSH)
                    if (becameMyTurn) audio.play(SoundEffect.TURN_CHIME)
                }
                becameMyTurn -> audio.play(SoundEffect.TURN_CHIME)
            }
        }
        previousMatchId = match.matchId
        previousBoardSize = match.boardTiles.size
        previousHandSize = match.ownHand.size
        previousPasses = match.consecutivePasses
        previousActiveSeat = match.activeSeatNumber
        previousStatus = match.status
    }

    LaunchedEffect(state.action, state.feedback) {
        val rejectedNow = state.action == ActionStatus.REJECTED &&
            (previousAction != ActionStatus.REJECTED || previousFeedback != state.feedback)
        if (rejectedNow) {
            audio.play(SoundEffect.MOVE_REJECTED)
        }
        previousAction = state.action
        previousFeedback = state.feedback
    }
}

@Composable
private fun MatchLobbyView(
    session: AuthSession,
    state: MatchUiState,
    onConnect: (String) -> Unit,
    onCreate: (MatchConfigurationDto, String) -> Unit,
) {
    var matchId by remember { mutableStateOf(state.matchId) }
    var configuration by remember { mutableStateOf(MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL) }
    var roster by remember(session.player.playerId) { mutableStateOf(session.player.playerId + "\n") }
    val requiredSeats = when (configuration) {
        MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> 2
        MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> 3
        MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> 4
    }
    val enteredSeats = remember(roster) { roster.split(Regex("[,\\s]+")).count(String::isNotBlank) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        val wide = maxWidth >= 740.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Identity & Status Strip
            GamePanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = DominoPalette.GoldPrimary.copy(alpha = 0.45f),
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerMedallion(label = session.player.username, active = true, size = 38.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText("Table Lobby · ${session.player.username}", style = DominoTypography.titleLarge)
                            BasicText(
                                "Share your Player ID to arrange a match, or join an active Match ID.",
                                style = DominoTypography.bodySmall,
                            )
                        }
                    }
                    CopyableIdPill(
                        label = "Player ID",
                        value = session.player.playerId,
                        modifier = Modifier.widthIn(max = 360.dp),
                    )
                }
            }

            // Connection / action status banner
            AuthoritativeFeedbackBanner(
                action = state.action,
                feedback = state.feedback,
                connected = state.connected,
                hasSnapshot = false,
                connecting = state.connecting || state.creating,
            )

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    JoinTablePanel(
                        matchId = matchId,
                        onMatchIdChange = { matchId = it },
                        state = state,
                        onConnect = onConnect,
                        modifier = Modifier.weight(0.92f),
                    )
                    CreateTablePanel(
                        configuration = configuration,
                        onConfigurationChange = { configuration = it },
                        roster = roster,
                        onRosterChange = { roster = it },
                        enteredSeats = enteredSeats,
                        requiredSeats = requiredSeats,
                        state = state,
                        onCreate = onCreate,
                        modifier = Modifier.weight(1.18f),
                    )
                }
            } else {
                JoinTablePanel(
                    matchId = matchId,
                    onMatchIdChange = { matchId = it },
                    state = state,
                    onConnect = onConnect,
                    modifier = Modifier.fillMaxWidth(),
                )
                CreateTablePanel(
                    configuration = configuration,
                    onConfigurationChange = { configuration = it },
                    roster = roster,
                    onRosterChange = { roster = it },
                    enteredSeats = enteredSeats,
                    requiredSeats = requiredSeats,
                    state = state,
                    onCreate = onCreate,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun JoinTablePanel(
    matchId: String,
    onMatchIdChange: (String) -> Unit,
    state: MatchUiState,
    onConnect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    GamePanel(
        modifier = modifier,
        accentBorder = DominoPalette.WalnutBorder,
        padding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlugIcon(DominoPalette.GoldBright, size = 16.dp)
                BasicText("JOIN EXISTING TABLE", style = DominoTypography.sectionEyebrow)
            }
            BasicText(
                "Paste a Match ID created by another player to connect to your assigned seat.",
                style = DominoTypography.bodySmall,
            )
            GameTextField(
                value = matchId,
                onValueChange = onMatchIdChange,
                label = "Match ID",
                placeholder = "e.g. 9f2c8b10-…",
                monospace = true,
                enabled = !state.connecting && !state.creating,
            )
            if (state.connecting) {
                GameProgressShimmer()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameButton(
                    text = if (state.connecting) "Connecting…" else "Connect to Table",
                    onClick = { onConnect(matchId) },
                    enabled = matchId.isNotBlank() && !state.connecting && !state.creating,
                    style = GameButtonStyle.GOLD,
                    leadingIcon = { tint -> PlugIcon(tint, size = 13.dp) },
                    modifier = Modifier.weight(1f),
                )
                if (state.matchId.isNotBlank()) {
                    GameButton(
                        text = "Reconnect",
                        onClick = { onConnect(state.matchId) },
                        enabled = !state.connecting && !state.creating,
                        style = GameButtonStyle.WALNUT,
                        leadingIcon = { tint -> RefreshIcon(tint, size = 13.dp) },
                    )
                }
            }
            WoodDivider()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText("SERVER-AUTHORITATIVE PLAY", style = DominoTypography.badge.copy(color = DominoPalette.GoldPrimary))
                BasicText(
                    "Your hand and the board update strictly from confirmed server snapshots. Reconnecting fetches fresh state without retrying moves.",
                    style = DominoTypography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun CreateTablePanel(
    configuration: MatchConfigurationDto,
    onConfigurationChange: (MatchConfigurationDto) -> Unit,
    roster: String,
    onRosterChange: (String) -> Unit,
    enteredSeats: Int,
    requiredSeats: Int,
    state: MatchUiState,
    onCreate: (MatchConfigurationDto, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    GamePanel(
        modifier = modifier,
        accentBorder = DominoPalette.EmeraldBorder.copy(alpha = 0.55f),
        padding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TableIcon(DominoPalette.EmeraldBright, size = 16.dp)
                    BasicText("ARRANGE NEW TABLE", style = DominoTypography.sectionEyebrow.copy(color = DominoPalette.EmeraldBright))
                }
                StatusBadge(
                    text = "$enteredSeats / $requiredSeats SEATS",
                    tone = if (enteredSeats == requiredSeats) BadgeTone.EMERALD else BadgeTone.GOLD,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                MatchConfigurationDto.entries.forEach { option ->
                    val (seats, partnership, subtitle) = when (option) {
                        MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> Triple(2, false, "7 tiles each · 14-tile boneyard")
                        MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> Triple(3, false, "7 tiles each · 7-tile boneyard")
                        MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> Triple(4, true, "Seats 1 & 3 vs 2 & 4 · no boneyard")
                    }
                    GameChoiceCard(
                        title = configurationLabel(option),
                        subtitle = subtitle,
                        seatCount = seats,
                        partnership = partnership,
                        selected = configuration == option,
                        enabled = !state.creating && !state.connecting,
                        onClick = { onConfigurationChange(option) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            GameTextField(
                value = roster,
                onValueChange = onRosterChange,
                label = "Seat Roster (Player IDs in seat order, one per line)",
                placeholder = "Paste $requiredSeats registered player IDs, including yours",
                singleLine = false,
                minLines = 3,
                maxLines = 4,
                monospace = true,
                enabled = !state.creating && !state.connecting,
            )

            if (state.creating) {
                GameProgressShimmer()
            }

            GameButton(
                text = if (state.creating) "Creating Match…" else "Create Match & Connect",
                onClick = { onCreate(configuration, roster) },
                enabled = !state.creating && !state.connecting,
                style = GameButtonStyle.EMERALD,
                leadingIcon = { tint -> TableIcon(tint, size = 14.dp) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ActiveDominoTableView(
    session: AuthSession,
    state: MatchUiState,
    match: MatchServerMessage.MatchState,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSelectTile: (TileDto) -> Unit,
    onSelectEnd: (BoardEndDto) -> Unit,
    onPlace: () -> Unit,
    onDraw: () -> Unit,
    onPass: () -> Unit,
    onLeaveMatch: () -> Unit,
) {
    val audio = LocalGameAudio.current
    var hideResultOverlay by remember(match.matchId, match.status) { mutableStateOf(false) }

    // Track newly placed tile index to highlight smoothly when the server confirms a placement
    var prevBoardSize by remember(match.matchId) { mutableStateOf(match.boardTiles.size) }
    var prevFirstTile by remember(match.matchId) { mutableStateOf(match.boardTiles.firstOrNull()) }
    var newestTileIndex by remember(match.matchId) { mutableStateOf<Int?>(null) }

    LaunchedEffect(match.version, match.boardTiles) {
        if (match.boardTiles.size > prevBoardSize) {
            newestTileIndex = if (prevFirstTile != null && match.boardTiles.firstOrNull() != prevFirstTile) {
                0
            } else {
                match.boardTiles.lastIndex
            }
        }
        prevBoardSize = match.boardTiles.size
        prevFirstTile = match.boardTiles.firstOrNull()
    }

    val opponents = remember(match.seats, match.seatNumber) {
        val sorted = match.seats.sortedBy { it.seatNumber }
        val myIdx = sorted.indexOfFirst { it.seatNumber == match.seatNumber }.coerceAtLeast(0)
        // Rotate seat order clockwise starting after my seat
        (1 until sorted.size).map { offset -> sorted[(myIdx + offset) % sorted.size] }
    }
    val mySeat = remember(match.seats, match.seatNumber) {
        match.seats.firstOrNull { it.seatNumber == match.seatNumber }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Compact Match Utility Bar
            MatchUtilityBar(
                match = match,
                connected = state.connected,
                connecting = state.connecting,
                onReconnect = onReconnect,
                onDisconnect = onDisconnect,
                showResultButton = match.status == MatchStatusDto.FINISHED && hideResultOverlay,
                onShowResult = { hideResultOverlay = false },
            )

            // 2. Opponent Seats HUD Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                opponents.forEach { seat ->
                    val count = match.handCounts.getOrElse(seat.seatNumber - 1) { 0 }
                    val isActive = match.status == MatchStatusDto.ACTIVE && seat.seatNumber == match.activeSeatNumber
                    val isPartner = mySeat?.teamNumber != null && seat.teamNumber == mySeat.teamNumber
                    val cardModifier = if (opponents.size == 1) {
                        Modifier.widthIn(min = 340.dp, max = 440.dp)
                    } else {
                        Modifier.weight(1f)
                    }
                    OpponentSeatCard(
                        seat = seat,
                        tileCount = count,
                        isActive = isActive,
                        isPartner = isPartner,
                        modifier = cardModifier,
                    )
                }
            }

            // 3. Framed Emerald Felt Tabletop Arena
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    // Carved dark mahogany table rail frame
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF4C3120), Color(0xFF2B1B11), Color(0xFF1A0F09)),
                        ),
                    )
                    .border(1.5.dp, DominoPalette.GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .padding(7.dp),
            ) {
                // Inner emerald felt table surface
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, DominoPalette.FeltPinstripe.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                ) {
                    // Rich radial-lit felt background + subtle inner pinstripe & club watermark
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    DominoPalette.FeltLamp,
                                    DominoPalette.FeltCenter,
                                    DominoPalette.FeltMid,
                                    DominoPalette.FeltEdge,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.45f),
                                radius = maxOf(size.width, size.height) * 0.68f,
                            ),
                        )
                        // Subtle gold-tinted tournament pinstripe inset
                        val inset = 10.dp.toPx()
                        drawRoundRect(
                            color = DominoPalette.GoldPrimary.copy(alpha = 0.16f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = 1.2f),
                        )
                        // Subtle brass corner rivets on the felt border
                        val rivetInset = 18.dp.toPx()
                        val rivetR = 2.4.dp.toPx()
                        listOf(
                            Offset(rivetInset, rivetInset),
                            Offset(size.width - rivetInset, rivetInset),
                            Offset(rivetInset, size.height - rivetInset),
                            Offset(size.width - rivetInset, size.height - rivetInset),
                        ).forEach { pt ->
                            drawCircle(DominoPalette.GoldPrimary.copy(alpha = 0.32f), radius = rivetR, center = pt)
                        }
                        // Subtle center medallion circle on the felt
                        val r = minOf(size.width, size.height) * 0.28f
                        drawCircle(
                            color = Color(0x12F0C662),
                            radius = r,
                            center = Offset(size.width / 2f, size.height / 2f),
                            style = Stroke(width = 1.5f),
                        )
                    }

                    // Interactive Snaking Domino Chain Canvas
                    DominoBoardArena(
                        match = match,
                        canAct = state.canAct,
                        selectedTile = state.selectedTile,
                        selectedEnd = state.selectedEnd,
                        newestTileIndex = newestTileIndex,
                        onGhostEndClick = { end ->
                            onSelectEnd(end)
                            if (state.selectedTile != null) {
                                onPlace()
                            } else {
                                audio.play(SoundEffect.TILE_SELECT)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 34.dp, bottom = 46.dp, start = 14.dp, end = 14.dp),
                    )

                    // Top-left Boneyard Stack HUD (inside felt corner)
                    BoneyardHudPill(
                        boneyardCount = match.boneyardCount,
                        configuration = match.configuration,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                    )

                    // Top-center Open Ends indicator pill (clear text readout)
                    OpenEndsHudPill(
                        leftPip = match.boardTiles.firstOrNull()?.leftPip,
                        rightPip = match.boardTiles.lastOrNull()?.rightPip,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp),
                    )

                    // Top-right Passes / Version readout
                    TableCountersPill(
                        passes = match.consecutivePasses,
                        version = match.version,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                    )

                    // Bottom-anchored Authoritative Status & Feedback Banner (shakes on rejection!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        AuthoritativeFeedbackBanner(
                            action = state.action,
                            feedback = state.feedback,
                            connected = state.connected,
                            hasSnapshot = true,
                            connecting = state.connecting,
                        )
                    }
                }
            }

            // 4. Bottom Carved Mahogany Player Hand Rack & Action Controls
            PlayerHandDock(
                session = session,
                state = state,
                match = match,
                mySeat = mySeat,
                onSelectTile = { tile ->
                    audio.play(SoundEffect.TILE_SELECT)
                    onSelectTile(tile)
                },
                onSelectEnd = { end ->
                    audio.play(SoundEffect.TILE_SELECT)
                    onSelectEnd(end)
                },
                onPlace = onPlace,
                onDraw = onDraw,
                onPass = onPass,
            )
        }

        // 5. Celebratory Finished Match Result Overlay
        if (match.status == MatchStatusDto.FINISHED && !hideResultOverlay) {
            MatchResultOverlay(
                match = match,
                onLeaveMatch = onLeaveMatch,
                onInspectBoard = { hideResultOverlay = true },
            )
        }
    }
}

@Composable
private fun MatchUtilityBar(
    match: MatchServerMessage.MatchState,
    connected: Boolean,
    connecting: Boolean,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    showResultButton: Boolean,
    onShowResult: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DominoPalette.WalnutPanel)
            .border(1.dp, DominoPalette.WalnutBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            StatusBadge(
                text = when (match.configuration) {
                    MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> "2P DRAW"
                    MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> "3P DRAW"
                    MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> "4P 2v2 BLOCK"
                },
                tone = BadgeTone.GOLD,
                icon = { tint -> TableIcon(tint, size = 11.dp) },
            )
            CopyableIdPill(
                label = "Match",
                value = match.matchId,
                modifier = Modifier.widthIn(max = 260.dp),
            )
            StatusBadge(
                text = if (connected) "LIVE" else "OFFLINE",
                tone = if (connected) BadgeTone.EMERALD else BadgeTone.AMBER,
                icon = { tint ->
                    if (connected) CheckIcon(tint, size = 10.dp) else WarningIcon(tint, size = 10.dp)
                },
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showResultButton) {
                GameButton(
                    text = "View Result",
                    onClick = onShowResult,
                    style = GameButtonStyle.GOLD,
                    compact = true,
                    leadingIcon = { tint -> TrophyIcon(tint, size = 13.dp) },
                )
            }
            if (!connected) {
                GameButton(
                    text = if (connecting) "Reconnecting…" else "Reconnect",
                    onClick = onReconnect,
                    enabled = !connecting,
                    style = GameButtonStyle.GOLD,
                    compact = true,
                    leadingIcon = { tint -> RefreshIcon(tint, size = 12.dp) },
                )
            } else {
                GameButton(
                    text = "Disconnect",
                    onClick = onDisconnect,
                    style = GameButtonStyle.WALNUT,
                    compact = true,
                )
            }
        }
    }
}

@Composable
private fun OpponentSeatCard(
    seat: MatchParticipantDto,
    tileCount: Int,
    isActive: Boolean,
    isPartner: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        if (isActive) DominoPalette.GoldBright else DominoPalette.WalnutBorder,
    )
    val shape = RoundedCornerShape(11.dp)
    val displayName = seat.username.takeIf { it.isNotBlank() && it != seat.participantId }
        ?: "Seat ${seat.seatNumber}"

    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (isActive) {
                        listOf(Color(0xFF3E2B15), Color(0xFF281B0D))
                    } else {
                        listOf(DominoPalette.WalnutPanelTop, DominoPalette.WalnutPanel)
                    },
                ),
            )
            .border(if (isActive) 1.6.dp else 1.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            PlayerMedallion(
                label = displayName,
                active = isActive,
                accent = if (seat.teamNumber == 2) DominoPalette.SapphireBright else DominoPalette.GoldPrimary,
                size = 30.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = displayName,
                        style = DominoTypography.titleSmall.copy(
                            color = if (isActive) DominoPalette.GoldHighlight else DominoPalette.TextPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isPartner) {
                        StatusBadge(text = "PARTNER", tone = BadgeTone.EMERALD)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "Seat ${seat.seatNumber}",
                        style = DominoTypography.bodySmall,
                    )
                    seat.teamNumber?.let { team ->
                        StatusBadge(
                            text = "TEAM $team",
                            tone = if (team == 1) BadgeTone.GOLD else BadgeTone.SAPPHIRE,
                        )
                    }
                    if (isActive) {
                        StatusBadge(
                            text = "ACTIVE",
                            tone = BadgeTone.GOLD,
                            icon = { tint -> CrownIcon(tint, size = 10.dp) },
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FannedTileBacks(count = tileCount)
            StatusBadge(
                text = "$tileCount",
                tone = if (tileCount <= 2) BadgeTone.AMBER else BadgeTone.NEUTRAL,
            )
        }
    }
}

@Composable
private fun BoneyardHudPill(
    boneyardCount: Int,
    configuration: MatchConfigurationDto,
    modifier: Modifier = Modifier,
) {
    val hasBoneyard = configuration != MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xAA0C281C))
            .border(1.dp, DominoPalette.FeltPinstripe, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoneyardStackIcon(count = boneyardCount)
        Column {
            BasicText(
                text = if (hasBoneyard) "BONEYARD" else "BLOCK MODE",
                style = DominoTypography.badge.copy(color = DominoPalette.GoldPrimary),
            )
            BasicText(
                text = if (hasBoneyard) "$boneyardCount tiles" else "No boneyard",
                style = DominoTypography.titleSmall.copy(color = DominoPalette.TextPrimary),
            )
        }
    }
}

@Composable
private fun OpenEndsHudPill(
    leftPip: Int?,
    rightPip: Int?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xBB0A2217))
            .border(1.dp, DominoPalette.GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText("OPEN ENDS", style = DominoTypography.badge.copy(color = DominoPalette.GoldPrimary))
        if (leftPip == null || rightPip == null) {
            BasicText("Awaiting opening tile", style = DominoTypography.titleSmall)
        } else {
            BasicText(
                text = "◀ LEFT $leftPip",
                style = DominoTypography.titleSmall.copy(color = DominoPalette.GoldHighlight),
            )
            BasicText("·", style = DominoTypography.titleSmall.copy(color = DominoPalette.TextMuted))
            BasicText(
                text = "RIGHT $rightPip ▶",
                style = DominoTypography.titleSmall.copy(color = DominoPalette.GoldHighlight),
            )
        }
    }
}

@Composable
private fun TableCountersPill(
    passes: Int,
    version: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xAA0C281C))
            .border(1.dp, DominoPalette.FeltPinstripe, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = "PASSES: $passes",
            style = DominoTypography.badge.copy(
                color = if (passes > 0) DominoPalette.AmberBright else DominoPalette.TextSecondary,
            ),
        )
        BasicText("·", style = DominoTypography.badge.copy(color = DominoPalette.TextMuted))
        BasicText(
            text = "v$version",
            style = DominoTypography.badge.copy(color = DominoPalette.TextMuted),
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DominoBoardArena(
    match: MatchServerMessage.MatchState,
    canAct: Boolean,
    selectedTile: TileDto?,
    selectedEnd: BoardEndDto,
    newestTileIndex: Int?,
    onGhostEndClick: (BoardEndDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition()
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
    )

    var hoveredEnd by remember { mutableStateOf<BoardEndDto?>(null) }
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Dynamically size row wrap limit based on arena aspect ratio
        val maxRowUnits = remember(widthPx, heightPx) {
            ((widthPx / heightPx) * 4.9f).coerceIn(8.5f, 13.5f)
        }
        val layout = remember(match.boardTiles, maxRowUnits) {
            computeBoardLayout(match.boardTiles, maxRowUnits = maxRowUnits)
        }

        val maxUnitPx = with(density) { 33.dp.toPx() }
        val unitPx = minOf(
            maxUnitPx,
            widthPx / layout.boundsWidth,
            heightPx / layout.boundsHeight,
        ).coerceAtLeast(with(density) { 12.dp.toPx() })

        val originX = (widthPx - layout.boundsWidth * unitPx) / 2f - layout.minX * unitPx
        val originY = (heightPx - layout.boundsHeight * unitPx) / 2f - layout.minY * unitPx

        fun ghostRect(slot: GhostSlotPlacement): Pair<Offset, Size> {
            val tl = Offset(originX + slot.left * unitPx, originY + slot.top * unitPx)
            val sz = Size(slot.width * unitPx, slot.height * unitPx)
            return tl to sz
        }

        fun hitTestEnd(pos: Offset): BoardEndDto? {
            if (!canAct) return null
            val pad = 8f
            val (lTl, lSz) = ghostRect(layout.leftGhost)
            if (pos.x in (lTl.x - pad)..(lTl.x + lSz.width + pad) &&
                pos.y in (lTl.y - pad)..(lTl.y + lSz.height + pad)
            ) return BoardEndDto.LEFT
            val (rTl, rSz) = ghostRect(layout.rightGhost)
            if (pos.x in (rTl.x - pad)..(rTl.x + rSz.width + pad) &&
                pos.y in (rTl.y - pad)..(rTl.y + rSz.height + pad)
            ) return BoardEndDto.RIGHT
            return null
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerHoverIcon(if (hoveredEnd != null && canAct) PointerIcon.Hand else PointerIcon.Default)
                .onPointerEvent(PointerEventType.Move) { event ->
                    val pos = event.changes.firstOrNull()?.position
                    hoveredEnd = if (pos != null) hitTestEnd(pos) else null
                }
                .onPointerEvent(PointerEventType.Exit) {
                    hoveredEnd = null
                }
                .onPointerEvent(PointerEventType.Press) { event ->
                    val pos = event.changes.firstOrNull()?.position
                    val hit = if (pos != null) hitTestEnd(pos) else null
                    if (hit != null) {
                        onGhostEndClick(hit)
                    }
                },
        ) {
            // Draw interactive ghost slots when player can act
            if (canAct) {
                val (leftTl, leftSz) = ghostRect(layout.leftGhost)
                drawGhostDominoSlot(
                    topLeft = leftTl,
                    slotSize = leftSz,
                    horizontal = layout.leftGhost.horizontal,
                    selectedEnd = selectedEnd == BoardEndDto.LEFT,
                    hovered = hoveredEnd == BoardEndDto.LEFT,
                    pulseAlpha = pulse,
                    previewTile = selectedTile,
                    openPip = layout.leftGhost.openPip,
                    attachOnFirstHalf = layout.leftGhost.attachOnFirstHalf,
                )

                val (rightTl, rightSz) = ghostRect(layout.rightGhost)
                drawGhostDominoSlot(
                    topLeft = rightTl,
                    slotSize = rightSz,
                    horizontal = layout.rightGhost.horizontal,
                    selectedEnd = selectedEnd == BoardEndDto.RIGHT,
                    hovered = hoveredEnd == BoardEndDto.RIGHT,
                    pulseAlpha = pulse,
                    previewTile = selectedTile,
                    openPip = layout.rightGhost.openPip,
                    attachOnFirstHalf = layout.rightGhost.attachOnFirstHalf,
                )
            }

            // Draw all confirmed placed tiles in the snaking chain
            for (placed in layout.tiles) {
                val tl = Offset(originX + placed.left * unitPx, originY + placed.top * unitPx)
                val sz = Size(placed.width * unitPx, placed.height * unitPx)
                drawDominoTile(
                    topLeft = tl,
                    tileSize = sz,
                    firstPip = placed.firstPip,
                    secondPip = placed.secondPip,
                    horizontal = placed.horizontal,
                    highlighted = newestTileIndex == placed.index,
                )
            }
        }

        // Crisp floating end badges anchored accurately to Left and Right slots (or chain ends when not acting)
        if (match.boardTiles.isNotEmpty()) {
            val (leftTl, leftSz) = ghostRect(layout.leftGhost)
            val (rightTl, rightSz) = ghostRect(layout.rightGhost)
            val firstTile = layout.tiles.first()
            val lastTile = layout.tiles.last()

            val leftCenter = if (canAct) {
                Offset(leftTl.x + leftSz.width / 2f, leftTl.y - with(density) { 14.dp.toPx() })
            } else {
                Offset(
                    originX + firstTile.centerX * unitPx,
                    originY + firstTile.top * unitPx - with(density) { 14.dp.toPx() },
                )
            }
            val rightCenter = if (canAct) {
                Offset(rightTl.x + rightSz.width / 2f, rightTl.y + rightSz.height + with(density) { 14.dp.toPx() })
            } else {
                Offset(
                    originX + lastTile.centerX * unitPx,
                    originY + lastTile.bottom * unitPx + with(density) { 14.dp.toPx() },
                )
            }

            EndMarkerBadge(
                label = if (canAct && selectedTile != null) "PLACE L (${layout.leftGhost.openPip})" else "LEFT · ${layout.leftGhost.openPip}",
                active = canAct && selectedEnd == BoardEndDto.LEFT,
                hovered = hoveredEnd == BoardEndDto.LEFT,
                centerPx = leftCenter,
                maxWidthPx = widthPx,
                maxHeightPx = heightPx,
            )

            EndMarkerBadge(
                label = if (canAct && selectedTile != null) "PLACE R (${layout.rightGhost.openPip})" else "RIGHT · ${layout.rightGhost.openPip}",
                active = canAct && selectedEnd == BoardEndDto.RIGHT,
                hovered = hoveredEnd == BoardEndDto.RIGHT,
                centerPx = rightCenter,
                maxWidthPx = widthPx,
                maxHeightPx = heightPx,
            )
        }
    }
}

@Composable
private fun EndMarkerBadge(
    label: String,
    active: Boolean,
    hovered: Boolean,
    centerPx: Offset,
    maxWidthPx: Float,
    maxHeightPx: Float,
) {
    val density = LocalDensity.current
    val containerW = 116.dp
    val containerH = 22.dp
    val halfW = with(density) { (containerW / 2).toPx() }
    val halfH = with(density) { (containerH / 2).toPx() }
    val clampedX = (centerPx.x - halfW).coerceIn(2f, (maxWidthPx - halfW * 2f - 2f).coerceAtLeast(2f))
    val clampedY = (centerPx.y - halfH).coerceIn(2f, (maxHeightPx - halfH * 2f - 2f).coerceAtLeast(2f))
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .size(width = containerW, height = containerH),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(
                    when {
                        hovered -> DominoPalette.GoldBright
                        active -> Color(0xEC2E2009)
                        else -> Color(0xD8092217)
                    },
                )
                .border(
                    1.dp,
                    when {
                        hovered -> DominoPalette.GoldHighlight
                        active -> DominoPalette.GoldBright
                        else -> DominoPalette.FeltPinstripe
                    },
                    shape,
                )
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            BasicText(
                text = label,
                style = DominoTypography.badge.copy(
                    color = when {
                        hovered -> DominoPalette.TextOnGold
                        active -> DominoPalette.GoldHighlight
                        else -> DominoPalette.TextSecondary
                    },
                ),
                maxLines = 1,
            )
        }
    }
}

/**
 * Authoritative status & feedback banner with explicit non-color-only status pill
 * (distinguishing Confirmed, Pending, Rejected, Not Sent, and Unconfirmed) + shake on rejection.
 */
@Composable
private fun AuthoritativeFeedbackBanner(
    action: ActionStatus,
    feedback: String,
    connected: Boolean,
    hasSnapshot: Boolean,
    connecting: Boolean,
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(action, feedback) {
        if (action == ActionStatus.REJECTED) {
            val pattern = listOf(10f, -9f, 7f, -5f, 3f, 0f)
            for (target in pattern) {
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val (badgeLabel, tone, bg, border, textColor) = when (action) {
        ActionStatus.REJECTED -> StatusVisual(
            "REJECTED",
            BadgeTone.CRIMSON,
            DominoPalette.CrimsonBg.copy(alpha = 0.94f),
            DominoPalette.CrimsonBright,
            DominoPalette.CrimsonText,
        )
        ActionStatus.UNCONFIRMED -> StatusVisual(
            "UNCONFIRMED",
            BadgeTone.AMBER,
            DominoPalette.AmberBg.copy(alpha = 0.94f),
            DominoPalette.AmberBorder,
            DominoPalette.AmberText,
        )
        ActionStatus.NOT_SENT -> StatusVisual(
            "NOT SENT",
            BadgeTone.SAPPHIRE,
            DominoPalette.SapphireBg.copy(alpha = 0.94f),
            DominoPalette.SapphireBorder,
            DominoPalette.SapphireText,
        )
        ActionStatus.PENDING -> StatusVisual(
            "PENDING",
            BadgeTone.AMBER,
            Color(0xE832220B),
            DominoPalette.GoldPrimary,
            DominoPalette.GoldHighlight,
        )
        ActionStatus.CONFIRMED -> StatusVisual(
            "CONFIRMED",
            BadgeTone.EMERALD,
            Color(0xE00C2E1E),
            DominoPalette.EmeraldBorder,
            DominoPalette.TextOnEmerald,
        )
        ActionStatus.IDLE -> StatusVisual(
            if (connecting) "WORKING" else "READY",
            BadgeTone.NEUTRAL,
            Color(0xD81B120C),
            DominoPalette.WalnutBorder,
            DominoPalette.TextSecondary,
        )
    }

    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.2.dp, border, shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusBadge(
            text = badgeLabel,
            tone = tone,
            icon = { tint ->
                when (action) {
                    ActionStatus.REJECTED -> CloseIcon(tint, size = 10.dp)
                    ActionStatus.UNCONFIRMED, ActionStatus.NOT_SENT -> WarningIcon(tint, size = 10.dp)
                    ActionStatus.PENDING -> ClockIcon(tint, size = 10.dp)
                    ActionStatus.CONFIRMED -> CheckIcon(tint, size = 10.dp)
                    ActionStatus.IDLE -> TableIcon(tint, size = 10.dp)
                }
            },
        )
        BasicText(
            text = buildString {
                append(feedback)
                if (hasSnapshot && !connected) {
                    append(" · Last confirmed snapshot — may be out of date.")
                }
            },
            style = DominoTypography.bodySmall.copy(color = textColor),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private data class StatusVisual(
    val label: String,
    val tone: BadgeTone,
    val bg: Color,
    val border: Color,
    val textColor: Color,
)

@Composable
private fun PlayerHandDock(
    session: AuthSession,
    state: MatchUiState,
    match: MatchServerMessage.MatchState,
    mySeat: MatchParticipantDto?,
    onSelectTile: (TileDto) -> Unit,
    onSelectEnd: (BoardEndDto) -> Unit,
    onPlace: () -> Unit,
    onDraw: () -> Unit,
    onPass: () -> Unit,
) {
    val isMyTurn = match.status == MatchStatusDto.ACTIVE && match.activeSeatNumber == match.seatNumber
    val borderColor by animateColorAsState(
        if (isMyTurn) DominoPalette.GoldBright else DominoPalette.WalnutBorder,
    )
    val leftPip = match.boardTiles.firstOrNull()?.leftPip
    val rightPip = match.boardTiles.lastOrNull()?.rightPip
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(DominoPalette.WalnutPanelTop, DominoPalette.WalnutDark),
                ),
            )
            .border(if (isMyTurn) 1.5.dp else 1.dp, borderColor, shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top row of dock: Your Seat HUD + Interactive Ivory Hand Tray
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Your Seat Status Card
            Column(
                modifier = Modifier
                    .widthIn(min = 148.dp, max = 182.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DominoPalette.WalnutInput)
                    .border(
                        1.dp,
                        if (isMyTurn) DominoPalette.GoldPrimary else DominoPalette.WalnutBorderSoft,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerMedallion(
                        label = session.player.username,
                        active = isMyTurn,
                        accent = if (mySeat?.teamNumber == 2) DominoPalette.SapphireBright else DominoPalette.GoldPrimary,
                        size = 28.dp,
                    )
                    Column {
                        BasicText(
                            text = "${session.player.username} (You)",
                            style = DominoTypography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(
                            text = buildString {
                                append("Seat ${match.seatNumber}")
                                mySeat?.teamNumber?.let { append(" · Team $it") }
                            },
                            style = DominoTypography.bodySmall,
                        )
                    }
                }
                StatusBadge(
                    text = when {
                        match.status == MatchStatusDto.FINISHED -> "MATCH OVER"
                        isMyTurn -> "YOUR TURN"
                        else -> "WAIT · SEAT ${match.activeSeatNumber}"
                    },
                    tone = when {
                        match.status == MatchStatusDto.FINISHED -> BadgeTone.NEUTRAL
                        isMyTurn -> BadgeTone.GOLD
                        else -> BadgeTone.SAPPHIRE
                    },
                    icon = { tint ->
                        if (isMyTurn) CrownIcon(tint, size = 10.dp) else ClockIcon(tint, size = 10.dp)
                    },
                )
                BasicText(
                    text = "${match.ownHand.size} tiles in hand",
                    style = DominoTypography.bodySmall.copy(color = DominoPalette.TextMuted),
                )
            }

            // Right: Carved wooden tile rack with interactive ivory domino tiles
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF150D08), Color(0xFF21150E)),
                        ),
                    )
                    .border(1.dp, DominoPalette.WalnutBorderSoft, RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                if (match.ownHand.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(92.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "No tiles remaining in your hand.",
                            style = DominoTypography.bodySmall,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 18.dp, bottom = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        match.ownHand.forEach { tile ->
                            DominoHandTile(
                                tile = tile,
                                selected = state.selectedTile == tile,
                                enabled = state.canAct,
                                onClick = { onSelectTile(tile) },
                                tileWidth = 42.dp,
                                tileHeight = 78.dp,
                            )
                        }
                    }
                }
            }
        }

        // Bottom row of dock: Explicit End Selector + Place / Draw / Pass actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left & Right End selector pills (explicit non-color-only end control + ghost click alternative)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "END:",
                    style = DominoTypography.badge.copy(color = DominoPalette.TextMuted),
                )
                EndSelectorChip(
                    label = if (leftPip != null) "◀ Left ($leftPip)" else "◀ Left",
                    selected = state.selectedEnd == BoardEndDto.LEFT,
                    enabled = state.canAct,
                    onClick = { onSelectEnd(BoardEndDto.LEFT) },
                )
                EndSelectorChip(
                    label = if (rightPip != null) "Right ($rightPip) ▶" else "Right ▶",
                    selected = state.selectedEnd == BoardEndDto.RIGHT,
                    enabled = state.canAct,
                    onClick = { onSelectEnd(BoardEndDto.RIGHT) },
                )
            }

            // Primary Action Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val selectedLabel = state.selectedTile?.let { "${it.lowPip}|${it.highPip}" }
                GameButton(
                    text = if (selectedLabel != null) "Place [$selectedLabel]" else "Place Tile",
                    onClick = onPlace,
                    enabled = state.canAct && state.selectedTile != null,
                    style = GameButtonStyle.EMERALD,
                    compact = true,
                    playClickSound = false,
                )
                GameButton(
                    text = if (match.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP) {
                        "Draw"
                    } else {
                        "Draw (${match.boneyardCount})"
                    },
                    onClick = onDraw,
                    enabled = state.canAct,
                    style = if (match.boneyardCount > 0) GameButtonStyle.GOLD else GameButtonStyle.WALNUT,
                    compact = true,
                    playClickSound = false,
                    leadingIcon = { tint -> DrawStackIcon(tint, size = 13.dp) },
                )
                GameButton(
                    text = "Pass",
                    onClick = onPass,
                    enabled = state.canAct,
                    style = GameButtonStyle.WALNUT,
                    compact = true,
                    playClickSound = false,
                    leadingIcon = { tint -> PassIcon(tint, size = 13.dp) },
                )
            }
        }
    }
}

@Composable
private fun EndSelectorChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                when {
                    selected -> Color(0x38F0C662)
                    hovered && enabled -> Color(0x1CF0C662)
                    else -> DominoPalette.WalnutInput
                },
            )
            .border(
                1.dp,
                when {
                    selected -> DominoPalette.GoldBright
                    hovered && enabled -> DominoPalette.GoldPrimary.copy(alpha = 0.6f)
                    else -> DominoPalette.WalnutBorder
                },
                shape,
            )
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            CheckIcon(DominoPalette.GoldBright, size = 11.dp)
        }
        BasicText(
            text = label,
            style = DominoTypography.buttonSmall.copy(
                color = if (selected) DominoPalette.GoldHighlight else DominoPalette.TextSecondary,
            ),
        )
    }
}

@Composable
private fun MatchResultOverlay(
    match: MatchServerMessage.MatchState,
    onLeaveMatch: () -> Unit,
    onInspectBoard: () -> Unit,
) {
    val result = match.result
    val myOutcome = result?.outcomes?.get(match.seatNumber)
    val (eyebrow, accentColor, tone) = when (myOutcome) {
        ParticipantOutcomeDto.WIN -> Triple("VICTORY", DominoPalette.GoldBright, BadgeTone.GOLD)
        ParticipantOutcomeDto.LOSS -> Triple("MATCH COMPLETE", DominoPalette.CrimsonBright, BadgeTone.CRIMSON)
        ParticipantOutcomeDto.DRAW, null -> Triple("DRAW", DominoPalette.SapphireBright, BadgeTone.SAPPHIRE)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80A0604))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GamePanel(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            accentBorder = accentColor,
            padding = PaddingValues(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Trophy / Crest Emblem
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.35f), DominoPalette.WalnutDeep),
                            ),
                        )
                        .border(2.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    TrophyIcon(accentColor, size = 32.dp)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    StatusBadge(text = eyebrow, tone = tone)
                    BasicText(
                        text = resultText(match).ifBlank { "Match Finished" },
                        style = DominoTypography.titleLarge.copy(
                            color = DominoPalette.TextPrimary,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    if (result != null) {
                        BasicText(
                            text = if (result.endReason == EndReasonDto.EMPTY_HAND) {
                                "Ended by empty hand"
                            } else {
                                "Ended by blocked board (lowest remaining pip total wins)"
                            },
                            style = DominoTypography.bodySmall.copy(textAlign = TextAlign.Center),
                        )
                    }
                }

                WoodDivider()

                // Seat-by-seat outcome & remaining pip breakdown
                if (result != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        match.seats.sortedBy { it.seatNumber }.forEach { seat ->
                            val outcome = result.outcomes[seat.seatNumber]
                            val pips = result.remainingPips[seat.seatNumber]
                            val isMe = seat.seatNumber == match.seatNumber
                            val seatName = seat.username.takeIf { it.isNotBlank() && it != seat.participantId }
                                ?: "Seat ${seat.seatNumber}"
                            val rowShape = RoundedCornerShape(9.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(
                                        if (outcome == ParticipantOutcomeDto.WIN) Color(0x28D49D3B) else DominoPalette.WalnutInput,
                                    )
                                    .border(
                                        1.dp,
                                        if (outcome == ParticipantOutcomeDto.WIN) DominoPalette.GoldPrimary else DominoPalette.WalnutBorderSoft,
                                        rowShape,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = buildString {
                                            append(seatName)
                                            if (isMe) append(" (You)")
                                        },
                                        style = DominoTypography.titleSmall,
                                    )
                                    seat.teamNumber?.let { team ->
                                        StatusBadge(
                                            text = "TEAM $team",
                                            tone = if (team == 1) BadgeTone.GOLD else BadgeTone.SAPPHIRE,
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (pips != null) {
                                        BasicText(
                                            text = "$pips pips",
                                            style = DominoTypography.mono.copy(color = DominoPalette.TextSecondary),
                                        )
                                    }
                                    if (outcome != null) {
                                        StatusBadge(
                                            text = outcome.name,
                                            tone = when (outcome) {
                                                ParticipantOutcomeDto.WIN -> BadgeTone.GOLD
                                                ParticipantOutcomeDto.DRAW -> BadgeTone.SAPPHIRE
                                                ParticipantOutcomeDto.LOSS -> BadgeTone.NEUTRAL
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GameButton(
                        text = "Inspect Board",
                        onClick = onInspectBoard,
                        style = GameButtonStyle.WALNUT,
                        modifier = Modifier.weight(1f),
                    )
                    GameButton(
                        text = "Leave Finished Match",
                        onClick = onLeaveMatch,
                        style = GameButtonStyle.GOLD,
                        modifier = Modifier.weight(1.3f),
                    )
                }
            }
        }
    }
}
