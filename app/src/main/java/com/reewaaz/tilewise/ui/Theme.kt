package com.reewaaz.tilewise.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.R
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.data.ThemeMode

val Figtree = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
    Font(R.font.figtree_extrabold, FontWeight.ExtraBold),
    Font(R.font.figtree_black, FontWeight.Black),
)

val InstrumentSerif = FontFamily(
    Font(R.font.instrument_serif_regular, FontWeight.Normal, style = androidx.compose.ui.text.font.FontStyle.Normal),
    Font(R.font.instrument_serif_regular_italic, FontWeight.Normal, style = androidx.compose.ui.text.font.FontStyle.Italic),
)

/** One mode's tile, key and accent palette. Pastel tiles always pair with a high-contrast ink. */
@Immutable
data class ModePalette(
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val glow: Color,
    val correct: Color,
    val onCorrect: Color,
    val present: Color,
    val onPresent: Color,
    val absent: Color,
    val onAbsent: Color,
    val enter: Color,
    val onEnter: Color,
)

@Immutable
data class TileColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceStrong: Color,
    val border: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkFaint: Color,
    val tileEmpty: Color,
    val tileTyped: Color,
    val tileTypedBorder: Color,
    val keyboardTray: Color,
    val keyBg: Color,
    val keyBorder: Color,
    val keyText: Color,
    val track: Color,
    val scrim: Color,
    val scrimAlpha: Float,
    val brandAccent: Color,
    val onBrandAccent: Color,
    val brandSoft: Color,
    val brandText: Color,
    val streakAccent: Color,
    val streakSoft: Color,
    val streakOnAccent: Color,
    val error: Color,
    val errorSoft: Color,
    val onErrorSoft: Color,
    val easy: ModePalette,
    val medium: ModePalette,
    val hard: ModePalette,
) {
    fun mode(mode: GameMode): ModePalette = when (mode) {
        GameMode.EASY -> easy
        GameMode.MEDIUM -> medium
        GameMode.HARD -> hard
    }
}

private val LightTileColors = TileColors(
    isDark = false,
    backgroundTop = Color(0xFFF8F4EB),
    backgroundBottom = Color(0xFFEFE9DE),
    surface = Color(0xFFFDFBF7),
    surfaceMuted = Color(0xFFF2EDE4),
    surfaceStrong = Color(0xFFEAE4D9),
    border = Color(0xFFE4DDD0),
    ink = Color(0xFF23251F),
    inkMuted = Color(0xFF6F6B61),
    inkFaint = Color(0xFF8F897E),
    tileEmpty = Color(0xFFE5DFD4),
    tileTyped = Color(0xFFFFFDF9),
    tileTypedBorder = Color(0xFFCFC7B9),
    keyboardTray = Color(0xFFEAE5DB),
    keyBg = Color(0xFFFCFAF6),
    keyBorder = Color(0xFFD8D1C4),
    keyText = Color(0xFF2A2C26),
    track = Color(0xFFDDD7CB),
    scrim = Color(0xFF23251F),
    scrimAlpha = 0.42f,
    brandAccent = Color(0xFF456F56),
    onBrandAccent = Color(0xFFFFFFFF),
    brandSoft = Color(0xFFE1EDE3),
    brandText = Color(0xFF2F563F),
    streakAccent = Color(0xFFB9751A),
    streakSoft = Color(0xFFF6E6C8),
    streakOnAccent = Color(0xFF3A2506),
    error = Color(0xFFB84337),
    errorSoft = Color(0xFFF6E1DD),
    onErrorSoft = Color(0xFF8E2F25),
    easy = ModePalette(
        accent = Color(0xFF456F56),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFE3EFE2),
        accentText = Color(0xFF355D45),
        glow = Color(0xFF8FBE9B),
        correct = Color(0xFF97C4A0),
        onCorrect = Color(0xFF173021),
        present = Color(0xFFE8CB7C),
        onPresent = Color(0xFF3A2D0C),
        absent = Color(0xFFB3B0BC),
        onAbsent = Color(0xFF2B2833),
        enter = Color(0xFF84B592),
        onEnter = Color(0xFF142B1B),
    ),
    medium = ModePalette(
        accent = Color(0xFFA6690E),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFF6E8C9),
        accentText = Color(0xFF7C5310),
        glow = Color(0xFFE8BD6C),
        correct = Color(0xFF97C4A0),
        onCorrect = Color(0xFF173021),
        present = Color(0xFFF0C56B),
        onPresent = Color(0xFF3A2B08),
        absent = Color(0xFFBDBAC2),
        onAbsent = Color(0xFF2E2B32),
        enter = Color(0xFFE9B95D),
        onEnter = Color(0xFF332507),
    ),
    hard = ModePalette(
        accent = Color(0xFFB84337),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFF4DDD8),
        accentText = Color(0xFF8E2F25),
        glow = Color(0xFFD6786B),
        correct = Color(0xFFC24B3F),
        onCorrect = Color(0xFFFFF7F3),
        present = Color(0xFFC9A27A),
        onPresent = Color(0xFF33200F),
        absent = Color(0xFF3E4350),
        onAbsent = Color(0xFFF2EFEA),
        enter = Color(0xFF3A3F4C),
        onEnter = Color(0xFFF7F4EF),
    ),
)

private val DarkTileColors = TileColors(
    isDark = true,
    backgroundTop = Color(0xFF181915),
    backgroundBottom = Color(0xFF11120F),
    surface = Color(0xFF20211C),
    surfaceMuted = Color(0xFF292A24),
    surfaceStrong = Color(0xFF32332C),
    border = Color(0xFF35362F),
    ink = Color(0xFFF3EFE6),
    inkMuted = Color(0xFFABA69A),
    inkFaint = Color(0xFF979288),
    tileEmpty = Color(0xFF262721),
    tileTyped = Color(0xFF2B2C26),
    tileTypedBorder = Color(0xFF5A5B51),
    keyboardTray = Color(0xFF1C1D18),
    keyBg = Color(0xFF2C2D27),
    keyBorder = Color(0xFF3C3D35),
    keyText = Color(0xFFF0ECE3),
    track = Color(0xFF35362F),
    scrim = Color(0xFF000000),
    scrimAlpha = 0.62f,
    brandAccent = Color(0xFF9CC7A7),
    onBrandAccent = Color(0xFF10231A),
    brandSoft = Color(0xFF23372B),
    brandText = Color(0xFFB9D9C0),
    streakAccent = Color(0xFFE9BC63),
    streakSoft = Color(0xFF3B3020),
    streakOnAccent = Color(0xFF2F2207),
    error = Color(0xFFF08376),
    errorSoft = Color(0xFF3C2522),
    onErrorSoft = Color(0xFFF5A198),
    easy = ModePalette(
        accent = Color(0xFF9CC7A7),
        onAccent = Color(0xFF10231A),
        accentSoft = Color(0xFF22362A),
        accentText = Color(0xFFB9D9C0),
        glow = Color(0xFF3F6B4F),
        correct = Color(0xFF4E7A5E),
        onCorrect = Color(0xFFF1F8F1),
        present = Color(0xFF7F6729),
        onPresent = Color(0xFFFFF2D3),
        absent = Color(0xFF4D4B57),
        onAbsent = Color(0xFFEAE7EF),
        enter = Color(0xFF9CC7A7),
        onEnter = Color(0xFF10231A),
    ),
    medium = ModePalette(
        accent = Color(0xFFE9BC63),
        onAccent = Color(0xFF2F2207),
        accentSoft = Color(0xFF3B3020),
        accentText = Color(0xFFF1CD84),
        glow = Color(0xFF7A622F),
        correct = Color(0xFF4E7A5E),
        onCorrect = Color(0xFFF1F8F1),
        present = Color(0xFF806829),
        onPresent = Color(0xFFFFF2D3),
        absent = Color(0xFF46454F),
        onAbsent = Color(0xFFEAE7EF),
        enter = Color(0xFFE9BC63),
        onEnter = Color(0xFF2F2207),
    ),
    hard = ModePalette(
        accent = Color(0xFFF08376),
        onAccent = Color(0xFF2F0F0B),
        accentSoft = Color(0xFF3C2522),
        accentText = Color(0xFFF5A198),
        glow = Color(0xFF7A3A33),
        correct = Color(0xFFB05247),
        onCorrect = Color(0xFFFFF6F2),
        present = Color(0xFF806345),
        onPresent = Color(0xFFFFF3E4),
        absent = Color(0xFF2E323C),
        onAbsent = Color(0xFFE6E3EA),
        enter = Color(0xFFDAD5CC),
        onEnter = Color(0xFF24262D),
    ),
)

val LocalTileColors = staticCompositionLocalOf { LightTileColors }

private fun figtree(
    size: Int,
    weight: FontWeight,
    lineHeight: Int,
    letterSpacing: Double = 0.0,
): TextStyle = TextStyle(
    fontFamily = Figtree,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

private val TilewiseTypography = Typography(
    displayLarge = figtree(44, FontWeight.ExtraBold, 50, -1.0),
    displayMedium = figtree(36, FontWeight.ExtraBold, 42, -0.5),
    displaySmall = figtree(30, FontWeight.ExtraBold, 36, -0.3),
    headlineLarge = figtree(28, FontWeight.ExtraBold, 34, -0.2),
    headlineMedium = figtree(24, FontWeight.ExtraBold, 30, -0.2),
    headlineSmall = figtree(21, FontWeight.ExtraBold, 27, -0.1),
    titleLarge = figtree(19, FontWeight.Bold, 25),
    titleMedium = figtree(16, FontWeight.SemiBold, 22),
    titleSmall = figtree(14, FontWeight.SemiBold, 20),
    bodyLarge = figtree(15, FontWeight.Normal, 22),
    bodyMedium = figtree(14, FontWeight.Normal, 20),
    bodySmall = figtree(12, FontWeight.Normal, 17),
    labelLarge = figtree(14, FontWeight.SemiBold, 18),
    labelMedium = figtree(12, FontWeight.SemiBold, 16, 0.3),
    labelSmall = figtree(11, FontWeight.SemiBold, 14, 0.6),
)

@Composable
fun resolveDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun TilewiseTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkTileColors else LightTileColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.brandAccent,
            onPrimary = colors.onBrandAccent,
            background = colors.backgroundBottom,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.inkMuted,
            outline = colors.border,
            error = colors.error,
        )
    } else {
        lightColorScheme(
            primary = colors.brandAccent,
            onPrimary = colors.onBrandAccent,
            background = colors.backgroundBottom,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.inkMuted,
            outline = colors.border,
            error = colors.error,
        )
    }
    CompositionLocalProvider(LocalTileColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = TilewiseTypography, content = content)
    }
}
