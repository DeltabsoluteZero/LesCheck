package dev.lescheck.app.data.discord

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class DiscordPresenceState(
    val enabled: Boolean = false,
    val activityText: String = "Inspecting device",
    val connected: Boolean = false
)

interface DiscordPresenceManager {
    val state: StateFlow<DiscordPresenceState>
    fun setEnabled(enabled: Boolean)
    fun updateActivity(text: String)
    fun destroy()
}

/**
 * Drop-in stub. When you add `libs/discord_partner_sdk.aar`, replace this
 * with the real SDK client using your Discord Application ID.
 */
class StubDiscordPresenceManager : DiscordPresenceManager {
    private val _state = MutableStateFlow(DiscordPresenceState())
    override val state: StateFlow<DiscordPresenceState> = _state

    override fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(
            enabled = enabled,
            connected = enabled
        )
    }

    override fun updateActivity(text: String) {
        _state.value = _state.value.copy(activityText = text)
    }

    override fun destroy() {
        _state.value = _state.value.copy(connected = false)
    }
}
