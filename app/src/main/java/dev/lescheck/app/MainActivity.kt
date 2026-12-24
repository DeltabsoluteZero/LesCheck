package dev.lescheck.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.lescheck.app.ui.screens.DashboardScreen
import dev.lescheck.app.ui.theme.LesCheckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LesCheckTheme {
                DashboardScreen()
            }
        }
    }
}
