package com.vybroq.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Violet = Color(0xFF7B3FF2)
val Blue = Color(0xFF22C7FF)
private val Dark = darkColorScheme(primary = Color(0xFFB294FF), secondary = Blue,
    background = Color(0xFF060818), surface = Color(0xFF060818), surfaceContainerHighest = Color(0xFF141A38))
private val Light = lightColorScheme(primary = Violet, secondary = Color(0xFF006C91))

@Composable
fun VybroqTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
