package dev.lescheck.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF80DEEA),
    secondary = Color(0xFFA5D6A7),
    tertiary = Color(0xFFCE93D8),
    background = Color(0xFF0B1215),
    surface = Color(0xFF121B20)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF00677A),
    secondary = Color(0xFF2E6B3E),
    tertiary = Color(0xFF6B4A8C),
    background = Color(0xFFF4FAFC),
    surface = Color(0xFFFFFFFF)
)

@Composable
fun LesCheckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
