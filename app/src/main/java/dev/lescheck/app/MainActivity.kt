package dev.lescheck.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.lescheck.app.data.theme.ThemeManager
import dev.lescheck.app.data.theme.ThemeMode
import dev.lescheck.app.ui.screens.DashboardScreen
import dev.lescheck.app.ui.theme.LesCheckTheme
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themeManager = GlobalContext.get().get<ThemeManager>()
        setContent {
            val settings by themeManager.state.collectAsState()
            val darkTheme = when (settings.mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LesCheckTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
                DashboardScreen()
            }
        }
    }
}
