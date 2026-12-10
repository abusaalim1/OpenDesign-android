package ai.opendesign.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.R

/**
 * Design tokens ported 1:1 from upstream apps/web/src/styles/tokens.css
 * (nexu-io/open-design v0.27.3, Apache-2.0).
 */
data class OdTokens(
    val bg: Color,
    val bgPanel: Color,
    val bgSubtle: Color,
    val bgMuted: Color,
    val bgFillTertiary: Color,
    val bgFillSecondary: Color,
    val bgFill: Color,
    val bgElevated: Color,
    val border: Color,
    val borderStrong: Color,
    val borderSelected: Color,
    val borderSoft: Color,
    val text: Color,
    val textStrong: Color,
    val textMuted: Color,
    val textSoft: Color,
    val textFaint: Color,
    val accent: Color,
    val accentContrast: Color,
    val accentStrong: Color,
    val accentSoft: Color,
    val accentTint: Color,
    val brand: Color,
    val brandWeak: Color,
    val brandSoft: Color,
    val brandText: Color,
    val brandInk: Color,
    val brandSurface: Color,
    val sendGround: Color,
    val sendInk: Color,
    val green: Color,
    val blue: Color,
    val red: Color,
    val amber: Color,
    val selectInk: Color,
    /** Entry main-card surface (EntryShell .memberFrame, light literal). */
    val mainCard: Color,
    /** Rail/nav active+hover fill: color-mix(--text-strong 10%, transparent). */
    val railFill: Color,
    /** Rail active ink literal. */
    val inkActive: Color,
    /** --material-separator. */
    val separator: Color,
    /** Chat user bubble ground literal. */
    val userBubble: Color,
    /** Workspace Share (dark primary) / Export (quiet) pair. */
    val shareGround: Color,
    val exportGround: Color,
    val exportInk: Color,
    val dark: Boolean,
)

val LightTokens = OdTokens(
    bg = Color(0xFFFFFFFF),
    bgPanel = Color(0xFFFAFAFA),
    bgSubtle = Color(0xFFEDEDED),
    bgMuted = Color(0xFFDBDBDB),
    bgFillTertiary = Color(0x08000000),
    bgFillSecondary = Color(0x0F000000),
    bgFill = Color(0x1F000000),
    bgElevated = Color(0xFFFAFAFA),
    border = Color(0xFFDBDBDB),
    borderStrong = Color(0xFFBDBDBD),
    borderSelected = Color(0xFFA3A3A3),
    borderSoft = Color(0xFFEDEDED),
    text = Color(0xFF494949),
    textStrong = Color(0xFF202020),
    textMuted = Color(0xFF5C5C5C),
    textSoft = Color(0xFF848484),
    textFaint = Color(0xFFBDBDBD),
    accent = Color(0xFF353535),
    accentContrast = Color(0xFFFAFAFA),
    accentStrong = Color(0xFF202020),
    accentSoft = Color(0xFFEDEDED),
    accentTint = Color(0xFFF7F7F7),
    brand = Color(0xFF87EA5C),
    brandWeak = Color(0xFFD0FFB5),
    brandSoft = Color(0xFFEBFFDE),
    brandText = Color(0xFF0D5400),
    brandInk = Color(0xFF007106),
    brandSurface = Color(0xFFF2FFF2),
    sendGround = Color(0xFF00FF08),
    sendInk = Color(0xFF202020),
    green = Color(0xFF00AA54),
    blue = Color(0xFF1A74FF),
    red = Color(0xFFF04142),
    amber = Color(0xFFFF7528),
    selectInk = Color(0xFF353535),
    mainCard = Color(0xFFFCFAF9),
    railFill = Color(0x1A202020),
    inkActive = Color(0xFF121212),
    separator = Color(0x2E494949),
    userBubble = Color(0xFF121212),
    shareGround = Color(0xFF242424),
    exportGround = Color(0xFFF2F2F3),
    exportInk = Color(0xFF555555),
    dark = false,
)

val DarkTokens = OdTokens(
    bg = Color(0xFF202020),
    bgPanel = Color(0xFF353535),
    bgSubtle = Color(0xFF494949),
    bgMuted = Color(0xFF5C5C5C),
    bgFillTertiary = Color(0x0FFFFFFF),
    bgFillSecondary = Color(0x1AFFFFFF),
    bgFill = Color(0x29FFFFFF),
    bgElevated = Color(0xFF353535),
    border = Color(0xFF5C5C5C),
    borderStrong = Color(0xFF848484),
    borderSelected = Color(0xFFA3A3A3),
    borderSoft = Color(0xFF494949),
    text = Color(0xFFEDEDED),
    textStrong = Color(0xFFFAFAFA),
    textMuted = Color(0xFFBDBDBD),
    textSoft = Color(0xFF848484),
    textFaint = Color(0xFF5C5C5C),
    accent = Color(0xFFEDEDED),
    accentContrast = Color(0xFF202020),
    accentStrong = Color(0xFFFAFAFA),
    accentSoft = Color(0xFF494949),
    accentTint = Color(0xFF353535),
    brand = Color(0xFF87EA5C),
    brandWeak = Color(0xFF2F781D),
    brandSoft = Color(0xFF164111),
    brandText = Color(0xFFADF788),
    brandInk = Color(0xFFADF788),
    brandSurface = Color(0xFF164111),
    sendGround = Color(0xFF00FF08),
    sendInk = Color(0xFF202020),
    green = Color(0xFF3BBF7D),
    blue = Color(0xFF3AA5F0),
    red = Color(0xFFFF5E5E),
    amber = Color(0xFFFFC740),
    selectInk = Color(0xFFEDEDED),
    mainCard = Color(0xFF202020),
    railFill = Color(0x1AFAFAFA),
    inkActive = Color(0xFFFAFAFA),
    separator = Color(0x2EBDBDBD),
    userBubble = Color(0xFF121212),
    shareGround = Color(0xFF242424),
    exportGround = Color(0xFF353535),
    exportInk = Color(0xFFBDBDBD),
    dark = true,
)

val LocalOdTokens = staticCompositionLocalOf { LightTokens }

/** Upstream radius scale: small 2, medium 4, large 8, xlarge 12, 2xlarge 16, pill 999. */
object OdRadius {
    val small = 2.dp
    val medium = 4.dp
    val large = 8.dp
    val xlarge = 12.dp
    val xxlarge = 16.dp
    val pill = 999.dp
}

/** Albert Sans (upstream --sans) + JiduMono Pro (upstream mono), bundled from upstream public/fonts. */
val AlbertSans = FontFamily(
    Font(R.font.albert_sans, FontWeight.Normal),
    Font(R.font.albert_sans, FontWeight.Medium),
    Font(R.font.albert_sans, FontWeight.SemiBold),
    Font(R.font.albert_sans, FontWeight.Bold),
    Font(R.font.albert_sans_italic, FontWeight.Normal, FontStyle.Italic),
)

val JiduMono = FontFamily(
    Font(R.font.jidu_mono, FontWeight.Normal),
)

private fun odTypography(): Typography {
    val base = TextStyle(fontFamily = AlbertSans, fontSize = 14.sp, lineHeight = 20.sp)
    return Typography(
        displayLarge = base.copy(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.SemiBold),
        headlineLarge = base.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
        headlineMedium = base.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
        titleLarge = base.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
        titleMedium = base.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
        titleSmall = base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        bodyLarge = base.copy(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = base,
        bodySmall = base.copy(fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        labelMedium = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
        labelSmall = base.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    )
}

/**
 * Desktop forces light (state/appearance.ts FORCED_APP_THEME='light');
 * dark tokens exist upstream but are unreachable — same here.
 */
@Composable
fun OpenDesignTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) DarkTokens else LightTokens
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accent, onPrimary = tokens.accentContrast,
            background = tokens.bg, onBackground = tokens.text,
            surface = tokens.bgPanel, onSurface = tokens.text,
            surfaceVariant = tokens.bgSubtle, onSurfaceVariant = tokens.textMuted,
            outline = tokens.border, outlineVariant = tokens.borderSoft,
            error = tokens.red,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent, onPrimary = tokens.accentContrast,
            background = tokens.bg, onBackground = tokens.text,
            surface = tokens.bgPanel, onSurface = tokens.text,
            surfaceVariant = tokens.bgSubtle, onSurfaceVariant = tokens.textMuted,
            outline = tokens.border, outlineVariant = tokens.borderSoft,
            error = tokens.red,
        )
    }
    CompositionLocalProvider(LocalOdTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = odTypography(), content = content)
    }
}
