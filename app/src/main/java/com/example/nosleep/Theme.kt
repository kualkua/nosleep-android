package com.example.nosleep

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** App palette: dark, so it does not dazzle the driver at night. */
object C {
    val bg = Color(0xFF0B0E13)
    val black = Color(0xFF05070A)
    val surface = Color(0xFF151A22)
    val border = Color(0xFF232B36)
    val text = Color(0xFFF2F5F9)
    val muted = Color(0xFF9AA6B5)
    val green = Color(0xFF34D399)
    val onGreen = Color(0xFF04130C)
    val amber = Color(0xFFFBBF24)
    val onAmber = Color(0xFF1A1203)
    val amberBg = Color(0xFF1A1405)
    val amberBorder = Color(0xFF4A3A0A)
    val greenBg = Color(0xFF10231C)
    val greenBorder = Color(0xFF1F5A45)
}

@Composable
fun NoSleepTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = C.bg,
            surface = C.surface,
            primary = C.green,
            onPrimary = C.onGreen,
            onBackground = C.text,
            onSurface = C.text,
        ),
        content = content,
    )
}
