package com.legal.aichatbot.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.legal.aichatbot.domain.model.ThemeMode

@Immutable
data class LegalExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val userBubble: Color,
    val onUserBubble: Color,
    val botBubble: Color,
    val onBotBubble: Color,
    val disclaimerBg: Color,
    val disclaimerText: Color
)

private val LightExtendedColors = LegalExtendedColors(
    success = SuccessLight,
    successContainer = SuccessContainerLight,
    warning = WarningLight,
    warningContainer = WarningContainerLight,
    userBubble = LegalPrimaryLight,
    onUserBubble = Color.White,
    botBubble = Color(0xFFFFFFFF),
    onBotBubble = LegalOnSurfaceLight,
    disclaimerBg = Color(0xFFEEEFFD),
    disclaimerText = Color(0xFF3E4266)
)

private val DarkExtendedColors = LegalExtendedColors(
    success = SuccessDark,
    successContainer = SuccessContainerDark,
    warning = WarningDark,
    warningContainer = WarningContainerDark,
    userBubble = Color(0xFF4742B8),
    onUserBubble = Color.White,
    botBubble = Color(0xFF1E2233),
    onBotBubble = LegalOnSurfaceDark,
    disclaimerBg = Color(0xFF1D2033),
    disclaimerText = Color(0xFFB7BCD6)
)

val LocalLegalColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = LegalPrimaryDark,
    onPrimary = LegalOnPrimaryDark,
    primaryContainer = LegalPrimaryContainerDark,
    onPrimaryContainer = LegalOnPrimaryContainerDark,
    secondary = LegalSecondaryDark,
    onSecondary = LegalOnSecondaryDark,
    secondaryContainer = LegalSecondaryContainerDark,
    onSecondaryContainer = LegalOnSecondaryContainerDark,
    tertiary = LegalTertiaryDark,
    onTertiary = LegalOnTertiaryDark,
    tertiaryContainer = LegalTertiaryContainerDark,
    onTertiaryContainer = LegalOnTertiaryContainerDark,
    background = LegalBackgroundDark,
    onBackground = LegalOnBackgroundDark,
    surface = LegalSurfaceDark,
    onSurface = LegalOnSurfaceDark,
    surfaceVariant = LegalSurfaceVariantDark,
    onSurfaceVariant = LegalOnSurfaceVariantDark,
    outline = LegalOutlineDark,
    outlineVariant = LegalOutlineVariantDark,
    error = LegalErrorDark,
    onError = LegalOnErrorDark,
    errorContainer = LegalErrorContainerDark,
    onErrorContainer = LegalOnErrorContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = LegalPrimaryLight,
    onPrimary = LegalOnPrimaryLight,
    primaryContainer = LegalPrimaryContainerLight,
    onPrimaryContainer = LegalOnPrimaryContainerLight,
    secondary = LegalSecondaryLight,
    onSecondary = LegalOnSecondaryLight,
    secondaryContainer = LegalSecondaryContainerLight,
    onSecondaryContainer = LegalOnSecondaryContainerLight,
    tertiary = LegalTertiaryLight,
    onTertiary = LegalOnTertiaryLight,
    tertiaryContainer = LegalTertiaryContainerLight,
    onTertiaryContainer = LegalOnTertiaryContainerLight,
    background = LegalBackgroundLight,
    onBackground = LegalOnBackgroundLight,
    surface = LegalSurfaceLight,
    onSurface = LegalOnSurfaceLight,
    surfaceVariant = LegalSurfaceVariantLight,
    onSurfaceVariant = LegalOnSurfaceVariantLight,
    outline = LegalOutlineLight,
    outlineVariant = LegalOutlineVariantLight,
    error = LegalErrorLight,
    onError = LegalOnErrorLight,
    errorContainer = LegalErrorContainerLight,
    onErrorContainer = LegalOnErrorContainerLight
)

@Composable
fun LegalAIChatbotTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.surface.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDarkTheme
            controller.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    CompositionLocalProvider(LocalLegalColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LegalTypography,
            content = content
        )
    }
}
