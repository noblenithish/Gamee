package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RoadTripDarkColorScheme = darkColorScheme(
    primary = SunsetAmber,
    onPrimary = MidnightAsphalt,
    primaryContainer = TerracottaRust,
    onPrimaryContainer = WarmCream,
    secondary = PineSage,
    onSecondary = MidnightAsphalt,
    secondaryContainer = DeepEvergreen,
    onSecondaryContainer = WarmCream,
    tertiary = CoastalSlate,
    onTertiary = MidnightAsphalt,
    background = MidnightAsphalt,
    onBackground = WarmCream,
    surface = DashboardCharcoal,
    onSurface = WarmCream,
    surfaceVariant = TwilightBlue,
    onSurfaceVariant = MutedSand,
    error = WarmRoseAlert,
    onError = MidnightAsphalt,
    outline = MutedSand.copy(alpha = 0.35f)
)

@Composable
fun TheLastMileTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoadTripDarkColorScheme,
        typography = Typography,
        content = content
    )
}
