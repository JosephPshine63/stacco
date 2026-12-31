package dev.detoxz.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Un solo accento (albicocca) per ciò che si può toccare; il verde indica solo "protezione attiva".
private val Dark = darkColorScheme(
    primary = Color(0xFFFFB38A),
    onPrimary = Color(0xFF4A1E05),
    primaryContainer = Color(0xFF3A2A21),
    onPrimaryContainer = Color(0xFFFFDCC9),
    secondaryContainer = Color(0xFF3A2A21),
    onSecondaryContainer = Color(0xFFFFDCC9),
    tertiary = Color(0xFF8FD6B4),
    background = Color(0xFF0D1718),
    onBackground = Color(0xFFE6EDEB),
    surface = Color(0xFF0D1718),
    onSurface = Color(0xFFE6EDEB),
    surfaceContainer = Color(0xFF162324),
    surfaceVariant = Color(0xFF263637),
    onSurfaceVariant = Color(0xFFA9B9B7),
    outline = Color(0xFF7F908E),
    outlineVariant = Color(0xFF2C3D3E),
)

private val Light = lightColorScheme(
    primary = Color(0xFF9A4520),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE6DA),
    onPrimaryContainer = Color(0xFF4A1E05),
    secondaryContainer = Color(0xFFFFE6DA),
    onSecondaryContainer = Color(0xFF4A1E05),
    tertiary = Color(0xFF1F6B4B),
    background = Color(0xFFF1F6F4),
    onBackground = Color(0xFF122021),
    surface = Color(0xFFF1F6F4),
    onSurface = Color(0xFF122021),
    surfaceContainer = Color.White,
    surfaceVariant = Color(0xFFDCE6E3),
    onSurfaceVariant = Color(0xFF4A5C5A),
    outline = Color(0xFF6D7F7D),
    outlineVariant = Color(0xFFD3DEDB),
)

@Composable
fun DetoxzTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
