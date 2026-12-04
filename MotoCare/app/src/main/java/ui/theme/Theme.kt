package com.example.motocare.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MotoColors = lightColorScheme(
    primary = Brand,
    onPrimary = White,
    secondary = Brand,
    background = Bg,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Bg,
    outline = Line,
    error = Red
)

// Không dùng dynamicColor để app luôn giữ đúng màu cam của MotoCare
@Composable
fun MotoCareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MotoColors,
        typography = Typography,
        content = content
    )
}
