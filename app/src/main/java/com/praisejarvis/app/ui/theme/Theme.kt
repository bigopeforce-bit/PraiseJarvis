package com.praisejarvis.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JarvisColors = darkColorScheme(
    primary = JarvisCyan,
    secondary = JarvisGold,
    background = JarvisNight,
    surface = JarvisNight
)

@Composable
fun PraiseJarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = JarvisColors, content = content)
}
