package ru.shpargalka.grade8.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

private val FallbackDarkGraphiteScheme = darkColorScheme(
    primary = FallbackPrimary,
    onPrimary = FallbackOnPrimary,
    primaryContainer = FallbackPrimaryContainer,
    onPrimaryContainer = FallbackOnPrimaryContainer,
    secondary = FallbackSecondary,
    onSecondary = FallbackOnSecondary,
    secondaryContainer = FallbackSecondaryContainer,
    onSecondaryContainer = FallbackOnSecondaryContainer,
    tertiary = FallbackTertiary,
    onTertiary = FallbackOnTertiary,
    tertiaryContainer = FallbackTertiaryContainer,
    onTertiaryContainer = FallbackOnTertiaryContainer,
    background = GraphiteBackground,
    onBackground = FallbackOnSurface,
    surface = GraphiteBackground,
    onSurface = FallbackOnSurface,
    surfaceVariant = GraphiteInactivePill,
    onSurfaceVariant = FallbackOnSurfaceVariant,
    surfaceContainerLowest = GraphiteIconBackground,
    surfaceContainerLow = GraphiteCardBase,
    surfaceContainer = GraphiteInactivePill,
    surfaceContainerHigh = GraphiteSurfaceHigh,
    surfaceContainerHighest = GraphiteSurfaceHighest,
    outline = FallbackOutline,
    outlineVariant = FallbackOutlineVariant,
    error = FallbackError,
    onError = FallbackOnError,
    errorContainer = FallbackErrorContainer,
    onErrorContainer = FallbackOnErrorContainer
)

/**
 * Mutes Material You dynamic dark colors onto deep tinted graphite anchors (#111113 / #1C1C1F)
 * so cards and accents stay calm, refined, and free of acid/neon tones regardless of wallpaper.
 */
private fun ColorScheme.toMutedGraphiteDynamic(): ColorScheme {
    val mutedCardSurface = surfaceContainerLow
        .copy(alpha = 0.85f)
        .compositeOver(GraphiteCardBase)
        .let { lerp(GraphiteCardBase, it, 0.55f) }

    val mutedContainer = lerp(GraphiteInactivePill, surfaceContainer, 0.30f)
    val mutedContainerHigh = lerp(GraphiteSurfaceHigh, surfaceContainerHigh, 0.35f)
    val mutedContainerHighest = lerp(GraphiteSurfaceHighest, surfaceContainerHighest, 0.35f)

    // Keep wallpaper hue recognizable while preventing overly saturated neon tints
    val softPrimary = lerp(primary, Color(0xFFDCE0E8), 0.22f)
    val softSecondaryContainer = lerp(GraphiteSurfaceHigh, secondaryContainer, 0.58f)
    val softTertiaryContainer = lerp(GraphiteSurfaceHigh, tertiaryContainer, 0.62f)
    val softOutlineVariant = lerp(FallbackOutlineVariant, outlineVariant, 0.45f)

    return copy(
        primary = softPrimary,
        onPrimary = onPrimary,
        primaryContainer = lerp(GraphiteSurfaceHigh, primaryContainer, 0.55f),
        onPrimaryContainer = onPrimaryContainer,
        secondary = lerp(secondary, Color(0xFFC5CAD4), 0.22f),
        secondaryContainer = softSecondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = lerp(tertiary, Color(0xFFE0C8AE), 0.18f),
        tertiaryContainer = softTertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = GraphiteBackground,
        surface = GraphiteBackground,
        onBackground = Color(0xFFEAEAEF),
        onSurface = Color(0xFFEAEAEF),
        onSurfaceVariant = lerp(FallbackOnSurfaceVariant, onSurfaceVariant, 0.35f),
        surfaceContainerLowest = GraphiteIconBackground,
        surfaceContainerLow = mutedCardSurface,
        surfaceContainer = mutedContainer,
        surfaceContainerHigh = mutedContainerHigh,
        surfaceContainerHighest = mutedContainerHighest,
        outlineVariant = softOutlineVariant
    )
}

@Composable
fun YouStudyTheme(
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current).toMutedGraphiteDynamic()
    } else {
        FallbackDarkGraphiteScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = YouStudyTypography,
        content = content
    )
}
