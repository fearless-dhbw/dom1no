package dom1no.client.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dom1no.client.audio.GameAudio
import dom1no.client.audio.LocalGameAudio
import dom1no.client.audio.NoOpGameAudio
import dom1no.client.audio.SoundEffect
import dom1no.client.social.FriendsViewModel
import dom1no.client.social.SocialApiClient
import dom1no.client.transport.MatchApiClient
import dom1no.client.transport.MatchSocketClient
import dom1no.client.ui.components.Dom1noWordmark
import dom1no.client.ui.components.DominoEmblem
import dom1no.client.ui.components.FriendsIcon
import dom1no.client.ui.components.GameButton
import dom1no.client.ui.components.GameButtonStyle
import dom1no.client.ui.components.GamePanel
import dom1no.client.ui.components.GameProgressShimmer
import dom1no.client.ui.components.GameSegmentedNav
import dom1no.client.ui.components.GameTextField
import dom1no.client.ui.components.PlayerMedallion
import dom1no.client.ui.components.SignOutIcon
import dom1no.client.ui.components.SoundIcon
import dom1no.client.ui.components.TableIcon
import dom1no.client.ui.components.WarningIcon
import dom1no.client.ui.theme.DominoPalette
import dom1no.client.ui.theme.DominoTypography
import dom1no.client.ui.theme.TabletopBackdrop
import dom1no.client.viewmodel.AppTab
import dom1no.client.viewmodel.AppViewModel
import dom1no.client.viewmodel.MatchViewModel

@Composable
fun Dom1noApp(
    viewModel: AppViewModel,
    matchSocket: MatchSocketClient,
    matchApi: MatchApiClient,
    socialApiFactory: (String) -> SocialApiClient,
    audio: GameAudio = NoOpGameAudio,
) {
    val state by viewModel.uiState.collectAsState()

    CompositionLocalProvider(LocalGameAudio provides audio) {
        TabletopBackdrop(emeraldGlow = state.session == null) {
            AnimatedContent(
                targetState = state.session,
                contentKey = { it?.token },
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.985f, animationSpec = tween(240)))
                        .togetherWith(fadeOut(tween(160)))
                },
            ) { session ->
                if (session == null) {
                    AuthScreen(
                        isSubmitting = state.isSubmitting,
                        errorMessage = state.errorMessage,
                        onLogin = viewModel::login,
                        onRegister = viewModel::register,
                    )
                } else {
                    val sessionScope = rememberCoroutineScope()
                    val socialApi = remember(session.token) { socialApiFactory(session.token) }
                    val matchViewModel = remember(session.token) {
                        MatchViewModel(session, matchSocket, matchApi, sessionScope)
                    }
                    val friendsViewModel = remember(session.token) {
                        FriendsViewModel(socialApi, sessionScope)
                    }
                    DisposableEffect(matchViewModel, friendsViewModel) {
                        onDispose {
                            matchViewModel.disconnect()
                            friendsViewModel.clear()
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        GameTopBar(
                            username = session.player.username,
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                            onLogout = viewModel::logout,
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AnimatedContent(
                                targetState = state.activeTab,
                                transitionSpec = {
                                    fadeIn(tween(200)).togetherWith(fadeOut(tween(140)))
                                },
                            ) { tab ->
                                when (tab) {
                                    AppTab.MATCH -> MatchScreen(session, matchViewModel, socialApi)
                                    AppTab.FRIENDS -> FriendsScreen(friendsViewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GameTopBar(
    username: String,
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onLogout: () -> Unit,
) {
    val audio = LocalGameAudio.current
    val muted by audio.muted.collectAsState()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF281A12), DominoPalette.WalnutDark),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Brand crest + signed-in player nameplate
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DominoEmblem(size = 26.dp)
                    Dom1noWordmark(height = 28.dp)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(DominoPalette.WalnutDeep)
                        .border(1.dp, DominoPalette.WalnutBorder, RoundedCornerShape(999.dp))
                        .padding(start = 4.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerMedallion(label = username, active = false, size = 22.dp)
                    BasicText(
                        text = username,
                        style = DominoTypography.titleSmall.copy(color = DominoPalette.TextPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Center: Play / Friends segmented navigation
            GameSegmentedNav(
                items = AppTab.entries,
                selected = activeTab,
                onSelect = onSelectTab,
                label = { tab ->
                    when (tab) {
                        AppTab.MATCH -> "Play"
                        AppTab.FRIENDS -> "Friends"
                    }
                },
                icon = { tab, tint ->
                    when (tab) {
                        AppTab.MATCH -> TableIcon(tint, size = 15.dp)
                        AppTab.FRIENDS -> FriendsIcon(tint, size = 15.dp)
                    }
                },
            )

            // Right: Compact speaker mute toggle + Sign Out
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SoundIconButton(
                    muted = muted,
                    onClick = {
                        val willUnmute = muted
                        audio.toggleMute()
                        if (willUnmute) audio.play(SoundEffect.TILE_SELECT)
                    },
                )
                GameButton(
                    text = "Sign Out",
                    onClick = onLogout,
                    style = GameButtonStyle.WALNUT,
                    compact = true,
                    leadingIcon = { tint -> SignOutIcon(tint, size = 13.dp) },
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            DominoPalette.WalnutBorder,
                            DominoPalette.GoldPrimary.copy(alpha = 0.55f),
                            DominoPalette.WalnutBorder,
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun SoundIconButton(muted: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(8.dp)
    val borderColor = when {
        muted -> DominoPalette.CrimsonBright.copy(alpha = 0.6f)
        hovered -> DominoPalette.GoldBright
        else -> DominoPalette.WalnutBorder
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .background(if (muted) DominoPalette.CrimsonBg.copy(alpha = 0.7f) else DominoPalette.WalnutCard)
            .border(1.dp, borderColor, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SoundIcon(
            muted = muted,
            tint = if (muted) DominoPalette.CrimsonText else DominoPalette.GoldBright,
            size = 16.dp,
        )
    }
}

private enum class AuthMode { SIGN_IN, REGISTER }

@Composable
internal fun AuthScreen(
    isSubmitting: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
) {
    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    fun submit() {
        if (isSubmitting) return
        when (mode) {
            AuthMode.SIGN_IN -> onLogin(username, password)
            AuthMode.REGISTER -> onRegister(username, password)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle decorative domino silhouettes on felt-tinted backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x361C6B49), Color(0x160E3E2A), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = minOf(w, h) * 0.52f,
                ),
                radius = minOf(w, h) * 0.52f,
                center = Offset(w * 0.5f, h * 0.5f),
            )
            fun drawGhostDomino(cx: Float, cy: Float, angle: Float, scale: Float) {
                val tw = 64f * scale
                val th = 124f * scale
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = Color(0x10F8E5C2),
                        topLeft = Offset(cx - tw / 2f, cy - th / 2f),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(12f * scale, 12f * scale),
                        style = Stroke(width = 2f),
                    )
                    drawLine(
                        color = Color(0x10F8E5C2),
                        start = Offset(cx - tw * 0.36f, cy),
                        end = Offset(cx + tw * 0.36f, cy),
                        strokeWidth = 2f,
                    )
                    drawCircle(Color(0x12F8E5C2), radius = 6f * scale, center = Offset(cx, cy - th * 0.25f))
                    drawCircle(Color(0x12F8E5C2), radius = 5.5f * scale, center = Offset(cx - tw * 0.2f, cy + th * 0.16f))
                    drawCircle(Color(0x12F8E5C2), radius = 5.5f * scale, center = Offset(cx + tw * 0.2f, cy + th * 0.34f))
                }
            }
            drawGhostDomino(w * 0.12f, h * 0.22f, -22f, 1.15f)
            drawGhostDomino(w * 0.88f, h * 0.24f, 18f, 1.0f)
            drawGhostDomino(w * 0.14f, h * 0.80f, 26f, 0.95f)
            drawGhostDomino(w * 0.86f, h * 0.78f, -16f, 1.2f)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(DominoPalette.FeltLamp, DominoPalette.FeltEdge),
                            ),
                        )
                        .border(2.dp, DominoPalette.GoldPrimary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    DominoEmblem(size = 42.dp)
                }
                Dom1noWordmark(height = 52.dp)
            }

            GamePanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = DominoPalette.GoldPrimary.copy(alpha = 0.5f),
                padding = PaddingValues(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Clean mode switch: Sign In vs Create Account
                    AuthModeSwitch(
                        mode = mode,
                        onSelect = { mode = it },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    GameTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = "Username",
                        placeholder = "Username",
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )

                    GameTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        placeholder = if (mode == AuthMode.REGISTER) "6+ characters" else "Password",
                        enabled = !isSubmitting,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                    )

                    if (mode == AuthMode.REGISTER) {
                        BasicText(
                            text = "Username 3–32 characters · Password 6+ characters",
                            style = DominoTypography.bodySmall,
                        )
                    }

                    if (isSubmitting) {
                        GameProgressShimmer()
                    }

                    if (errorMessage != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(DominoPalette.CrimsonBg)
                                .border(1.dp, DominoPalette.CrimsonBright, RoundedCornerShape(9.dp))
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WarningIcon(DominoPalette.CrimsonBright, size = 15.dp)
                            BasicText(
                                text = errorMessage,
                                style = DominoTypography.bodySmall.copy(color = DominoPalette.CrimsonText),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    GameButton(
                        text = when {
                            isSubmitting && mode == AuthMode.SIGN_IN -> "Signing in…"
                            isSubmitting -> "Creating account…"
                            mode == AuthMode.SIGN_IN -> "Sign In"
                            else -> "Create Account"
                        },
                        onClick = ::submit,
                        enabled = !isSubmitting,
                        style = if (mode == AuthMode.SIGN_IN) GameButtonStyle.GOLD else GameButtonStyle.EMERALD,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthModeSwitch(
    mode: AuthMode,
    onSelect: (AuthMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = LocalGameAudio.current
    val outerShape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .clip(outerShape)
            .background(DominoPalette.WalnutDeep)
            .border(1.dp, DominoPalette.WalnutBorder, outerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        listOf(
            AuthMode.SIGN_IN to "Sign In",
            AuthMode.REGISTER to "Create Account",
        ).forEach { (item, label) ->
            val selected = item == mode
            val itemShape = RoundedCornerShape(7.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(
                        if (selected) {
                            Brush.verticalGradient(listOf(DominoPalette.WalnutCard, DominoPalette.WalnutPanel))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        },
                    )
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) DominoPalette.GoldPrimary.copy(alpha = 0.65f) else Color.Transparent,
                        shape = itemShape,
                    )
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable {
                        if (!selected) audio.play(SoundEffect.UI_CLICK)
                        onSelect(item)
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = label,
                    style = DominoTypography.buttonSmall.copy(
                        color = if (selected) DominoPalette.GoldHighlight else DominoPalette.TextMuted,
                    ),
                )
            }
        }
    }
}
