package dev.abuhurairah.profitmeter.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Truck-art inspired palette: deep green, saffron gold, cream, with mint and vermilion as signals. */
object Brand {
    val Ink = Color(0xFF0A1A14)
    val Panel = Color(0xFF12281F)
    val PanelHigh = Color(0xFF1A372B)
    val Green = Color(0xFF0B4A3A)
    val Cream = Color(0xFFFFF4D6)
    val Gold = Color(0xFFFFB81C)
    val Mint = Color(0xFF4FE08A)
    val Vermilion = Color(0xFFFF6B5A)
    val Muted = Color(0xFF9DB5A8)
}

@Composable
fun ProfitMeterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Brand.Gold,
            onPrimary = Brand.Ink,
            secondary = Brand.Mint,
            onSecondary = Brand.Ink,
            secondaryContainer = Brand.PanelHigh,
            onSecondaryContainer = Brand.Cream,
            background = Brand.Ink,
            onBackground = Brand.Cream,
            surface = Brand.Panel,
            onSurface = Brand.Cream,
            surfaceVariant = Brand.PanelHigh,
            onSurfaceVariant = Brand.Muted,
            outline = Brand.Muted,
            error = Brand.Vermilion,
        ),
        content = content,
    )
}
