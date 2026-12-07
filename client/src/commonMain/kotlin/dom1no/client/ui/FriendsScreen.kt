package dom1no.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dom1no.client.social.FriendsUiState
import dom1no.client.social.FriendsViewModel
import dom1no.client.social.PlayerRowState
import dom1no.client.ui.components.BadgeTone
import dom1no.client.ui.components.CheckIcon
import dom1no.client.ui.components.ClockIcon
import dom1no.client.ui.components.FriendsIcon
import dom1no.client.ui.components.GameButton
import dom1no.client.ui.components.GameButtonStyle
import dom1no.client.ui.components.GamePanel
import dom1no.client.ui.components.GameProgressShimmer
import dom1no.client.ui.components.GameTextField
import dom1no.client.ui.components.PlayerMedallion
import dom1no.client.ui.components.RefreshIcon
import dom1no.client.ui.components.SearchIcon
import dom1no.client.ui.components.StatusBadge
import dom1no.client.ui.components.WarningIcon
import dom1no.client.ui.components.WoodDivider
import dom1no.client.ui.theme.DominoPalette
import dom1no.client.ui.theme.DominoTypography
import dom1no.shared.social.FriendRequestDto

@Composable
fun FriendsScreen(viewModel: FriendsViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.refreshPendingRequests()
    }

    FriendsScreenContent(
        state = state,
        onQueryChanged = viewModel::onQueryChanged,
        onSearch = viewModel::search,
        onSendRequest = { id, username -> viewModel.sendFriendRequest(id, username) },
        onRefreshPending = viewModel::refreshPendingRequests,
    )
}

@Composable
internal fun FriendsScreenContent(
    state: FriendsUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onSendRequest: (String, String) -> Unit,
    onRefreshPending: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        val wideLayout = maxWidth >= 720.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FriendsIcon(DominoPalette.GoldBright, size = 20.dp)
                    Column {
                        BasicText("Club Directory & Friend Requests", style = DominoTypography.titleLarge)
                        BasicText(
                            "Search registered players by username and track incoming or outgoing invitations.",
                            style = DominoTypography.bodySmall,
                        )
                    }
                }
                StatusBadge(
                    text = "${state.incomingRequests.size + state.outgoingRequests.size} PENDING",
                    tone = if (state.incomingRequests.isNotEmpty()) BadgeTone.GOLD else BadgeTone.NEUTRAL,
                    icon = { tint -> ClockIcon(tint, size = 11.dp) },
                )
            }

            if (wideLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    SearchPlayersPanel(
                        state = state,
                        onQueryChanged = onQueryChanged,
                        onSearch = onSearch,
                        onSendRequest = onSendRequest,
                        onViewIncoming = onRefreshPending,
                        modifier = Modifier.weight(1.08f),
                    )
                    PendingRequestsPanel(
                        state = state,
                        onRefreshPending = onRefreshPending,
                        modifier = Modifier.weight(0.92f),
                    )
                }
            } else {
                SearchPlayersPanel(
                    state = state,
                    onQueryChanged = onQueryChanged,
                    onSearch = onSearch,
                    onSendRequest = onSendRequest,
                    onViewIncoming = onRefreshPending,
                    modifier = Modifier.fillMaxWidth(),
                )
                PendingRequestsPanel(
                    state = state,
                    onRefreshPending = onRefreshPending,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SearchPlayersPanel(
    state: FriendsUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onSendRequest: (String, String) -> Unit,
    onViewIncoming: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GamePanel(
        modifier = modifier,
        accentBorder = DominoPalette.GoldPrimary.copy(alpha = 0.4f),
        padding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("FIND PLAYERS", style = DominoTypography.sectionEyebrow)
                if (state.players.isNotEmpty()) {
                    StatusBadge(
                        text = "${state.players.size} FOUND",
                        tone = BadgeTone.EMERALD,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                GameTextField(
                    value = state.query,
                    onValueChange = onQueryChanged,
                    label = "Username",
                    placeholder = "Search handle (case-insensitive)…",
                    leadingIcon = { tint -> SearchIcon(tint, size = 14.dp) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (!state.isLoading) onSearch() }),
                    modifier = Modifier.weight(1f),
                )
                GameButton(
                    text = "Search",
                    onClick = onSearch,
                    enabled = !state.isLoading,
                    style = GameButtonStyle.GOLD,
                    leadingIcon = { tint -> SearchIcon(tint, size = 13.dp) },
                )
            }

            if (state.isLoading) {
                GameProgressShimmer()
            }

            val feedback = state.feedback
            if (feedback != null) {
                FriendsFeedbackBanner(feedback)
            }

            WoodDivider()

            if (state.players.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(DominoPalette.WalnutInput)
                        .border(1.dp, DominoPalette.WalnutBorderSoft, RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        BasicText("No player list loaded", style = DominoTypography.titleSmall)
                        BasicText(
                            "Enter part of a teammate's username above to send a friend request.",
                            style = DominoTypography.bodySmall,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.players.forEach { row ->
                        PlayerSearchResultCard(
                            row = row,
                            isLoading = state.isLoading,
                            onSendRequest = { onSendRequest(row.player.playerId, row.player.username) },
                            onViewIncoming = onViewIncoming,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendsFeedbackBanner(feedback: String) {
    val isUnconfirmed = feedback.contains("unconfirmed", ignoreCase = true) ||
        feedback.contains("Could not", ignoreCase = true)
    val isWarning = feedback.contains("cannot", ignoreCase = true) ||
        feedback.contains("no longer", ignoreCase = true) ||
        feedback.contains("No matching", ignoreCase = true)
    val isSuccess = feedback.contains("Request sent", ignoreCase = true)

    val (bg, border, textColor, badgeText, tone) = when {
        isUnconfirmed -> BannerStyle(
            DominoPalette.AmberBg,
            DominoPalette.AmberBorder,
            DominoPalette.AmberText,
            "UNCONFIRMED",
            BadgeTone.AMBER,
        )
        isWarning -> BannerStyle(
            DominoPalette.CrimsonBg,
            DominoPalette.CrimsonBright,
            DominoPalette.CrimsonText,
            "NOTICE",
            BadgeTone.CRIMSON,
        )
        isSuccess -> BannerStyle(
            DominoPalette.EmeraldBg,
            DominoPalette.EmeraldBorder,
            DominoPalette.TextOnEmerald,
            "SENT",
            BadgeTone.EMERALD,
        )
        else -> BannerStyle(
            DominoPalette.SapphireBg,
            DominoPalette.SapphireBorder,
            DominoPalette.SapphireText,
            "INFO",
            BadgeTone.SAPPHIRE,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusBadge(
            text = badgeText,
            tone = tone,
            icon = { tint ->
                when (tone) {
                    BadgeTone.EMERALD -> CheckIcon(tint, size = 11.dp)
                    BadgeTone.AMBER, BadgeTone.CRIMSON -> WarningIcon(tint, size = 11.dp)
                    else -> ClockIcon(tint, size = 11.dp)
                }
            },
        )
        BasicText(
            text = feedback,
            style = DominoTypography.bodySmall.copy(color = textColor),
            modifier = Modifier.weight(1f),
        )
    }
}

private data class BannerStyle(
    val bg: androidx.compose.ui.graphics.Color,
    val border: androidx.compose.ui.graphics.Color,
    val textColor: androidx.compose.ui.graphics.Color,
    val badgeText: String,
    val tone: BadgeTone,
)

@Composable
private fun PlayerSearchResultCard(
    row: PlayerRowState,
    isLoading: Boolean,
    onSendRequest: () -> Unit,
    onViewIncoming: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DominoPalette.WalnutCard)
            .border(1.dp, DominoPalette.WalnutBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerMedallion(label = row.player.username, active = false, size = 34.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = row.player.username,
                style = DominoTypography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            SelectionContainer {
                BasicText(
                    text = row.player.playerId,
                    style = DominoTypography.mono.copy(color = DominoPalette.TextMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (row.hasIncomingRequest) {
            GameButton(
                text = row.actionLabel,
                onClick = onViewIncoming,
                enabled = row.actionEnabled && !isLoading,
                style = GameButtonStyle.GOLD,
                compact = true,
            )
        } else {
            GameButton(
                text = row.actionLabel,
                onClick = onSendRequest,
                enabled = row.actionEnabled && !isLoading,
                style = if (row.actionEnabled) GameButtonStyle.EMERALD else GameButtonStyle.WALNUT,
                compact = true,
            )
        }
    }
}

@Composable
private fun PendingRequestsPanel(
    state: FriendsUiState,
    onRefreshPending: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GamePanel(
        modifier = modifier,
        accentBorder = DominoPalette.WalnutBorder,
        padding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("PENDING REQUESTS", style = DominoTypography.sectionEyebrow)
                GameButton(
                    text = "Refresh",
                    onClick = onRefreshPending,
                    enabled = !state.isLoadingRequests,
                    style = GameButtonStyle.WALNUT,
                    compact = true,
                    leadingIcon = { tint -> RefreshIcon(tint, size = 12.dp) },
                )
            }

            if (state.isLoadingRequests) {
                GameProgressShimmer()
            }

            val requestsError = state.requestsError
            if (requestsError != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(DominoPalette.CrimsonBg)
                        .border(1.dp, DominoPalette.CrimsonBright, RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WarningIcon(DominoPalette.CrimsonBright, size = 14.dp)
                    BasicText(
                        text = requestsError,
                        style = DominoTypography.bodySmall.copy(color = DominoPalette.CrimsonText),
                    )
                }
            }

            // Incoming section
            RequestSectionHeader(
                title = "Incoming",
                count = state.incomingRequests.size,
                tone = BadgeTone.GOLD,
            )
            if (state.incomingRequests.isEmpty()) {
                EmptyRequestNote("No incoming friend requests.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.incomingRequests.forEach { request ->
                        FriendRequestCard(
                            request = request,
                            peerUsername = request.sender.username,
                            directionLabel = "Incoming invitation",
                            incoming = true,
                        )
                    }
                }
            }

            WoodDivider()

            // Outgoing section
            RequestSectionHeader(
                title = "Outgoing",
                count = state.outgoingRequests.size,
                tone = BadgeTone.SAPPHIRE,
            )
            if (state.outgoingRequests.isEmpty()) {
                EmptyRequestNote("No outgoing friend requests.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.outgoingRequests.forEach { request ->
                        FriendRequestCard(
                            request = request,
                            peerUsername = request.recipient.username,
                            directionLabel = "Awaiting recipient",
                            incoming = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestSectionHeader(title: String, count: Int, tone: BadgeTone) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, style = DominoTypography.titleMedium)
        StatusBadge(text = "$count", tone = if (count > 0) tone else BadgeTone.NEUTRAL)
    }
}

@Composable
private fun EmptyRequestNote(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DominoPalette.WalnutInput)
            .border(1.dp, DominoPalette.WalnutBorderSoft, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        BasicText(message, style = DominoTypography.bodySmall)
    }
}

@Composable
private fun FriendRequestCard(
    request: FriendRequestDto,
    peerUsername: String,
    directionLabel: String,
    incoming: Boolean,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DominoPalette.WalnutCard)
            .border(
                1.dp,
                if (incoming) DominoPalette.GoldPrimary.copy(alpha = 0.55f) else DominoPalette.WalnutBorder,
                shape,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerMedallion(
            label = peerUsername,
            active = incoming,
            accent = if (incoming) DominoPalette.GoldBright else DominoPalette.SapphireBright,
            size = 32.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                text = peerUsername,
                style = DominoTypography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = directionLabel,
                style = DominoTypography.bodySmall,
            )
        }
        StatusBadge(
            text = request.status.name,
            tone = if (incoming) BadgeTone.GOLD else BadgeTone.SAPPHIRE,
            icon = { tint -> ClockIcon(tint, size = 10.dp) },
        )
    }
}
