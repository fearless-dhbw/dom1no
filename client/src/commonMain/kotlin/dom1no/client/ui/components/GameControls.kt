package dom1no.client.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dom1no.client.audio.LocalGameAudio
import dom1no.client.audio.SoundEffect
import dom1no.client.ui.theme.DominoPalette
import dom1no.client.ui.theme.DominoTypography
import kotlinx.coroutines.delay

enum class GameButtonStyle {
    GOLD,
    EMERALD,
    WALNUT,
    DANGER,
    GHOST,
}

/**
 * Tactile 3D beveled tabletop button with top specular highlight, recessed bottom lip,
 * hover glow, press compression, and subtle audio click.
 */
@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GameButtonStyle = GameButtonStyle.GOLD,
    enabled: Boolean = true,
    compact: Boolean = false,
    playClickSound: Boolean = true,
    leadingIcon: (@Composable (Color) -> Unit)? = null,
) {
    val audio = LocalGameAudio.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()

    val (topColor, bottomColor, ledgeColor, borderColor, contentColor) = if (!enabled) {
        ButtonColors(
            top = DominoPalette.WalnutPanel,
            bottom = DominoPalette.WalnutInput,
            ledge = DominoPalette.WalnutDeep,
            border = DominoPalette.WalnutBorderSoft,
            content = DominoPalette.TextMuted,
        )
    } else when (style) {
        GameButtonStyle.GOLD -> ButtonColors(
            top = if (hovered) DominoPalette.GoldHighlight else DominoPalette.GoldBright,
            bottom = DominoPalette.GoldPrimary,
            ledge = DominoPalette.GoldDeep,
            border = DominoPalette.GoldHighlight.copy(alpha = 0.65f),
            content = DominoPalette.TextOnGold,
        )
        GameButtonStyle.EMERALD -> ButtonColors(
            top = if (hovered) Color(0xFF34C47D) else DominoPalette.EmeraldBright,
            bottom = DominoPalette.EmeraldPrimary,
            ledge = DominoPalette.EmeraldDeep,
            border = Color(0xFF7BE8B3).copy(alpha = 0.55f),
            content = DominoPalette.TextOnEmerald,
        )
        GameButtonStyle.WALNUT -> ButtonColors(
            top = if (hovered) Color(0xFF422C1F) else DominoPalette.WalnutCard,
            bottom = DominoPalette.WalnutPanel,
            ledge = DominoPalette.WalnutDeep,
            border = if (hovered) DominoPalette.GoldPrimary.copy(alpha = 0.7f) else DominoPalette.WalnutBorder,
            content = DominoPalette.TextPrimary,
        )
        GameButtonStyle.DANGER -> ButtonColors(
            top = if (hovered) DominoPalette.CrimsonBright else DominoPalette.CrimsonPrimary,
            bottom = Color(0xFFA02B2B),
            ledge = DominoPalette.CrimsonDeep,
            border = DominoPalette.CrimsonBright.copy(alpha = 0.6f),
            content = Color(0xFFFFF5F5),
        )
        GameButtonStyle.GHOST -> ButtonColors(
            top = if (hovered) Color(0x28F0C662) else Color(0x12FFFFFF),
            bottom = if (hovered) Color(0x18D49D3B) else Color(0x08FFFFFF),
            ledge = Color.Transparent,
            border = if (hovered) DominoPalette.GoldPrimary.copy(alpha = 0.6f) else DominoPalette.WalnutBorderSoft,
            content = DominoPalette.TextSecondary,
        )
    }

    val ledgeHeight = if (style == GameButtonStyle.GHOST || !enabled) 0.dp else 3.dp
    val pressOffset by animateDpAsState(if (pressed && enabled) 2.dp else 0.dp)
    val shape = RoundedCornerShape(if (compact) 8.dp else 10.dp)
    val contentPadding = if (compact) {
        PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    } else {
        PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.72f)
            .padding(bottom = ledgeHeight)
            .drawBehind {
                if (ledgeHeight > 0.dp) {
                    val corner = (if (compact) 8.dp else 10.dp).toPx()
                    drawRoundRect(
                        color = ledgeColor,
                        topLeft = Offset(0f, ledgeHeight.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(corner, corner),
                    )
                }
            }
            .offset(y = pressOffset)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(1.dp, borderColor, shape)
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = {
                    if (playClickSound) audio.play(SoundEffect.UI_CLICK)
                    onClick()
                },
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                leadingIcon(contentColor)
            }
            BasicText(
                text = text,
                style = (if (compact) DominoTypography.buttonSmall else DominoTypography.button).copy(
                    color = contentColor,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class ButtonColors(
    val top: Color,
    val bottom: Color,
    val ledge: Color,
    val border: Color,
    val content: Color,
)

/**
 * Recessed leather & walnut input field with brass focus ring — replaces Material OutlinedTextField.
 */
@Composable
fun GameTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    monospace: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable (Color) -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        if (focused) DominoPalette.GoldBright else DominoPalette.WalnutBorder,
    )
    val shape = RoundedCornerShape(9.dp)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (label.isNotEmpty()) {
            BasicText(
                text = label.uppercase(),
                style = DominoTypography.badge.copy(
                    color = if (focused) DominoPalette.GoldBright else DominoPalette.TextMuted,
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF100906), DominoPalette.WalnutInput),
                    ),
                )
                .border(if (focused) 1.5.dp else 1.dp, borderColor, shape)
                .padding(horizontal = 12.dp, vertical = if (singleLine) 10.dp else 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (leadingIcon != null) {
                    Box(modifier = Modifier.padding(top = if (singleLine) 0.dp else 2.dp)) {
                        leadingIcon(if (focused) DominoPalette.GoldBright else DominoPalette.TextMuted)
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        BasicText(
                            text = placeholder,
                            style = (if (monospace) DominoTypography.mono else DominoTypography.body).copy(
                                color = DominoPalette.TextMuted.copy(alpha = 0.65f),
                            ),
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = singleLine,
                        minLines = minLines,
                        maxLines = maxLines,
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        interactionSource = interaction,
                        textStyle = (if (monospace) DominoTypography.mono else DominoTypography.body).copy(
                            color = DominoPalette.TextPrimary,
                        ),
                        cursorBrush = SolidColor(DominoPalette.GoldBright),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (trailing != null) {
                    trailing()
                }
            }
        }
    }
}

/**
 * Layered mahogany tabletop card with brass highlight bevel.
 */
@Composable
fun GamePanel(
    modifier: Modifier = Modifier,
    accentBorder: Color = DominoPalette.WalnutBorder,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(DominoPalette.WalnutPanelTop, DominoPalette.WalnutPanel),
                ),
            )
            .border(1.dp, accentBorder, shape)
            .padding(padding),
        content = content,
    )
}

enum class BadgeTone {
    GOLD,
    EMERALD,
    CRIMSON,
    AMBER,
    SAPPHIRE,
    NEUTRAL,
}

/**
 * Non-color-only status pill (always displays explicit text and optional icon per NFR-ACC-01).
 */
@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
    icon: (@Composable (Color) -> Unit)? = null,
) {
    val (bg, border, fg) = when (tone) {
        BadgeTone.GOLD -> Triple(Color(0x33D49D3B), DominoPalette.GoldPrimary, DominoPalette.GoldHighlight)
        BadgeTone.EMERALD -> Triple(DominoPalette.EmeraldBg, DominoPalette.EmeraldBorder, DominoPalette.EmeraldBright)
        BadgeTone.CRIMSON -> Triple(DominoPalette.CrimsonBg, DominoPalette.CrimsonBright, DominoPalette.CrimsonText)
        BadgeTone.AMBER -> Triple(DominoPalette.AmberBg, DominoPalette.AmberBorder, DominoPalette.AmberText)
        BadgeTone.SAPPHIRE -> Triple(DominoPalette.SapphireBg, DominoPalette.SapphireBorder, DominoPalette.SapphireText)
        BadgeTone.NEUTRAL -> Triple(DominoPalette.WalnutInput, DominoPalette.WalnutBorder, DominoPalette.TextSecondary)
    }
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) icon(fg)
        BasicText(
            text = text,
            style = DominoTypography.badge.copy(color = fg),
            maxLines = 1,
        )
    }
}

/**
 * Brass-rimmed segmented tab switcher for the custom top bar.
 */
@Composable
fun <T> GameSegmentedNav(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    icon: @Composable (T, Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = LocalGameAudio.current
    val outerShape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(outerShape)
            .background(DominoPalette.WalnutDeep)
            .border(1.dp, DominoPalette.WalnutBorder, outerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            val itemShape = RoundedCornerShape(8.dp)
            val textColor = when {
                isSelected -> DominoPalette.TextOnGold
                hovered -> DominoPalette.GoldBright
                else -> DominoPalette.TextSecondary
            }
            Row(
                modifier = Modifier
                    .clip(itemShape)
                    .background(
                        if (isSelected) {
                            Brush.verticalGradient(listOf(DominoPalette.GoldBright, DominoPalette.GoldPrimary))
                        } else if (hovered) {
                            Brush.verticalGradient(listOf(Color(0x20F0C662), Color(0x10D49D3B)))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        },
                    )
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {
                            if (!isSelected) audio.play(SoundEffect.UI_CLICK)
                            onSelect(item)
                        },
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon(item, textColor)
                BasicText(
                    text = label(item),
                    style = DominoTypography.buttonSmall.copy(color = textColor),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Compact selectable & one-click copyable ID pill (for Player ID and Match ID).
 */
@Suppress("DEPRECATION")
@Composable
fun CopyableIdPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val audio = LocalGameAudio.current
    var copied by remember(value) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(DominoPalette.WalnutInput)
            .border(1.dp, if (copied) DominoPalette.EmeraldBorder else DominoPalette.WalnutBorder, shape)
            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label.uppercase(),
            style = DominoTypography.badge.copy(color = DominoPalette.GoldPrimary),
        )
        Box(modifier = Modifier.weight(1f, fill = false)) {
            SelectionContainer {
                BasicText(
                    text = value,
                    style = DominoTypography.mono.copy(color = DominoPalette.TextPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val btnShape = RoundedCornerShape(6.dp)
        Row(
            modifier = Modifier
                .clip(btnShape)
                .background(if (copied) DominoPalette.EmeraldBg else DominoPalette.WalnutCard)
                .border(
                    1.dp,
                    if (copied) DominoPalette.EmeraldBorder else DominoPalette.WalnutBorder,
                    btnShape,
                )
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable {
                    clipboard.setText(AnnotatedString(value))
                    audio.play(SoundEffect.UI_CLICK)
                    copied = true
                }
                .padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (copied) {
                CheckIcon(DominoPalette.EmeraldBright, size = 11.dp)
                BasicText("COPIED", style = DominoTypography.badge.copy(color = DominoPalette.EmeraldBright))
            } else {
                CopyIcon(DominoPalette.GoldBright, size = 11.dp)
                BasicText("COPY", style = DominoTypography.badge.copy(color = DominoPalette.TextSecondary))
            }
        }
    }
}

/**
 * Animated brass shimmer loading bar (replaces Material LinearProgressIndicator).
 */
@Composable
fun GameProgressShimmer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition()
    val shift by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(DominoPalette.WalnutInput),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            val barWidth = size.width * 0.36f
            val x = (size.width + barWidth) * shift - barWidth
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, DominoPalette.GoldBright, Color.Transparent),
                    startX = x,
                    endX = x + barWidth,
                ),
            )
        }
    }
}

/**
 * Custom wood-trimmed hairline divider.
 */
@Composable
fun WoodDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        DominoPalette.WalnutBorder,
                        DominoPalette.GoldPrimary.copy(alpha = 0.4f),
                        DominoPalette.WalnutBorder,
                        Color.Transparent,
                    ),
                ),
            ),
    )
}

/**
 * Circular brass-rimmed player monogram avatar medallion.
 */
@Composable
fun PlayerMedallion(
    label: String,
    active: Boolean = false,
    accent: Color = DominoPalette.GoldPrimary,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val initials = remember(label) {
        val clean = label.trim().filter { it.isLetterOrDigit() }
        when {
            clean.length >= 2 -> clean.take(2).uppercase()
            clean.isNotEmpty() -> clean.uppercase()
            else -> "P"
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (active) {
                        listOf(DominoPalette.GoldBright, DominoPalette.GoldDeep)
                    } else {
                        listOf(DominoPalette.WalnutCard, DominoPalette.WalnutDeep)
                    },
                ),
            )
            .border(
                width = if (active) 2.dp else 1.2.dp,
                color = if (active) DominoPalette.GoldHighlight else accent.copy(alpha = 0.7f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = initials,
            style = DominoTypography.buttonSmall.copy(
                color = if (active) DominoPalette.TextOnGold else DominoPalette.TextPrimary,
                fontWeight = FontWeight.Black,
            ),
        )
    }
}

/**
 * Selectable tabletop variant card with custom drawn mini seat layout icon.
 */
@Composable
fun GameChoiceCard(
    title: String,
    subtitle: String,
    seatCount: Int,
    partnership: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = LocalGameAudio.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(10.dp)
    val borderColor by animateColorAsState(
        when {
            selected -> DominoPalette.GoldBright
            hovered && enabled -> DominoPalette.GoldPrimary.copy(alpha = 0.65f)
            else -> DominoPalette.WalnutBorder
        },
    )

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (selected) {
                        listOf(Color(0xFF194B34), Color(0xFF103424))
                    } else {
                        listOf(DominoPalette.WalnutCard, DominoPalette.WalnutInput)
                    },
                ),
            )
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = {
                    audio.play(SoundEffect.TILE_SELECT)
                    onClick()
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Mini drawn tabletop diagram
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            drawCircle(
                color = if (selected) DominoPalette.FeltCenter else DominoPalette.WalnutPanel,
                radius = w * 0.30f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = if (selected) DominoPalette.GoldBright else DominoPalette.WalnutHighlight,
                radius = w * 0.30f,
                center = Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f),
            )
            val seatOffsets = when (seatCount) {
                2 -> listOf(Offset(cx, h * 0.13f) to DominoPalette.GoldBright, Offset(cx, h * 0.87f) to DominoPalette.TextSecondary)
                3 -> listOf(
                    Offset(cx, h * 0.13f) to DominoPalette.GoldBright,
                    Offset(w * 0.16f, h * 0.78f) to DominoPalette.TextSecondary,
                    Offset(w * 0.84f, h * 0.78f) to DominoPalette.TextSecondary,
                )
                else -> listOf(
                    Offset(cx, h * 0.13f) to DominoPalette.GoldBright,
                    Offset(w * 0.87f, cy) to DominoPalette.SapphireBright,
                    Offset(cx, h * 0.87f) to DominoPalette.GoldBright,
                    Offset(w * 0.13f, cy) to DominoPalette.SapphireBright,
                )
            }
            if (partnership) {
                drawLine(DominoPalette.GoldPrimary.copy(alpha = 0.55f), Offset(cx, h * 0.22f), Offset(cx, h * 0.78f), strokeWidth = 1.2f)
                drawLine(DominoPalette.SapphireBright.copy(alpha = 0.55f), Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), strokeWidth = 1.2f)
            }
            seatOffsets.forEach { (pos, col) ->
                drawCircle(color = col, radius = w * 0.105f, center = pos)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                text = title,
                style = DominoTypography.titleSmall.copy(
                    color = if (selected) DominoPalette.GoldHighlight else DominoPalette.TextPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = subtitle,
                style = DominoTypography.bodySmall.copy(
                    color = if (selected) DominoPalette.TextSecondary else DominoPalette.TextMuted,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(DominoPalette.GoldBright),
                contentAlignment = Alignment.Center,
            ) {
                CheckIcon(DominoPalette.TextOnGold, size = 12.dp)
            }
        }
    }
}
