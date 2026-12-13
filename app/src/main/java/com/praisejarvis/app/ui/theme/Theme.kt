package com.praisejarvis.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PraiseDarkScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = JarvisBlack,
    primaryContainer = JarvisPanel,
    onPrimaryContainer = ArcCyanSoft,
    secondary = ArcGold,
    onSecondary = JarvisBlack,
    background = JarvisBlack,
    onBackground = TextPrimary,
    surface = JarvisBlackRaised,
    onSurface = TextPrimary,
    surfaceVariant = JarvisPanel,
    onSurfaceVariant = TextSecondary,
    outline = JarvisPanelBorder,
    error = StatusOffline,
    onError = Color.White
)

@Composable
fun PraiseJarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PraiseDarkScheme,
        typography = PraiseTypography,
        content = content
    )
}
