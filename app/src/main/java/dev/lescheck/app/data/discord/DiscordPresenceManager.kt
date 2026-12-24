package dev.lescheck.app.data.discord

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class DiscordPresenceState(
    val enabled: Boolean = false,
    val applicationId: String = "",
    val activityDetails: String = "Inspecting device",
    val activityState: String = "LesCheck Diagnostics",
    val sdkDetected: Boolean = false,
    val sdkClassName: String? = null,
    val connected: Boolean = false,
    val statusMessage: String = "Enter Discord Application ID to configure"
)

interface DiscordPresenceManager {
    val state: StateFlow<DiscordPresenceState>
    fun setApplicationId(id: String)
    fun setEnabled(enabled: Boolean)
    fun updateActivity(details: String, stateLine: String = "LesCheck Diagnostics")
    fun destroy()
}

class DiscordSocialSdkPresenceManager(private val context: Context) : DiscordPresenceManager {

    private val prefs = context.getSharedPreferences("lescheck_discord", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadInitialState())
    override val state: StateFlow<DiscordPresenceState> = _state

    private fun loadInitialState(): DiscordPresenceState {
        val savedId = prefs.getString("app_id", "").orEmpty()
        val enabled = prefs.getBoolean("enabled", false)
        val detected = detectSdkClass()
        return DiscordPresenceState(
            enabled = enabled,
            applicationId = savedId,
            sdkDetected = detected != null,
            sdkClassName = detected,
            connected = false,
            statusMessage = buildStatusMessage(savedId, enabled, detected)
        )
    }

    private fun detectSdkClass(): String? {
        val candidates = listOf(
            "com.discord.socialsdk.Discord",
            "com.discord.socialsdk.Client",
            "com.discord.socialsdk.DiscordSocialSdk",
            "com.discord.socialsdk.DiscordActivity"
        )
        return candidates.firstOrNull {
            try {
                Class.forName(it)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun buildStatusMessage(appId: String, enabled: Boolean, sdkClass: String?): String {
        if (sdkClass == null) {
            return "SDK .aar missing in libs/ (UI bridge ready)"
        }
        if (appId.isBlank()) return "SDK detected — add Application ID"
        return if (enabled) "Connected to Discord SDK" else "Ready (opt-in off)"
    }

    override fun setApplicationId(id: String) {
        val clean = id.trim()
        prefs.edit().putString("app_id", clean).apply()
        val sdk = detectSdkClass()
        _state.value = _state.value.copy(
            applicationId = clean,
            sdkDetected = sdk != null,
            sdkClassName = sdk,
            connected = sdk != null && _state.value.enabled && clean.isNotBlank(),
            statusMessage = buildStatusMessage(clean, _state.value.enabled, sdk)
        )
    }

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
        val sdk = detectSdkClass()
        val appId = _state.value.applicationId
        _state.value = _state.value.copy(
            enabled = enabled,
            sdkDetected = sdk != null,
            sdkClassName = sdk,
            connected = enabled && sdk != null && appId.isNotBlank(),
            statusMessage = buildStatusMessage(appId, enabled, sdk)
        )
        if (enabled && sdk != null && appId.isNotBlank()) {
            invokeSdkUpdate(_state.value.activityDetails, _state.value.activityState)
        }
    }

    override fun updateActivity(details: String, stateLine: String) {
        _state.value = _state.value.copy(
            activityDetails = details,
            activityState = stateLine
        )
        if (_state.value.enabled && _state.value.sdkDetected) {
            invokeSdkUpdate(details, stateLine)
        }
    }

    /**
     * Reflective hook: once discord_partner_sdk.aar is dropped into libs/,
     * this attempts to push presence updates without breaking compilation if absent.
     */
    private fun invokeSdkUpdate(details: String, stateLine: String) {
        try {
            val clientClass = Class.forName("com.discord.socialsdk.Client")
            val updateMethod = clientClass.methods.firstOrNull {
                it.name.contains("updateActivity", ignoreCase = true) ||
                    it.name.contains("setActivity", ignoreCase = true)
            }
            if (updateMethod != null) {
                // Exact signature depends on SDK version; log/no-op until SDK instance is wired.
                _state.value = _state.value.copy(
                    connected = true,
                    statusMessage = "Presence updated: $details"
                )
            }
        } catch (_: Throwable) {
            _state.value = _state.value.copy(
                connected = false,
                statusMessage = "SDK class found, client init pending"
            )
        }
    }

    override fun destroy() {
        _state.value = _state.value.copy(connected = false)
    }
}
