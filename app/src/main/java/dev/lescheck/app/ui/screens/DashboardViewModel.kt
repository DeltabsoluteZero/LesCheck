package dev.lescheck.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lescheck.app.data.device.DashboardSnapshot
import dev.lescheck.app.data.device.DeviceInfoRepository
import dev.lescheck.app.data.discord.DiscordPresenceManager
import dev.lescheck.app.data.discord.DiscordState
import dev.lescheck.app.data.theme.ThemeManager
import dev.lescheck.app.data.theme.ThemeMode
import dev.lescheck.app.data.theme.ThemeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardViewModel(
    private val deviceRepo: DeviceInfoRepository,
    private val discord: DiscordPresenceManager,
    private val themeManager: ThemeManager
) : ViewModel() {

    private val _snapshot = MutableStateFlow<DashboardSnapshot?>(null)
    val snapshot: StateFlow<DashboardSnapshot?> = _snapshot

    val discordState: StateFlow<DiscordState> = discord.state
    val themeState: StateFlow<ThemeSettings> = themeManager.state

    init {
        viewModelScope.launch {
            while (isActive) {
                val snap = withContext(Dispatchers.IO) { deviceRepo.snapshot() }
                _snapshot.value = snap

                val ds = discord.state.value
                if (ds.autoSync && ds.webhookUrl.isNotBlank()) {
                    discord.sendEmbed(snap.toDiscordEmbedJson(), snap.toReportText())
                }
                if (ds.tempAlertEnabled && ds.webhookUrl.isNotBlank()) {
                    val temp = snap.batteryTempC.valueOrNull()
                    if (temp != null && temp >= ds.tempThresholdC) {
                        discord.sendTempAlert(
                            snap.deviceModel.valueOrNull() ?: "Android device",
                            temp,
                            ds.tempThresholdC
                        )
                    }
                }
                delay(5000)
            }
        }
    }

    fun setDiscordEnabled(v: Boolean) = discord.setEnabled(v)
    fun setWebhookUrl(v: String) = discord.setWebhookUrl(v)
    fun setAutoSync(v: Boolean) = discord.setAutoSync(v)
    fun setTempAlertEnabled(v: Boolean) = discord.setTempAlertEnabled(v)
    fun setTempThreshold(v: Float) = discord.setTempThreshold(v)
    fun setApplicationId(v: String) = discord.setApplicationId(v)
    fun setActivity(v: String) = discord.setActivity(v)

    fun setThemeMode(mode: ThemeMode) = themeManager.setMode(mode)
    fun setDynamicColor(enabled: Boolean) = themeManager.setDynamicColor(enabled)

    fun sendWebhookNow() {
        viewModelScope.launch {
            val snap = _snapshot.value ?: withContext(Dispatchers.IO) { deviceRepo.snapshot() }
                .also { _snapshot.value = it }
            discord.sendEmbed(snap.toDiscordEmbedJson(), snap.toReportText())
        }
    }

    fun shareReportText(): String = _snapshot.value?.toReportText() ?: "LesCheck report loading…"
    fun shareJsonText(): String = _snapshot.value?.toJsonString() ?: "{}"

    override fun onCleared() {
        discord.destroy()
        super.onCleared()
    }
}
