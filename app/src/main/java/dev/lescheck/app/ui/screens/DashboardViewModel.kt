package dev.lescheck.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lescheck.app.data.device.DashboardSnapshot
import dev.lescheck.app.data.device.DeviceInfoRepository
import dev.lescheck.app.data.discord.DiscordPresenceManager
import dev.lescheck.app.data.discord.DiscordState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val deviceRepo: DeviceInfoRepository,
    private val discord: DiscordPresenceManager
) : ViewModel() {

    private val _snapshot = MutableStateFlow(deviceRepo.snapshot())
    val snapshot: StateFlow<DashboardSnapshot> = _snapshot

    val discordState: StateFlow<DiscordState> = discord.state

    init {
        viewModelScope.launch {
            while (isActive) {
                _snapshot.value = deviceRepo.snapshot()
                if (discord.state.value.autoSync && discord.state.value.webhookUrl.isNotBlank()) {
                    discord.sendToWebhook(_snapshot.value.toDiscordReport())
                }
                delay(8000)
            }
        }
    }

    fun setDiscordEnabled(v: Boolean) = discord.setEnabled(v)
    fun setWebhookUrl(v: String) = discord.setWebhookUrl(v)
    fun setAutoSync(v: Boolean) = discord.setAutoSync(v)
    fun setApplicationId(v: String) = discord.setApplicationId(v)
    fun setActivity(v: String) = discord.setActivity(v)

    fun sendWebhookNow() {
        viewModelScope.launch {
            discord.sendToWebhook(_snapshot.value.toDiscordReport())
        }
    }

    fun shareReportText(): String = _snapshot.value.toDiscordReport()
}
