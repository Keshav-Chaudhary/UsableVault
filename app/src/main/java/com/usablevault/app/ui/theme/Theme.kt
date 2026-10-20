package com.usablevault.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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
    darkTheme: Boolean = isSystemInDarkTheme(),
    isOledMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isOledMode -> UsableVaultOledColorScheme
        darkTheme -> UsableVaultDarkColorScheme
        else -> UsableVaultDarkColorScheme // Force dark theme by default for secure vault aesthetic
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
