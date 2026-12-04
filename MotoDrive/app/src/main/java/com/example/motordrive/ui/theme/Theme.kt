package com.example.motordrive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Blue = Color(0xFF1565D8)
val BlueLight = Color(0xFFE6F0FD)
val Orange = Color(0xFFF07C1B)
val OrangeLight = Color(0xFFFFEBDC)
val Green = Color(0xFF1FA463)
val GreenLight = Color(0xFFE0F5EA)
val Bg = Color(0xFFF4F6FB)
val TextDark = Color(0xFF111A2E)
val TextGray = Color(0xFF6B7488)
val Divider = Color(0xFFE8EBF2)
val RedLight = Color(0xFFFFEAE5)
val Red = Color(0xFFD9442B)

@Composable
fun MotorDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue,
            background = Bg,
            surface = Color.White,
            onSurface = TextDark
        ),
        content = content
    )
}
