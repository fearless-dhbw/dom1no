package dom1no.client.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Unified "Grand Domino Club" palette: dark walnut mahogany, brushed brass,
 * tournament emerald felt, and bone-ivory domino tiles.
 */
object DominoPalette {
    // Rich dark walnut & mahogany chrome
    val WalnutDeep = Color(0xFF120B07)
    val WalnutDark = Color(0xFF1B120C)
    val WalnutPanel = Color(0xFF251811)
    val WalnutPanelTop = Color(0xFF2E1E15)
    val WalnutCard = Color(0xFF312117)
    val WalnutInput = Color(0xFF160E09)
    val WalnutBorder = Color(0xFF4D3424)
    val WalnutBorderSoft = Color(0xFF3A271B)
    val WalnutHighlight = Color(0xFF704E37)

    // Tournament emerald felt tabletop
    val FeltLamp = Color(0xFF1C6B49)
    val FeltCenter = Color(0xFF15563A)
    val FeltMid = Color(0xFF0E3E2A)
    val FeltEdge = Color(0xFF072318)
    val FeltPinstripe = Color(0xFF2C7A56)

    // Championship brushed brass & gold
    val GoldHighlight = Color(0xFFFCE29C)
    val GoldBright = Color(0xFFF0C662)
    val GoldPrimary = Color(0xFFD49D3B)
    val GoldDeep = Color(0xFF96691D)
    val GoldShadow = Color(0xFF5D3E0E)
    val GoldTint = Color(0x28F0C662)

    // Bone-ivory domino tiles
    val IvoryTop = Color(0xFFFFFDF7)
    val IvoryMid = Color(0xFFF4ECDC)
    val IvoryBottom = Color(0xFFE0D1B6)
    val IvoryRim = Color(0xFFC5B18F)
    val IvoryDivider = Color(0xFF8C7A5F)
    val PipInk = Color(0xFF1A1613)
    val PipHighlight = Color(0x45FFFFFF)

    // Tile backs & boneyard
    val TileBackTop = Color(0xFF3A291F)
    val TileBackMid = Color(0xFF271B14)
    val TileBackRim = Color(0xFF160E0A)

    // Warm parchment text hierarchy
    val TextPrimary = Color(0xFFF8F2E6)
    val TextSecondary = Color(0xFFD0C0A8)
    val TextMuted = Color(0xFF95836D)
    val TextOnGold = Color(0xFF1D1206)
    val TextOnEmerald = Color(0xFFF4FFF8)

    // Semantic statuses (always paired with explicit text + icon per NFR-ACC-01)
    val EmeraldBright = Color(0xFF3CD28A)
    val EmeraldPrimary = Color(0xFF21965E)
    val EmeraldDeep = Color(0xFF13633D)
    val EmeraldBg = Color(0xFF0F3825)
    val EmeraldBorder = Color(0xFF2EAD70)

    val CrimsonBright = Color(0xFFF06464)
    val CrimsonPrimary = Color(0xFFC93B3B)
    val CrimsonDeep = Color(0xFF7D2020)
    val CrimsonBg = Color(0xFF3A1414)
    val CrimsonText = Color(0xFFFFD3D3)

    val AmberBright = Color(0xFFF5B64C)
    val AmberBg = Color(0xFF3B280D)
    val AmberBorder = Color(0xFFD0912E)
    val AmberText = Color(0xFFFFE7BE)

    val SapphireBright = Color(0xFF6BA8F7)
    val SapphireBg = Color(0xFF142842)
    val SapphireBorder = Color(0xFF427BC4)
    val SapphireText = Color(0xFFD4E6FF)
}

object DominoTypography {
    val displayLogo = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 26.sp,
        letterSpacing = 3.sp,
        color = DominoPalette.GoldBright,
    )

    val brandCompact = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 18.sp,
        letterSpacing = 2.2.sp,
        color = DominoPalette.GoldBright,
    )

    val titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 0.2.sp,
        color = DominoPalette.TextPrimary,
    )

    val titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = 0.3.sp,
        color = DominoPalette.TextPrimary,
    )

    val titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp,
        color = DominoPalette.TextPrimary,
    )

    val sectionEyebrow = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        color = DominoPalette.GoldPrimary,
    )

    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = DominoPalette.TextSecondary,
    )

    val bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = DominoPalette.TextMuted,
    )

    val button = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.6.sp,
    )

    val buttonSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp,
    )

    val badge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 10.sp,
        letterSpacing = 0.9.sp,
    )

    val mono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = DominoPalette.TextPrimary,
    )
}

/**
 * Atmospheric dark walnut and subtle emerald ambient tabletop backdrop shared across all screens.
 */
@Composable
fun TabletopBackdrop(
    modifier: Modifier = Modifier,
    emeraldGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Base deep mahogany gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        DominoPalette.WalnutDark,
                        DominoPalette.WalnutDeep,
                    ),
                ),
            )
            // Warm overhead club lamp radial glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = if (emeraldGlow) {
                        listOf(
                            Color(0x3D1C6B49),
                            Color(0x1815563A),
                            Color.Transparent,
                        )
                    } else {
                        listOf(
                            Color(0x28D49D3B),
                            Color(0x1415563A),
                            Color.Transparent,
                        )
                    },
                    center = Offset(size.width * 0.5f, size.height * 0.25f),
                    radius = maxOf(size.width, size.height) * 0.72f,
                ),
            )
            // Subtle dark mahogany wood-grain horizontal bands
            val grainCount = 14
            for (i in 0 until grainCount) {
                val y = size.height * (i + 0.5f) / grainCount
                drawLine(
                    color = Color(0x09F8E5C2),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f,
                )
            }
        }
        content()
    }
}
