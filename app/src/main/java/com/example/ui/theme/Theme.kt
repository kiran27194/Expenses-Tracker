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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class LedgerExtendedColors(
    val inward: Color,
    val inwardContainer: Color,
    val onInwardContainer: Color,
    val outward: Color,
    val outwardContainer: Color,
    val onOutwardContainer: Color,
    val proofAmber: Color,
    val proofAmberContainer: Color
)

private val LightExtendedColors = LedgerExtendedColors(
    inward = InwardEmeraldLight,
    inwardContainer = InwardContainerLight,
    onInwardContainer = OnInwardContainerLight,
    outward = OutwardCoralLight,
    outwardContainer = OutwardContainerLight,
    onOutwardContainer = OnOutwardContainerLight,
    proofAmber = AmberProof,
    proofAmberContainer = AmberProofContainer
)

private val DarkExtendedColors = LedgerExtendedColors(
    inward = InwardEmeraldDark,
    inwardContainer = InwardContainerDark,
    onInwardContainer = OnInwardContainerDark,
    outward = OutwardCoralDark,
    outwardContainer = OutwardContainerDark,
    onOutwardContainer = OnOutwardContainerDark,
    proofAmber = AmberProofDark,
    proofAmberContainer = AmberProofContainerDark
)

val LocalLedgerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = OnTealPrimaryLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = OnTealContainerLight,
    secondary = InwardEmeraldLight,
    onSecondary = OnInwardEmeraldLight,
    secondaryContainer = InwardContainerLight,
    onSecondaryContainer = OnInwardContainerLight,
    tertiary = OutwardCoralLight,
    onTertiary = OnOutwardCoralLight,
    tertiaryContainer = OutwardContainerLight,
    onTertiaryContainer = OnOutwardContainerLight,
    background = PaperBackgroundLight,
    onBackground = InkOnBackgroundLight,
    surface = CardSurfaceLight,
    onSurface = InkOnBackgroundLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceContainerLowest = CardSurfaceLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    error = ErrorRedLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = OnTealPrimaryDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = OnTealContainerDark,
    secondary = InwardEmeraldDark,
    onSecondary = OnInwardEmeraldDark,
    secondaryContainer = InwardContainerDark,
    onSecondaryContainer = OnInwardContainerDark,
    tertiary = OutwardCoralDark,
    onTertiary = OnOutwardCoralDark,
    tertiaryContainer = OutwardContainerDark,
    onTertiaryContainer = OnOutwardContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = InkOnBackgroundDark,
    surface = CardSurfaceDark,
    onSurface = InkOnBackgroundDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceContainerLowest = CardSurfaceDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    error = ErrorRedDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LedgerFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLedgerColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
