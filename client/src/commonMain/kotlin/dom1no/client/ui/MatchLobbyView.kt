package dom1no.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dom1no.client.audio.LocalGameAudio
import dom1no.client.audio.SoundEffect
import dom1no.client.social.SocialApiClient
import dom1no.client.ui.components.BadgeTone
import dom1no.client.ui.components.CloseIcon
import dom1no.client.ui.components.GameButton
import dom1no.client.ui.components.GameButtonStyle
import dom1no.client.ui.components.GameChoiceCard
import dom1no.client.ui.components.GamePanel
import dom1no.client.ui.components.GameProgressShimmer
import dom1no.client.ui.components.GameTextField
import dom1no.client.ui.components.PlayerMedallion
import dom1no.client.ui.components.PlugIcon
import dom1no.client.ui.components.RefreshIcon
import dom1no.client.ui.components.SearchIcon
import dom1no.client.ui.components.StatusBadge
import dom1no.client.ui.components.TableIcon
import dom1no.client.ui.theme.DominoPalette
import dom1no.client.ui.theme.DominoTypography
import dom1no.client.viewmodel.ActionStatus
import dom1no.client.viewmodel.MatchUiState
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.MatchConfigurationDto
import dom1no.shared.social.PlayerSummary
import kotlinx.coroutines.launch

@Composable
internal fun MatchLobbyView(
    session: AuthSession,
    state: MatchUiState,
    socialApi: SocialApiClient?,
    onConnect: (String) -> Unit,
    onCreate: (MatchConfigurationDto, String) -> Unit,
) {
    var matchCode by remember { mutableStateOf(state.matchId) }
    var configuration by remember { mutableStateOf(MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL) }
    var seatedOpponents by remember { mutableStateOf<List<PlayerSummary>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlayerSummary>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchNote by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val audio = LocalGameAudio.current
    val requiredSeats = when (configuration) {
        MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> 2
        MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> 3
        MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> 4
    }
    val maxOpponents = requiredSeats - 1
    val activeOpponents = seatedOpponents.take(maxOpponents)
    val seatsFilled = 1 + activeOpponents.size

    fun runSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchResults = emptyList()
            searchNote = null
            return
        }
        val api = socialApi ?: return
        scope.launch {
            searching = true
            searchNote = null
            runCatching { api.searchPlayers(q).players }
                .onSuccess { found ->
                    val seatedIds = (activeOpponents.map { it.playerId } + session.player.playerId).toSet()
                    val filtered = found.filter { it.playerId !in seatedIds }
                    searchResults = filtered
                    searchNote = if (filtered.isEmpty()) "No player found for \"$q\"." else null
                }
                .onFailure {
                    searchResults = emptyList()
                    searchNote = "Could not search players right now."
                }
            searching = false
        }
    }

    val showStatusBanner = state.action in setOf(
        ActionStatus.REJECTED,
        ActionStatus.NOT_SENT,
        ActionStatus.UNCONFIRMED,
    ) || state.connecting || state.creating || (
        state.feedback.isNotBlank() &&
            !state.feedback.startsWith("Create a preconfigured") &&
            !state.feedback.startsWith("Disconnected.")
        )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        val wide = maxWidth >= 720.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showStatusBanner) {
                TableNoticeBanner(
                    action = state.action,
                    feedback = state.feedback,
                    connected = state.connected,
                    hasSnapshot = false,
                    connecting = state.connecting || state.creating,
                    onReconnect = if (state.matchId.isNotBlank()) ({ onConnect(state.matchId) }) else null,
                )
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    JoinTableCard(
                        matchCode = matchCode,
                        onMatchCodeChange = { matchCode = it },
                        state = state,
                        onConnect = onConnect,
                        modifier = Modifier.weight(0.86f),
                    )
                    NewTableCard(
                        session = session,
                        configuration = configuration,
                        onConfigurationChange = {
                            configuration = it
                            seatedOpponents = seatedOpponents.take(
                                when (it) {
                                    MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> 1
                                    MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> 2
                                    MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> 3
                                },
                            )
                        },
                        opponents = activeOpponents,
                        requiredSeats = requiredSeats,
                        seatsFilled = seatsFilled,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        searchResults = searchResults,
                        searching = searching,
                        searchNote = searchNote,
                        onSearch = ::runSearch,
                        onAddOpponent = { player ->
                            if (activeOpponents.size < maxOpponents && activeOpponents.none { it.playerId == player.playerId }) {
                                audio.play(SoundEffect.TILE_SELECT)
                                seatedOpponents = activeOpponents + player
                                searchResults = searchResults.filterNot { it.playerId == player.playerId }
                                searchQuery = ""
                                searchNote = null
                            }
                        },
                        onRemoveOpponent = { player ->
                            audio.play(SoundEffect.UI_CLICK)
                            seatedOpponents = activeOpponents.filterNot { it.playerId == player.playerId }
                        },
                        busy = state.creating || state.connecting,
                        onStart = {
                            val roster = (listOf(session.player.playerId) + activeOpponents.map { it.playerId })
                                .joinToString("\n")
                            onCreate(configuration, roster)
                        },
                        modifier = Modifier.weight(1.14f),
                    )
                }
            } else {
                NewTableCard(
                    session = session,
                    configuration = configuration,
                    onConfigurationChange = { configuration = it },
                    opponents = activeOpponents,
                    requiredSeats = requiredSeats,
                    seatsFilled = seatsFilled,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    searchResults = searchResults,
                    searching = searching,
                    searchNote = searchNote,
                    onSearch = ::runSearch,
                    onAddOpponent = { player ->
                        if (activeOpponents.size < maxOpponents && activeOpponents.none { it.playerId == player.playerId }) {
                            audio.play(SoundEffect.TILE_SELECT)
                            seatedOpponents = activeOpponents + player
                            searchResults = searchResults.filterNot { it.playerId == player.playerId }
                            searchQuery = ""
                            searchNote = null
                        }
                    },
                    onRemoveOpponent = { player ->
                        audio.play(SoundEffect.UI_CLICK)
                        seatedOpponents = activeOpponents.filterNot { it.playerId == player.playerId }
                    },
                    busy = state.creating || state.connecting,
                    onStart = {
                        val roster = (listOf(session.player.playerId) + activeOpponents.map { it.playerId })
                            .joinToString("\n")
                        onCreate(configuration, roster)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                JoinTableCard(
                    matchCode = matchCode,
                    onMatchCodeChange = { matchCode = it },
                    state = state,
                    onConnect = onConnect,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun JoinTableCard(
    matchCode: String,
    onMatchCodeChange: (String) -> Unit,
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
                BasicText("JOIN TABLE", style = DominoTypography.sectionEyebrow)
            }

            GameTextField(
                value = matchCode,
                onValueChange = onMatchCodeChange,
                label = "Table Code",
                placeholder = "Paste invite code…",
                monospace = true,
                enabled = !state.connecting && !state.creating,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = { if (matchCode.isNotBlank() && !state.connecting && !state.creating) onConnect(matchCode) },
                ),
            )

            if (state.connecting) {
                GameProgressShimmer()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameButton(
                    text = if (state.connecting) "Joining…" else "Join Table",
                    onClick = { onConnect(matchCode) },
                    enabled = matchCode.isNotBlank() && !state.connecting && !state.creating,
                    style = GameButtonStyle.GOLD,
                    leadingIcon = { tint -> PlugIcon(tint, size = 13.dp) },
                    modifier = Modifier.weight(1f),
                )
                if (state.matchId.isNotBlank()) {
                    GameButton(
                        text = "Rejoin",
                        onClick = { onConnect(state.matchId) },
                        enabled = !state.connecting && !state.creating,
                        style = GameButtonStyle.WALNUT,
                        leadingIcon = { tint -> RefreshIcon(tint, size = 13.dp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NewTableCard(
    session: AuthSession,
    configuration: MatchConfigurationDto,
    onConfigurationChange: (MatchConfigurationDto) -> Unit,
    opponents: List<PlayerSummary>,
    requiredSeats: Int,
    seatsFilled: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<PlayerSummary>,
    searching: Boolean,
    searchNote: String?,
    onSearch: () -> Unit,
    onAddOpponent: (PlayerSummary) -> Unit,
    onRemoveOpponent: (PlayerSummary) -> Unit,
    busy: Boolean,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val needsMore = seatsFilled < requiredSeats
    val isPartnership = configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP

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
                    BasicText("NEW TABLE", style = DominoTypography.sectionEyebrow.copy(color = DominoPalette.EmeraldBright))
                }
                StatusBadge(
                    text = "$seatsFilled / $requiredSeats SEATED",
                    tone = if (seatsFilled == requiredSeats) BadgeTone.EMERALD else BadgeTone.GOLD,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                MatchConfigurationDto.entries.forEach { option ->
                    val (title, seats, partnership, subtitle) = when (option) {
                        MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL ->
                            ModeMeta("2 Players", 2, false, "7 tiles each · 14-tile boneyard")
                        MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL ->
                            ModeMeta("3 Players", 3, false, "7 tiles each · 7-tile boneyard")
                        MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP ->
                            ModeMeta("4 Players (2v2)", 4, true, "Partners sit opposite · no boneyard")
                    }
                    GameChoiceCard(
                        title = title,
                        subtitle = subtitle,
                        seatCount = seats,
                        partnership = partnership,
                        selected = configuration == option,
                        enabled = !busy,
                        onClick = { onConfigurationChange(option) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Seated Players Strip (visual seat pills — zero raw UUIDs!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText("PLAYERS AT TABLE", style = DominoTypography.badge.copy(color = DominoPalette.TextMuted))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Seat 1 is always You
                    SeatChipRow(
                        seatIndex = 1,
                        roleHint = if (isPartnership) "Team 1" else null,
                        player = session.player,
                        isYou = true,
                        onRemove = null,
                    )
                    for (slot in 2..requiredSeats) {
                        val occupant = opponents.getOrNull(slot - 2)
                        val roleHint = when {
                            isPartnership && slot == 3 -> "Partner · Team 1"
                            isPartnership -> "Team 2"
                            else -> null
                        }
                        SeatChipRow(
                            seatIndex = slot,
                            roleHint = roleHint,
                            player = occupant,
                            isYou = false,
                            onRemove = occupant?.let { p -> { onRemoveOpponent(p) } },
                        )
                    }
                }
            }

            // Username search to invite/add players into open seats
            if (needsMore) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    GameTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = "",
                        placeholder = "Add player by username…",
                        enabled = !busy && !searching,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        modifier = Modifier.weight(1f),
                    )
                    GameButton(
                        text = "Find",
                        onClick = onSearch,
                        enabled = !busy && !searching && searchQuery.isNotBlank(),
                        style = GameButtonStyle.WALNUT,
                        leadingIcon = { tint -> SearchIcon(tint, size = 13.dp) },
                    )
                }

                if (searching) {
                    GameProgressShimmer()
                }
                if (searchNote != null) {
                    BasicText(searchNote, style = DominoTypography.bodySmall.copy(color = DominoPalette.AmberText))
                }
                if (searchResults.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        searchResults.take(4).forEach { found ->
                            val shape = RoundedCornerShape(9.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(DominoPalette.WalnutCard)
                                    .border(1.dp, DominoPalette.GoldPrimary.copy(alpha = 0.45f), shape)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onAddOpponent(found) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PlayerMedallion(label = found.username, size = 24.dp)
                                    BasicText(found.username, style = DominoTypography.titleSmall)
                                }
                                StatusBadge(text = "+ SEAT", tone = BadgeTone.EMERALD)
                            }
                        }
                    }
                }
            }

            if (busy) {
                GameProgressShimmer()
            }

            GameButton(
                text = if (busy) "Starting…" else "Start Match",
                onClick = onStart,
                enabled = !busy && seatsFilled == requiredSeats,
                style = GameButtonStyle.EMERALD,
                leadingIcon = { tint -> TableIcon(tint, size = 14.dp) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private data class ModeMeta(
    val title: String,
    val seats: Int,
    val partnership: Boolean,
    val subtitle: String,
)

@Composable
private fun SeatChipRow(
    seatIndex: Int,
    roleHint: String?,
    player: PlayerSummary?,
    isYou: Boolean,
    onRemove: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (player != null) DominoPalette.WalnutCard else DominoPalette.WalnutInput)
            .border(
                1.dp,
                if (player != null) DominoPalette.WalnutBorder else DominoPalette.WalnutBorderSoft,
                shape,
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            if (player != null) {
                PlayerMedallion(label = player.username, active = isYou, size = 24.dp)
                BasicText(
                    text = if (isYou) "${player.username} (You)" else player.username,
                    style = DominoTypography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                BasicText(
                    text = "Seat $seatIndex — empty",
                    style = DominoTypography.bodySmall.copy(color = DominoPalette.TextMuted),
                )
            }
            if (roleHint != null) {
                StatusBadge(
                    text = roleHint.uppercase(),
                    tone = if (roleHint.contains("1")) BadgeTone.GOLD else BadgeTone.SAPPHIRE,
                )
            }
        }
        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(DominoPalette.WalnutInput)
                    .border(1.dp, DominoPalette.WalnutBorder, RoundedCornerShape(6.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onRemove)
                    .padding(5.dp),
            ) {
                CloseIcon(DominoPalette.TextMuted, size = 10.dp)
            }
        }
    }
}
