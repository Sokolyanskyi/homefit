package com.homefit.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Фактическая тёмная тема приложения (а не системная): нужна токенам вне
 * MaterialTheme, которые раньше смотрели на isSystemInDarkTheme() и
 * расходились с выбранной пользователем темой.
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Фигуры M3 выровнены на токены Fit: card 24, hero 28, cardSmall 16.
 */
private val FitShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Мягкое перетекание цветов при смене темы: MaterialTheme получает схему,
 * у которой каждый цвет анимируется к целевому значению.
 */
@Composable
private fun animatedScheme(target: ColorScheme): ColorScheme {
    @Composable
    fun c(get: ColorScheme.() -> Color) = animateColorAsState(target.get(), label = "themeColor").value
    return target.copy(
        primary = c { primary },
        onPrimary = c { onPrimary },
        primaryContainer = c { primaryContainer },
        onPrimaryContainer = c { onPrimaryContainer },
        secondary = c { secondary },
        onSecondary = c { onSecondary },
        secondaryContainer = c { secondaryContainer },
        onSecondaryContainer = c { onSecondaryContainer },
        tertiary = c { tertiary },
        onTertiary = c { onTertiary },
        tertiaryContainer = c { tertiaryContainer },
        onTertiaryContainer = c { onTertiaryContainer },
        background = c { background },
        onBackground = c { onBackground },
        surface = c { surface },
        onSurface = c { onSurface },
        surfaceVariant = c { surfaceVariant },
        onSurfaceVariant = c { onSurfaceVariant },
        surfaceContainerLowest = c { surfaceContainerLowest },
        surfaceContainerLow = c { surfaceContainerLow },
        surfaceContainer = c { surfaceContainer },
        surfaceContainerHigh = c { surfaceContainerHigh },
        surfaceContainerHighest = c { surfaceContainerHighest },
        surfaceDim = c { surfaceDim },
        surfaceBright = c { surfaceBright },
        outline = c { outline },
        outlineVariant = c { outlineVariant },
        inverseSurface = c { inverseSurface },
        inverseOnSurface = c { inverseOnSurface },
        error = c { error },
        onError = c { onError },
    )
}

@Composable
fun HomeFitTheme(
    themeId: String = Themes.DEFAULT_ID,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val theme = Themes.byId(themeId)
    val scheme = if (darkTheme) theme.dark else theme.light
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = animatedScheme(scheme),
            typography = fitTypography(),
            shapes = FitShapes,
            content = content,
        )
    }
}
