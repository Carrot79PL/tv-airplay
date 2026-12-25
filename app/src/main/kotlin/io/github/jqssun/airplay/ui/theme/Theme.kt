package io.github.jqssun.airplay.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import io.github.jqssun.airplay.ui.Inter

private val Colors = darkColorScheme(
    primary = Color.White, onPrimary = Color(0xFF1C1C1E), secondary = Color.White,
    surface = Color(0xFF242429), surfaceContainer = Color(0xFF242429), surfaceContainerHigh = Color(0xFF2C2C31),
    background = Color.Black, onSurface = Color.White, onBackground = Color.White,
)
private val Type = Typography().run {
    copy(
        titleMedium = titleMedium.copy(fontFamily = Inter), titleLarge = titleLarge.copy(fontFamily = Inter),
        bodyLarge = bodyLarge.copy(fontFamily = Inter), bodyMedium = bodyMedium.copy(fontFamily = Inter),
        bodySmall = bodySmall.copy(fontFamily = Inter), labelLarge = labelLarge.copy(fontFamily = Inter),
        headlineMedium = headlineMedium.copy(fontFamily = Inter),
    )
}

@Composable
fun AirPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Inter), content = content)
    }
}
