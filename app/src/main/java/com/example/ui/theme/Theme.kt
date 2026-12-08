package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SkyAccentDark,
    onPrimary = DarkBg,
    primaryContainer = DeepBlue,
    onPrimaryContainer = LightIceText,
    secondary = BrightAzure,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = LightIceText,
    background = DarkBg,
    onBackground = LightIceText,
    surface = DarkSurface,
    onSurface = LightIceText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = SkyBlueBorder,
    outline = MutedBlueOutline,
    error = AlertRed,
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = DeepBlue,
    secondary = BrightAzure,
    onSecondary = PureWhite,
    secondaryContainer = SkyBlueCard,
    onSecondaryContainer = NavyText,
    tertiary = DeepBlue,
    onTertiary = PureWhite,
    background = IceBackground,
    onBackground = NavyText,
    surface = PureWhite,
    onSurface = NavyText,
    surfaceVariant = SkyBlueCard,
    onSurfaceVariant = SlateBlueText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SkyBlueCard,
    surfaceContainer = SkyBlueSoft,
    surfaceContainerHigh = SkyBlueBorder,
    outline = MutedBlueOutline,
    outlineVariant = SkyBlueBorder,
    error = AlertRed,
    onError = PureWhite,
    errorContainer = AlertRedBg,
    onErrorContainer = AlertRed,
)

@Composable
fun Z407RemoteTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
