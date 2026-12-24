package dev.lescheck.app.data.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true
)

class ThemeManager(context: Context) {
    private val prefs = context.getSharedPreferences("lescheck_theme", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<ThemeSettings> = _state

    private fun load(): ThemeSettings {
        val modeName = prefs.getString("mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val mode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
        val dynamic = prefs.getBoolean("dynamic", true)
        return ThemeSettings(mode, dynamic)
    }

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString("mode", mode.name).apply()
        _state.value = _state.value.copy(mode = mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic", enabled).apply()
        _state.value = _state.value.copy(dynamicColor = enabled)
    }
}
