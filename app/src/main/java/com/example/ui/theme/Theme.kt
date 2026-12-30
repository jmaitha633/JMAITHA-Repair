package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class LabSemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val terminalBg: Color,
    val terminalText: Color,
    val hairline: Color
)

private val DarkLabColors = LabSemanticColors(
    success = EmeraldOk,
    successContainer = EmeraldContainerDark,
    onSuccessContainer = EmeraldOnContainerDark,
    warning = AmberWarning,
    warningContainer = AmberContainerDark,
    onWarningContainer = AmberOnContainerDark,
    info = CobaltSecondary,
    infoContainer = CobaltContainerDark,
    onInfoContainer = CobaltOnContainerDark,
    danger = CrimsonError,
    dangerContainer = CrimsonContainerDark,
    onDangerContainer = CrimsonOnContainerDark,
    terminalBg = Color(0xFF070C16),
    terminalText = Color(0xFF7AF2EB),
    hairline = SlateBorder
)

private val LightLabColors = LabSemanticColors(
    success = EmeraldOkLight,
    successContainer = EmeraldContainerLight,
    onSuccessContainer = Color(0xFF064E3B),
    warning = AmberWarningLight,
    warningContainer = AmberContainerLight,
    onWarningContainer = Color(0xFF78350F),
    info = CobaltSecondaryLight,
    infoContainer = CobaltContainerLight,
    onInfoContainer = CobaltOnContainerLight,
    danger = CrimsonErrorLight,
    dangerContainer = CrimsonContainerLight,
    onDangerContainer = Color(0xFF7F1D1D),
    terminalBg = Color(0xFF0F172A),
    terminalText = Color(0xFF5EEAD4),
    hairline = LightBorder
)

val LocalLabColors = staticCompositionLocalOf { DarkLabColors }

private val DarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = Color(0xFF032120),
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = CyanOnContainerDark,
    secondary = CobaltSecondary,
    onSecondary = Color(0xFF061B38),
    secondaryContainer = CobaltContainerDark,
    onSecondaryContainer = CobaltOnContainerDark,
    tertiary = AmberWarning,
    onTertiary = Color(0xFF2E1C00),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberOnContainerDark,
    background = SlateVoid,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = SlateVoid,
    surfaceContainerLow = SlateDeep,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SlateSurfaceHighest,
    outline = SlateBorder,
    outlineVariant = SlateBorderSubtle,
    error = CrimsonError,
    onError = Color(0xFFFFFFFF),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonOnContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = CobaltSecondaryLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = CobaltContainerLight,
    onSecondaryContainer = CobaltOnContainerLight,
    tertiary = AmberWarningLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceHigh,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = CrimsonErrorLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

val LabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun JmaithaRepairTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val labColors = if (darkTheme) DarkLabColors else LightLabColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLabColors provides labColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LabShapes,
            content = content
        )
    }
}
