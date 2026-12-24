package dev.lescheck.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lescheck.app.data.device.DashboardSnapshot
import dev.lescheck.app.data.device.DeviceInfoRepository
import dev.lescheck.app.data.discord.DiscordPresenceManager
import dev.lescheck.app.data.discord.DiscordPresenceState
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

    val discordState: StateFlow<DiscordPresenceState> = discord.state

    init {
        viewModelScope.launch {
            while (isActive) {
                _snapshot.value = deviceRepo.snapshot()
                delay(2000)
            }
        }
    }

    fun setDiscordEnabled(enabled: Boolean) {
        discord.setEnabled(enabled)
        if (enabled) {
            discord.updateActivity("Inspecting device")
        }
    }

    fun setDiscordActivity(text: String) {
        discord.updateActivity(text)
    }

    override fun onCleared() {
        discord.destroy()
        super.onCleared()
    }
}
