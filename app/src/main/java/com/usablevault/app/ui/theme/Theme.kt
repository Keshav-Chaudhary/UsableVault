package com.usablevault.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.usablevault.app.ui.security.AppearanceMode

val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun <T> usableVaultTween(
    durationMillis: Int = 200,
    easing: Easing = FastOutSlowInEasing
): FiniteAnimationSpec<T> {
    val reduceMotion = LocalReduceMotion.current
    return if (reduceMotion) snap() else tween(durationMillis = durationMillis, easing = easing)
}

private val UsableVaultDarkColorScheme = darkColorScheme(
    primary = LavenderPrimaryDark,
    onPrimary = Color(0xFF121824),
    primaryContainer = Color(0xFF381E72),
    onPrimaryContainer = Color(0xFFE8DEF8),
    secondary = LavenderAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2A1B4E),
    onSecondaryContainer = Color(0xFFE8DEF8),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = DangerRedDark,
    onError = Color.White
)

private val UsableVaultOledColorScheme = darkColorScheme(
    primary = LavenderPrimaryDark,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF381E72),
    onPrimaryContainer = Color(0xFFE8DEF8),
    secondary = LavenderAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2A1B4E),
    onSecondaryContainer = Color(0xFFE8DEF8),
    background = OledBackground,
    onBackground = DarkTextPrimary,
    surface = OledSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = OledSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = DangerRedDark,
    onError = Color.White
)

val UsableVaultVioletColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E1F5E),
    onPrimaryContainer = VioletOnSurface,
    secondary = VioletSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E2962),
    onSecondaryContainer = VioletOnSurface,
    background = VioletBackground,
    onBackground = VioletOnSurface,
    surface = VioletSurface,
    onSurface = VioletOnSurface,
    surfaceVariant = VioletCardSurface,
    onSurfaceVariant = VioletOnSurfaceVariant,
    outline = VioletBorder,
    error = DangerRedDark,
    onError = Color.White
)

private val UsableVaultLightColorScheme = lightColorScheme(
    primary = LavenderPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E5F5),
    onPrimaryContainer = Color(0xFF4A148C),
    secondary = LavenderAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE7F6),
    onSecondaryContainer = Color(0xFF311B92),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = DangerRedLight,
    onError = Color.White
)

@Composable
fun UsableVaultTheme(
    appearanceMode: AppearanceMode = AppearanceMode.OLED_MIDNIGHT,
    textScale: Float = 1.0f,
    reduceMotion: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    isOledMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val isDark = when (appearanceMode) {
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK, AppearanceMode.OLED_MIDNIGHT, AppearanceMode.VIOLET_AURORA -> true
                AppearanceMode.SYSTEM -> darkTheme
            }
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> when (appearanceMode) {
            AppearanceMode.LIGHT -> UsableVaultLightColorScheme
            AppearanceMode.DARK -> UsableVaultDarkColorScheme
            AppearanceMode.OLED_MIDNIGHT -> UsableVaultOledColorScheme
            AppearanceMode.VIOLET_AURORA -> UsableVaultVioletColorScheme
            AppearanceMode.SYSTEM -> if (darkTheme) UsableVaultDarkColorScheme else UsableVaultLightColorScheme
        }
    }

    val currentDensity = LocalDensity.current
    val customDensity = androidx.compose.ui.unit.Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * textScale
    )

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun UsableVaultTheme(
    appearanceMode: String,
    textScale: Float = 1.0f,
    reduceMotion: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    isOledMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    UsableVaultTheme(
        appearanceMode = AppearanceMode.fromDisplayName(appearanceMode),
        textScale = textScale,
        reduceMotion = reduceMotion,
        darkTheme = darkTheme,
        isOledMode = isOledMode,
        dynamicColor = dynamicColor,
        content = content
    )
}
