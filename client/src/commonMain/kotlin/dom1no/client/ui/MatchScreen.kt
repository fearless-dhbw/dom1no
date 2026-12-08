package dom1no.client.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dom1no.client.audio.LocalGameAudio
import dom1no.client.audio.SoundEffect
import dom1no.client.social.SocialApiClient
import dom1no.client.ui.components.BadgeTone
import dom1no.client.ui.components.CheckIcon
import dom1no.client.ui.components.ClockIcon
import dom1no.client.ui.components.CloseIcon
import dom1no.client.ui.components.CopyIcon
import dom1no.client.ui.components.CrownIcon
import dom1no.client.ui.components.DrawStackIcon
import dom1no.client.ui.components.GameButton
import dom1no.client.ui.components.GameButtonStyle
import dom1no.client.ui.components.GamePanel
import dom1no.client.ui.components.PassIcon
import dom1no.client.ui.components.PlayerMedallion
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
import dom1no.client.ui.domino.legalEndsForTile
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

private fun MatchParticipantDto.displayName(): String =
    username.takeIf { it.isNotBlank() && it != participantId } ?: "Player $seatNumber"

@Composable
fun MatchScreen(
    session: AuthSession,
    viewModel: MatchViewModel,
    socialApi: SocialApiClient? = null,
) {
    val state by viewModel.uiState.collectAsState()
    MatchScreenContent(
        session = session,
        state = state,
        socialApi = socialApi,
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
    socialApi: SocialApiClient? = null,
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
            socialApi = socialApi,
            onConnect = onConnect,
            onCreate = onCreate,
        )
    } else {
        ActiveDominoTableView(
            session = session,
            state = state,
            match = match,
            onReconnect = { onConnect(match.matchId) },
            onLeave = {
                onDisconnect()
                onLeaveMatch()
            },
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

private data class MoveAnimationState(
    val tileIndex: Int,
    val fromOpponent: Boolean,
)

@Composable
private fun ActiveDominoTableView(
    session: AuthSession,
    state: MatchUiState,
    match: MatchServerMessage.MatchState,
    onReconnect: () -> Unit,
    onLeave: () -> Unit,
    onSelectTile: (TileDto) -> Unit,
    onSelectEnd: (BoardEndDto) -> Unit,
    onPlace: () -> Unit,
    onDraw: () -> Unit,
    onPass: () -> Unit,
    onLeaveMatch: () -> Unit,
) {
    val audio = LocalGameAudio.current
    val density = LocalDensity.current
    var hideResultOverlay by remember(match.matchId, match.status) { mutableStateOf(false) }

    // Anchor index stays pinned to the root tile so LEFT placements never shift existing tiles!
    var anchorIndex by remember(match.matchId) { mutableStateOf(match.boardTiles.size / 2) }
    var prevBoard by remember(match.matchId) { mutableStateOf(match.boardTiles) }
    var prevActiveSeat by remember(match.matchId) { mutableStateOf(match.activeSeatNumber) }
    var prevHandCounts by remember(match.matchId) { mutableStateOf(match.handCounts) }
    var prevPasses by remember(match.matchId) { mutableStateOf(match.consecutivePasses) }

    // Smooth entry slide-in + warm fading golden glow for every newly placed tile (yours or opponents')
    var lastMoveAnim by remember(match.matchId) { mutableStateOf<MoveAnimationState?>(null) }
    val slideProgress = remember(match.matchId) { Animatable(1f) }
    val glowAlpha = remember(match.matchId) { Animatable(0f) }

    // Brief auto-fading seat action indicator ("Played", "Drew", "Passed") for opponents
    var seatActionPill by remember(match.matchId) { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(match.version, match.boardTiles, match.handCounts, match.consecutivePasses) {
        val oldBoard = prevBoard
        val newBoard = match.boardTiles
        val actorSeat = prevActiveSeat
        val isOpponentMove = actorSeat != match.seatNumber

        if (newBoard.size > oldBoard.size) {
            val delta = newBoard.size - oldBoard.size
            val prependedLeft = oldBoard.isNotEmpty() &&
                newBoard.subList(delta, newBoard.size) == oldBoard
            if (prependedLeft) {
                anchorIndex += delta
            }
            val newIndex = if (prependedLeft) 0 else newBoard.lastIndex
            lastMoveAnim = MoveAnimationState(tileIndex = newIndex, fromOpponent = isOpponentMove)
            if (isOpponentMove) {
                seatActionPill = actorSeat to "Played"
            }
            slideProgress.snapTo(0f)
            glowAlpha.snapTo(1f)
            launch {
                slideProgress.animateTo(1f, animationSpec = tween(340, easing = FastOutSlowInEasing))
            }
            launch {
                delay(450)
                glowAlpha.animateTo(0f, animationSpec = tween(950, easing = LinearEasing))
            }
        } else if (match.consecutivePasses > prevPasses && isOpponentMove) {
            seatActionPill = actorSeat to "Passed"
        } else if (isOpponentMove) {
            val idx = actorSeat - 1
            if (idx in match.handCounts.indices && idx in prevHandCounts.indices &&
                match.handCounts[idx] > prevHandCounts[idx]
            ) {
                seatActionPill = actorSeat to "Drew"
            }
        }

        prevBoard = newBoard
        prevActiveSeat = match.activeSeatNumber
        prevHandCounts = match.handCounts
        prevPasses = match.consecutivePasses
    }

    LaunchedEffect(seatActionPill) {
        if (seatActionPill != null) {
            delay(2200)
            seatActionPill = null
        }
    }

    // Playability cues (UX guidance only; server remains authoritative)
    val playableEndsByTile = remember(match.ownHand, match.boardTiles) {
        match.ownHand.associateWith { tile -> legalEndsForTile(tile, match.boardTiles) }
    }
    val hasAnyPlayable = remember(playableEndsByTile) {
        playableEndsByTile.values.any { it.isNotEmpty() }
    }
    val selectedTile = state.selectedTile?.takeIf { tile ->
        !state.canAct || playableEndsByTile[tile].orEmpty().isNotEmpty()
    }
    val selectedLegalEnds = remember(selectedTile, playableEndsByTile) {
        selectedTile?.let { playableEndsByTile[it].orEmpty() }.orEmpty()
    }

    // Drag-and-drop state shared between hand rack and board arena
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var draggedTile by remember { mutableStateOf<TileDto?>(null) }
    var dragPosInRoot by remember { mutableStateOf(Offset.Zero) }
    var boardDropHitTester by remember { mutableStateOf<(Offset, Set<BoardEndDto>) -> BoardEndDto?>({ _, _ -> null }) }
    val draggedLegalEnds = remember(draggedTile, playableEndsByTile) {
        draggedTile?.let { playableEndsByTile[it].orEmpty() }.orEmpty()
    }
    val dragHoverEnd = remember(draggedTile, dragPosInRoot, draggedLegalEnds, boardDropHitTester) {
        if (draggedTile != null && state.canAct) boardDropHitTester(dragPosInRoot, draggedLegalEnds) else null
    }

    val opponents = remember(match.seats, match.seatNumber) {
        val sorted = match.seats.sortedBy { it.seatNumber }
        val myIdx = sorted.indexOfFirst { it.seatNumber == match.seatNumber }.coerceAtLeast(0)
        (1 until sorted.size).map { offset -> sorted[(myIdx + offset) % sorted.size] }
    }
    val mySeat = remember(match.seats, match.seatNumber) {
        match.seats.firstOrNull { it.seatNumber == match.seatNumber }
    }
    val activePlayerName = remember(match.seats, match.activeSeatNumber) {
        match.seats.firstOrNull { it.seatNumber == match.activeSeatNumber }?.displayName()
            ?: "Player ${match.activeSeatNumber}"
    }

    // Only surface a banner when there is an actual failure, pending wait, or disconnection — never on normal play!
    val showNoticeBanner = !state.connected || state.action in setOf(
        ActionStatus.REJECTED,
        ActionStatus.UNCONFIRMED,
        ActionStatus.NOT_SENT,
        ActionStatus.PENDING,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Slim Table Header Bar (mode, copy invite code, leave)
            TableHeaderStrip(
                match = match,
                connected = state.connected,
                onLeave = onLeave,
                showResultButton = match.status == MatchStatusDto.FINISHED && hideResultOverlay,
                onShowResult = { hideResultOverlay = false },
            )

            // 2. Opponent Seat HUD Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                opponents.forEach { seat ->
                    val count = match.handCounts.getOrElse(seat.seatNumber - 1) { 0 }
                    val isActive = match.status == MatchStatusDto.ACTIVE && seat.seatNumber == match.activeSeatNumber
                    val isPartner = mySeat?.teamNumber != null && seat.teamNumber == mySeat.teamNumber
                    val recentAction = seatActionPill?.takeIf { it.first == seat.seatNumber }?.second
                    val cardModifier = if (opponents.size == 1) {
                        Modifier.widthIn(min = 320.dp, max = 420.dp)
                    } else {
                        Modifier.weight(1f)
                    }
                    OpponentSeatCard(
                        seat = seat,
                        tileCount = count,
                        isActive = isActive,
                        isPartner = isPartner,
                        recentAction = recentAction,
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
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF4C3120), Color(0xFF2B1B11), Color(0xFF1A0F09)),
                        ),
                    )
                    .border(1.5.dp, DominoPalette.GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .padding(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, DominoPalette.FeltPinstripe.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                ) {
                    // Radial-lit emerald felt with gold tournament pinstripe
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    DominoPalette.FeltLamp,
                                    DominoPalette.FeltCenter,
                                    DominoPalette.FeltMid,
                                    DominoPalette.FeltEdge,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.48f),
                                radius = maxOf(size.width, size.height) * 0.68f,
                            ),
                        )
                        val inset = 10.dp.toPx()
                        drawRoundRect(
                            color = DominoPalette.GoldPrimary.copy(alpha = 0.16f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = 1.2f),
                        )
                        val rivetInset = 18.dp.toPx()
                        val rivetR = 2.4.dp.toPx()
                        listOf(
                            Offset(rivetInset, rivetInset),
                            Offset(size.width - rivetInset, rivetInset),
                            Offset(rivetInset, size.height - rivetInset),
                            Offset(size.width - rivetInset, size.height - rivetInset),
                        ).forEach { pt ->
                            drawCircle(DominoPalette.GoldPrimary.copy(alpha = 0.30f), radius = rivetR, center = pt)
                        }
                        val r = minOf(size.width, size.height) * 0.28f
                        drawCircle(
                            color = Color(0x12F0C662),
                            radius = r,
                            center = Offset(size.width / 2f, size.height / 2f),
                            style = Stroke(width = 1.5f),
                        )
                    }

                    // Spatially Stable S-Curve Domino Board Arena
                    DominoBoardArena(
                        match = match,
                        anchorIndex = anchorIndex,
                        canAct = state.canAct,
                        activeTile = draggedTile ?: selectedTile,
                        legalEnds = if (draggedTile != null) draggedLegalEnds else selectedLegalEnds,
                        selectedEnd = state.selectedEnd,
                        externalHoverEnd = dragHoverEnd,
                        lastMoveAnim = lastMoveAnim,
                        slideProgress = slideProgress.value,
                        glowAlpha = glowAlpha.value,
                        onRegisterHitTester = { boardDropHitTester = it },
                        onGhostEndClick = { end ->
                            val tile = selectedTile ?: return@DominoBoardArena
                            if (end in playableEndsByTile[tile].orEmpty()) {
                                onSelectEnd(end)
                                onPlace()
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = 16.dp,
                                bottom = if (showNoticeBanner) 50.dp else 16.dp,
                                start = 16.dp,
                                end = 16.dp,
                            ),
                    )

                    // Top-left Boneyard Stack HUD (only in modes that have a boneyard)
                    if (match.configuration != MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP) {
                        BoneyardHudPill(
                            boneyardCount = match.boneyardCount,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    }

                    // Top-right Passes counter (only shown when > 0, i.e., when a block is building)
                    if (match.consecutivePasses > 0) {
                        StatusBadge(
                            text = if (match.consecutivePasses == 1) "1 PASS" else "${match.consecutivePasses} PASSES",
                            tone = BadgeTone.AMBER,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                        )
                    }

                    // Error / Offline / Unconfirmed notice banner — completely absent during normal play!
                    if (showNoticeBanner) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            TableNoticeBanner(
                                action = state.action,
                                feedback = state.feedback,
                                connected = state.connected,
                                hasSnapshot = true,
                                connecting = state.connecting,
                                onReconnect = if (!state.connected) onReconnect else null,
                            )
                        }
                    }
                }
            }

            // 4. Bottom Carved Mahogany Player Hand Rack & Clean Action Bar
            PlayerHandDock(
                session = session,
                state = state,
                match = match,
                mySeat = mySeat,
                activePlayerName = activePlayerName,
                playableEndsByTile = playableEndsByTile,
                hasAnyPlayable = hasAnyPlayable,
                selectedTile = selectedTile,
                selectedLegalEnds = selectedLegalEnds,
                draggedTile = draggedTile,
                onSelectTile = { tile ->
                    audio.play(SoundEffect.TILE_SELECT)
                    onSelectTile(tile)
                    val ends = playableEndsByTile[tile].orEmpty()
                    if (ends.size == 1) {
                        onSelectEnd(ends.first())
                    } else if (ends.isNotEmpty() && state.selectedEnd !in ends) {
                        onSelectEnd(ends.first())
                    }
                },
                onDragStart = { tile, pos ->
                    audio.play(SoundEffect.TILE_SELECT)
                    onSelectTile(tile)
                    draggedTile = tile
                    dragPosInRoot = pos
                },
                onDrag = { delta ->
                    dragPosInRoot += delta
                },
                onDragEnd = {
                    val tile = draggedTile
                    val dropEnd = dragHoverEnd
                    draggedTile = null
                    if (tile != null && dropEnd != null && state.canAct) {
                        onSelectTile(tile)
                        onSelectEnd(dropEnd)
                        onPlace()
                    }
                },
                onDragCancel = {
                    draggedTile = null
                },
                onSelectEnd = { end ->
                    audio.play(SoundEffect.TILE_SELECT)
                    onSelectEnd(end)
                },
                onPlace = {
                    if (selectedTile != null && selectedLegalEnds.isNotEmpty()) {
                        if (state.selectedEnd !in selectedLegalEnds) {
                            onSelectEnd(selectedLegalEnds.first())
                        }
                        onPlace()
                    }
                },
                onDraw = onDraw,
                onPass = onPass,
            )
        }

        // Floating dragged 3D domino following pointer smoothly
        val activeDrag = draggedTile
        if (activeDrag != null) {
            val tileW = with(density) { 46.dp.toPx() }
            val tileH = with(density) { 84.dp.toPx() }
            val localPos = dragPosInRoot - rootOrigin
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDominoTile(
                    topLeft = Offset(localPos.x - tileW / 2f, localPos.y - tileH / 2f),
                    tileSize = Size(tileW, tileH),
                    firstPip = activeDrag.lowPip,
                    secondPip = activeDrag.highPip,
                    horizontal = false,
                    selected = true,
                    elevatedShadow = true,
                )
            }
        }

        // 5. Celebratory Finished Match Result Overlay
        if (match.status == MatchStatusDto.FINISHED && !hideResultOverlay) {
            MatchResultOverlay(
                match = match,
                onLeaveMatch = onLeaveMatch,
                onViewBoard = { hideResultOverlay = true },
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun TableHeaderStrip(
    match: MatchServerMessage.MatchState,
    connected: Boolean,
    onLeave: () -> Unit,
    showResultButton: Boolean,
    onShowResult: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val audio = LocalGameAudio.current
    var copied by remember(match.matchId) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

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
        ) {
            StatusBadge(
                text = when (match.configuration) {
                    MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> "2P DRAW"
                    MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> "3P DRAW"
                    MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> "2v2 BLOCK"
                },
                tone = BadgeTone.GOLD,
                icon = { tint -> TableIcon(tint, size = 11.dp) },
            )
            // Compact invite-code copy button (no raw UUID wall!)
            GameButton(
                text = if (copied) "Code Copied" else "Copy Table Code",
                onClick = {
                    clipboard.setText(AnnotatedString(match.matchId))
                    audio.play(SoundEffect.UI_CLICK)
                    copied = true
                },
                style = if (copied) GameButtonStyle.EMERALD else GameButtonStyle.GHOST,
                compact = true,
                playClickSound = false,
                leadingIcon = { tint ->
                    if (copied) CheckIcon(tint, size = 11.dp) else CopyIcon(tint, size = 11.dp)
                },
            )
            if (!connected) {
                StatusBadge(
                    text = "OFFLINE",
                    tone = BadgeTone.AMBER,
                    icon = { tint -> WarningIcon(tint, size = 10.dp) },
                )
            }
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
            GameButton(
                text = "Leave",
                onClick = onLeave,
                style = GameButtonStyle.WALNUT,
                compact = true,
            )
        }
    }
}

@Composable
private fun OpponentSeatCard(
    seat: MatchParticipantDto,
    tileCount: Int,
    isActive: Boolean,
    isPartner: Boolean,
    recentAction: String?,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        if (isActive) DominoPalette.GoldBright else DominoPalette.WalnutBorder,
    )
    val shape = RoundedCornerShape(11.dp)
    val name = seat.displayName()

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
                label = name,
                active = isActive,
                accent = if (seat.teamNumber == 2) DominoPalette.SapphireBright else DominoPalette.GoldPrimary,
                size = 30.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = name,
                        style = DominoTypography.titleSmall.copy(
                            color = if (isActive) DominoPalette.GoldHighlight else DominoPalette.TextPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isPartner) {
                        StatusBadge(text = "PARTNER", tone = BadgeTone.EMERALD)
                    } else if (seat.teamNumber != null) {
                        StatusBadge(
                            text = "TEAM ${seat.teamNumber}",
                            tone = if (seat.teamNumber == 1) BadgeTone.GOLD else BadgeTone.SAPPHIRE,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isActive) {
                        StatusBadge(
                            text = "PLAYING",
                            tone = BadgeTone.GOLD,
                            icon = { tint -> CrownIcon(tint, size = 10.dp) },
                        )
                    }
                    if (recentAction != null) {
                        StatusBadge(
                            text = recentAction.uppercase(),
                            tone = BadgeTone.EMERALD,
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
    modifier: Modifier = Modifier,
) {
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
            BasicText("BONEYARD", style = DominoTypography.badge.copy(color = DominoPalette.GoldPrimary))
            BasicText(
                text = if (boneyardCount == 1) "1 tile" else "$boneyardCount tiles",
                style = DominoTypography.titleSmall.copy(color = DominoPalette.TextPrimary),
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DominoBoardArena(
    match: MatchServerMessage.MatchState,
    anchorIndex: Int,
    canAct: Boolean,
    activeTile: TileDto?,
    legalEnds: Set<BoardEndDto>,
    selectedEnd: BoardEndDto,
    externalHoverEnd: BoardEndDto?,
    lastMoveAnim: MoveAnimationState?,
    slideProgress: Float,
    glowAlpha: Float,
    onRegisterHitTester: ((Offset, Set<BoardEndDto>) -> BoardEndDto?) -> Unit,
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

    var pointerHoverEnd by remember { mutableStateOf<BoardEndDto?>(null) }
    var arenaOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val effectiveHoverEnd = externalHoverEnd ?: pointerHoverEnd
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier.onGloballyPositioned { arenaOriginInRoot = it.positionInRoot() },
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val maxRowUnits = remember(widthPx, heightPx) {
            ((widthPx / heightPx) * 4.9f).coerceIn(9.0f, 13.5f)
        }
        val layout = remember(match.boardTiles, maxRowUnits, anchorIndex) {
            computeBoardLayout(
                boardTiles = match.boardTiles,
                maxRowUnits = maxRowUnits,
                anchorIndex = anchorIndex,
            )
        }

        // Lazy-follow smooth camera: tiles stay rock-solid motionless on the felt until the chain
        // actually nears the viewport margin, then smoothly eases to keep everything comfortably visible.
        val maxUnitPx = with(density) { 32.dp.toPx() }
        val minUnitPx = with(density) { 12.dp.toPx() }
        val fitUnitPx = minOf(
            maxUnitPx,
            widthPx / layout.boundsWidth,
            heightPx / layout.boundsHeight,
        ).coerceAtLeast(minUnitPx)

        var camUnitTarget by remember(match.matchId) { mutableStateOf(fitUnitPx) }
        var camOriginXTarget by remember(match.matchId) { mutableStateOf(widthPx / 2f) }
        var camOriginYTarget by remember(match.matchId) { mutableStateOf(heightPx / 2f) }

        LaunchedEffect(layout, widthPx, heightPx) {
            // Only shrink zoom when needed; never jitter zoom upward mid-game
            val nextUnit = minOf(camUnitTarget, fitUnitPx).coerceAtLeast(minUnitPx)
                .let { if (match.boardTiles.size <= 1) fitUnitPx else it }
            camUnitTarget = nextUnit

            val margin = 12f
            val screenMinX = camOriginXTarget + layout.minX * nextUnit
            val screenMaxX = camOriginXTarget + layout.maxX * nextUnit
            val screenMinY = camOriginYTarget + layout.minY * nextUnit
            val screenMaxY = camOriginYTarget + layout.maxY * nextUnit

            if (screenMinX < margin || screenMaxX > widthPx - margin) {
                camOriginXTarget = (widthPx - layout.boundsWidth * nextUnit) / 2f - layout.minX * nextUnit
            }
            if (screenMinY < margin || screenMaxY > heightPx - margin) {
                camOriginYTarget = (heightPx - layout.boundsHeight * nextUnit) / 2f - layout.minY * nextUnit
            }
        }

        val unitPx by animateFloatAsState(camUnitTarget, animationSpec = tween(280, easing = FastOutSlowInEasing))
        val originX by animateFloatAsState(camOriginXTarget, animationSpec = tween(280, easing = FastOutSlowInEasing))
        val originY by animateFloatAsState(camOriginYTarget, animationSpec = tween(280, easing = FastOutSlowInEasing))

        fun ghostRect(slot: GhostSlotPlacement): Pair<Offset, Size> {
            val tl = Offset(originX + slot.left * unitPx, originY + slot.top * unitPx)
            val sz = Size(slot.width * unitPx, slot.height * unitPx)
            return tl to sz
        }

        fun hitTestLocal(pos: Offset, allowedEnds: Set<BoardEndDto>): BoardEndDto? {
            if (!canAct || allowedEnds.isEmpty()) return null
            val pad = 16f
            if (BoardEndDto.LEFT in allowedEnds) {
                val (lTl, lSz) = ghostRect(layout.leftGhost)
                if (pos.x in (lTl.x - pad)..(lTl.x + lSz.width + pad) &&
                    pos.y in (lTl.y - pad)..(lTl.y + lSz.height + pad)
                ) return BoardEndDto.LEFT
            }
            if (BoardEndDto.RIGHT in allowedEnds) {
                val (rTl, rSz) = ghostRect(layout.rightGhost)
                if (pos.x in (rTl.x - pad)..(rTl.x + rSz.width + pad) &&
                    pos.y in (rTl.y - pad)..(rTl.y + rSz.height + pad)
                ) return BoardEndDto.RIGHT
            }
            return null
        }

        // Expose root-coordinate hit tester for drag-and-drop from the hand rack
        LaunchedEffect(arenaOriginInRoot, unitPx, originX, originY, layout, canAct) {
            onRegisterHitTester { rootPos, allowed ->
                hitTestLocal(rootPos - arenaOriginInRoot, allowed)
            }
        }

        val showLeftGhost = canAct && activeTile != null && BoardEndDto.LEFT in legalEnds
        val showRightGhost = canAct && activeTile != null && BoardEndDto.RIGHT in legalEnds

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerHoverIcon(if (effectiveHoverEnd != null && canAct) PointerIcon.Hand else PointerIcon.Default)
                .onPointerEvent(PointerEventType.Move) { event ->
                    val pos = event.changes.firstOrNull()?.position
                    pointerHoverEnd = if (pos != null) hitTestLocal(pos, legalEnds) else null
                }
                .onPointerEvent(PointerEventType.Exit) {
                    pointerHoverEnd = null
                }
                .onPointerEvent(PointerEventType.Press) { event ->
                    val pos = event.changes.firstOrNull()?.position
                    val hit = if (pos != null) hitTestLocal(pos, legalEnds) else null
                    if (hit != null) {
                        onGhostEndClick(hit)
                    }
                },
        ) {
            // Draw ONLY legal ghost drop slots for the currently selected / dragged tile!
            if (showLeftGhost) {
                val (leftTl, leftSz) = ghostRect(layout.leftGhost)
                drawGhostDominoSlot(
                    topLeft = leftTl,
                    slotSize = leftSz,
                    horizontal = layout.leftGhost.horizontal,
                    selectedEnd = selectedEnd == BoardEndDto.LEFT || legalEnds.size == 1,
                    hovered = effectiveHoverEnd == BoardEndDto.LEFT,
                    pulseAlpha = pulse,
                    previewTile = activeTile,
                    openPip = layout.leftGhost.openPip,
                    attachOnFirstHalf = layout.leftGhost.attachOnFirstHalf,
                )
            }
            if (showRightGhost) {
                val (rightTl, rightSz) = ghostRect(layout.rightGhost)
                drawGhostDominoSlot(
                    topLeft = rightTl,
                    slotSize = rightSz,
                    horizontal = layout.rightGhost.horizontal,
                    selectedEnd = selectedEnd == BoardEndDto.RIGHT || legalEnds.size == 1,
                    hovered = effectiveHoverEnd == BoardEndDto.RIGHT,
                    pulseAlpha = pulse,
                    previewTile = activeTile,
                    openPip = layout.rightGhost.openPip,
                    attachOnFirstHalf = layout.rightGhost.attachOnFirstHalf,
                )
            }

            // Draw placed tiles; smoothly animate the newest tile flying in from the acting player's side!
            for (placed in layout.tiles) {
                val restTl = Offset(originX + placed.left * unitPx, originY + placed.top * unitPx)
                val sz = Size(placed.width * unitPx, placed.height * unitPx)
                val isNewest = lastMoveAnim?.tileIndex == placed.index
                val drawTl = if (isNewest && slideProgress < 1f) {
                    val startOffsetY = if (lastMoveAnim.fromOpponent) -110f else 110f
                    Offset(restTl.x, restTl.y + startOffsetY * (1f - slideProgress))
                } else {
                    restTl
                }
                drawDominoTile(
                    topLeft = drawTl,
                    tileSize = sz,
                    firstPip = placed.firstPip,
                    secondPip = placed.secondPip,
                    horizontal = placed.horizontal,
                    highlightAlpha = if (isNewest) glowAlpha else 0f,
                    elevatedShadow = isNewest && slideProgress < 0.92f,
                )
            }
        }
    }
}

/**
 * Notice banner rendered ONLY when an error, rejection, pending wait, or connection loss occurs.
 * Never shown during ordinary confirmed play.
 */
@Composable
internal fun TableNoticeBanner(
    action: ActionStatus,
    feedback: String,
    connected: Boolean,
    hasSnapshot: Boolean,
    connecting: Boolean,
    onReconnect: (() -> Unit)? = null,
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

    val cleanMessage = remember(action, feedback, connected, hasSnapshot) {
        when {
            action == ActionStatus.REJECTED -> feedback
                .removePrefix("Rejected:")
                .trim()
                .replace("Hand and turn unchanged.", "")
                .trim()
            action == ActionStatus.UNCONFIRMED && connected ->
                "Reconnected — check the table to see if your last move went through."
            action == ActionStatus.UNCONFIRMED ->
                "Connection lost — your last move may not have gone through. Reconnect to sync."
            action == ActionStatus.NOT_SENT ->
                feedback.ifBlank { "Not connected — move was not sent." }
            action == ActionStatus.PENDING ->
                "Sending move…"
            hasSnapshot && !connected ->
                "Disconnected — table may be out of date."
            else -> feedback
        }
    }

    val (badgeLabel, tone, bg, border, textColor) = when {
        action == ActionStatus.REJECTED -> NoticeStyle(
            "REJECTED",
            BadgeTone.CRIMSON,
            DominoPalette.CrimsonBg.copy(alpha = 0.95f),
            DominoPalette.CrimsonBright,
            DominoPalette.CrimsonText,
        )
        action == ActionStatus.UNCONFIRMED || (hasSnapshot && !connected) -> NoticeStyle(
            if (action == ActionStatus.UNCONFIRMED) "UNCONFIRMED" else "OFFLINE",
            BadgeTone.AMBER,
            DominoPalette.AmberBg.copy(alpha = 0.95f),
            DominoPalette.AmberBorder,
            DominoPalette.AmberText,
        )
        action == ActionStatus.NOT_SENT -> NoticeStyle(
            "NOT SENT",
            BadgeTone.SAPPHIRE,
            DominoPalette.SapphireBg.copy(alpha = 0.95f),
            DominoPalette.SapphireBorder,
            DominoPalette.SapphireText,
        )
        action == ActionStatus.PENDING || connecting -> NoticeStyle(
            "PENDING",
            BadgeTone.AMBER,
            Color(0xEA32220B),
            DominoPalette.GoldPrimary,
            DominoPalette.GoldHighlight,
        )
        else -> NoticeStyle(
            "NOTICE",
            BadgeTone.NEUTRAL,
            Color(0xE01B120C),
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
                    ActionStatus.PENDING -> ClockIcon(tint, size = 10.dp)
                    else -> WarningIcon(tint, size = 10.dp)
                }
            },
        )
        BasicText(
            text = cleanMessage,
            style = DominoTypography.bodySmall.copy(color = textColor),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onReconnect != null && !connected) {
            GameButton(
                text = if (connecting) "Syncing…" else "Reconnect",
                onClick = onReconnect,
                enabled = !connecting,
                style = GameButtonStyle.GOLD,
                compact = true,
                leadingIcon = { tint -> RefreshIcon(tint, size = 11.dp) },
            )
        }
    }
}

private data class NoticeStyle(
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
    activePlayerName: String,
    playableEndsByTile: Map<TileDto, Set<BoardEndDto>>,
    hasAnyPlayable: Boolean,
    selectedTile: TileDto?,
    selectedLegalEnds: Set<BoardEndDto>,
    draggedTile: TileDto?,
    onSelectTile: (TileDto) -> Unit,
    onDragStart: (TileDto, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onSelectEnd: (BoardEndDto) -> Unit,
    onPlace: () -> Unit,
    onDraw: () -> Unit,
    onPass: () -> Unit,
) {
    val isMyTurn = match.status == MatchStatusDto.ACTIVE && match.activeSeatNumber == match.seatNumber
    val borderColor by animateColorAsState(
        if (isMyTurn) DominoPalette.GoldBright else DominoPalette.WalnutBorder,
    )
    val hasBoneyardMode = match.configuration != MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP
    val canDraw = state.canAct && hasBoneyardMode && !hasAnyPlayable && match.boneyardCount > 0
    val canPass = state.canAct && !hasAnyPlayable && (!hasBoneyardMode || match.boneyardCount == 0)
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
        // Top row: Your Seat Card + Interactive Drag/Click Ivory Hand Rack
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 144.dp, max = 176.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DominoPalette.WalnutInput)
                    .border(
                        1.dp,
                        if (isMyTurn) DominoPalette.GoldPrimary else DominoPalette.WalnutBorderSoft,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                            text = session.player.username,
                            style = DominoTypography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        mySeat?.teamNumber?.let { team ->
                            BasicText(
                                text = "Team $team",
                                style = DominoTypography.bodySmall,
                            )
                        }
                    }
                }
                StatusBadge(
                    text = when {
                        match.status == MatchStatusDto.FINISHED -> "MATCH OVER"
                        isMyTurn -> "YOUR TURN"
                        else -> "${activePlayerName.uppercase()}'S TURN"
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
            }

            // Carved wooden tile rack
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
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                if (match.ownHand.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("Hand empty", style = DominoTypography.bodySmall)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 18.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        match.ownHand.forEach { tile ->
                            val isPlayable = playableEndsByTile[tile].orEmpty().isNotEmpty()
                            DominoHandTile(
                                tile = tile,
                                selected = selectedTile == tile,
                                isMyTurn = state.canAct,
                                playable = isPlayable,
                                beingDragged = draggedTile == tile,
                                onClick = { onSelectTile(tile) },
                                onDragStart = { pos -> onDragStart(tile, pos) },
                                onDrag = onDrag,
                                onDragEnd = onDragEnd,
                                onDragCancel = onDragCancel,
                                tileWidth = 42.dp,
                                tileHeight = 78.dp,
                            )
                        }
                    }
                }
            }
        }

        // Bottom action strip: clean contextual hint + Place / Draw / Pass (zero redundant open-end clutter!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left side: only show End picker when the selected tile can go on BOTH ends
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.canAct && selectedLegalEnds.size == 2) {
                    val leftPip = match.boardTiles.firstOrNull()?.leftPip
                    val rightPip = match.boardTiles.lastOrNull()?.rightPip
                    val samePip = leftPip != null && leftPip == rightPip
                    EndChoicePill(
                        label = when {
                            samePip -> "Left ($leftPip)"
                            leftPip != null -> "Play on $leftPip"
                            else -> "End A"
                        },
                        selected = state.selectedEnd == BoardEndDto.LEFT,
                        onClick = { onSelectEnd(BoardEndDto.LEFT) },
                    )
                    EndChoicePill(
                        label = when {
                            samePip -> "Right ($rightPip)"
                            rightPip != null -> "Play on $rightPip"
                            else -> "End B"
                        },
                        selected = state.selectedEnd == BoardEndDto.RIGHT,
                        onClick = { onSelectEnd(BoardEndDto.RIGHT) },
                    )
                } else if (state.canAct && !hasAnyPlayable) {
                    BasicText(
                        text = if (canDraw) "No matching tile — draw from the boneyard." else "No matching tile — pass your turn.",
                        style = DominoTypography.bodySmall.copy(color = DominoPalette.AmberText),
                    )
                }
            }

            // Right side: crisp focused actions (no [5|2] bracket notation; no Draw in block mode!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GameButton(
                    text = "Place",
                    onClick = onPlace,
                    enabled = state.canAct && selectedTile != null && selectedLegalEnds.isNotEmpty(),
                    style = GameButtonStyle.EMERALD,
                    compact = true,
                    playClickSound = false,
                )
                if (hasBoneyardMode) {
                    GameButton(
                        text = "Draw",
                        onClick = onDraw,
                        enabled = canDraw,
                        style = GameButtonStyle.GOLD,
                        compact = true,
                        playClickSound = false,
                        leadingIcon = { tint -> DrawStackIcon(tint, size = 13.dp) },
                    )
                }
                GameButton(
                    text = "Pass",
                    onClick = onPass,
                    enabled = canPass,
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
private fun EndChoicePill(
    label: String,
    selected: Boolean,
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
                    hovered -> Color(0x1CF0C662)
                    else -> DominoPalette.WalnutInput
                },
            )
            .border(
                1.dp,
                when {
                    selected -> DominoPalette.GoldBright
                    hovered -> DominoPalette.GoldPrimary.copy(alpha = 0.6f)
                    else -> DominoPalette.WalnutBorder
                },
                shape,
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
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
    onViewBoard: () -> Unit,
) {
    val result = match.result
    val myOutcome = result?.outcomes?.get(match.seatNumber)
    val (eyebrow, accentColor, tone) = when (myOutcome) {
        ParticipantOutcomeDto.WIN -> Triple("VICTORY", DominoPalette.GoldBright, BadgeTone.GOLD)
        ParticipantOutcomeDto.LOSS -> Triple("DEFEAT", DominoPalette.CrimsonBright, BadgeTone.CRIMSON)
        ParticipantOutcomeDto.DRAW, null -> Triple("DRAW", DominoPalette.SapphireBright, BadgeTone.SAPPHIRE)
    }

    val headline = remember(match) {
        if (result == null) "Match Finished"
        else {
            val winners = result.outcomes.filterValues { it == ParticipantOutcomeDto.WIN }.keys
            val drawn = result.outcomes.filterValues { it == ParticipantOutcomeDto.DRAW }.keys
            when {
                drawn.isNotEmpty() -> "Draw"
                match.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> {
                    val team = match.seats.firstOrNull { it.seatNumber in winners }?.teamNumber
                    "Team $team Wins"
                }
                else -> {
                    val winnerNames = match.seats
                        .filter { it.seatNumber in winners }
                        .joinToString(" & ") { it.displayName() }
                    if (winnerNames.isNotBlank()) "$winnerNames Wins" else "Winner"
                }
            }
        }
    }

    val subtitle = remember(match) {
        if (result == null) ""
        else if (result.endReason == EndReasonDto.EMPTY_HAND) {
            val winners = result.outcomes.filterValues { it == ParticipantOutcomeDto.WIN }.keys
            val winnerName = match.seats.firstOrNull { it.seatNumber in winners }?.displayName()
            if (winnerName != null) "$winnerName played their last tile" else "Empty hand"
        } else {
            if (match.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP) {
                val sums = match.seats.groupBy { it.teamNumber }.entries
                    .sortedBy { it.key }
                    .joinToString(" vs ") { (team, seats) ->
                        "Team $team: ${seats.sumOf { result.remainingPips[it.seatNumber] ?: 0 }} pips"
                    }
                "Blocked game · $sums"
            } else {
                "Blocked game · lowest pips wins"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80A0604))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GamePanel(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            accentBorder = accentColor,
            padding = PaddingValues(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.35f), DominoPalette.WalnutDeep),
                            ),
                        )
                        .border(2.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    TrophyIcon(accentColor, size = 30.dp)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    StatusBadge(text = eyebrow, tone = tone)
                    BasicText(
                        text = headline,
                        style = DominoTypography.titleLarge.copy(
                            color = DominoPalette.TextPrimary,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    if (subtitle.isNotBlank()) {
                        BasicText(
                            text = subtitle,
                            style = DominoTypography.bodySmall.copy(textAlign = TextAlign.Center),
                        )
                    }
                }

                WoodDivider()

                if (result != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        match.seats.sortedBy { it.seatNumber }.forEach { seat ->
                            val outcome = result.outcomes[seat.seatNumber]
                            val pips = result.remainingPips[seat.seatNumber]
                            val isMe = seat.seatNumber == match.seatNumber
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
                                        text = if (isMe) "${seat.displayName()} (You)" else seat.displayName(),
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
                        text = "View Board",
                        onClick = onViewBoard,
                        style = GameButtonStyle.WALNUT,
                        modifier = Modifier.weight(1f),
                    )
                    GameButton(
                        text = "Back to Lobby",
                        onClick = onLeaveMatch,
                        style = GameButtonStyle.GOLD,
                        modifier = Modifier.weight(1.25f),
                    )
                }
            }
        }
    }
}
