package dz.oran.ilham.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Emerald = Color(0xFF0B3D2E)
private val Gold = Color(0xFFC9A227)
private val Sand = Color(0xFFF7F3EA)

private val LightColors = lightColorScheme(
    primary = Emerald,
    onPrimary = Color.White,
    secondary = Gold,
    onSecondary = Color(0xFF201A00),
    background = Sand,
    surface = Color(0xFFFFFCF5),
    onSurface = Color(0xFF17251F),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF83D5B4),
    onPrimary = Color(0xFF003829),
    secondary = Gold,
    onSecondary = Color(0xFF241D00),
    background = Color(0xFF101914),
    surface = Color(0xFF17231D),
    onSurface = Color(0xFFE2EEE7),
)

@Composable
fun IlhamTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
