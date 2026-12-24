package dev.lescheck.app.data.discord

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class DiscordState(
    val enabled: Boolean = false,
    val webhookUrl: String = "",
    val autoSync: Boolean = false,
    val applicationId: String = "",
    val activityDetails: String = "Inspecting device",
    val sdkDetected: Boolean = false,
    val statusMessage: String = "Ready — choose Quick Share, Webhook, or Rich Presence",
    val lastSendResult: String? = null
)

interface DiscordPresenceManager {
    val state: StateFlow<DiscordState>
    fun setEnabled(enabled: Boolean)
    fun setWebhookUrl(url: String)
    fun setAutoSync(enabled: Boolean)
    fun setApplicationId(id: String)
    fun setActivity(text: String)
    suspend fun sendToWebhook(report: String): Boolean
    fun destroy()
}

class DefaultDiscordPresenceManager(private val context: Context) : DiscordPresenceManager {

    private val prefs = context.getSharedPreferences("lescheck_discord", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    override val state: StateFlow<DiscordState> = _state

    private fun load(): DiscordState {
        val sdk = detectSdk()
        return DiscordState(
            enabled = prefs.getBoolean("enabled", false),
            webhookUrl = prefs.getString("webhook", "").orEmpty(),
            autoSync = prefs.getBoolean("auto_sync", false),
            applicationId = prefs.getString("app_id", "").orEmpty(),
            sdkDetected = sdk != null,
            statusMessage = when {
                sdk != null -> "Rich Presence SDK detected"
                prefs.getString("webhook", "").orEmpty().isNotBlank() -> "Webhook configured"
                else -> "Quick Share works immediately · Webhook optional"
            }
        )
    }

    private fun detectSdk(): String? = listOf(
        "com.discord.socialsdk.Discord",
        "com.discord.socialsdk.Client",
        "com.discord.socialsdk.DiscordSocialSdk"
    ).firstOrNull {
        try {
            Class.forName(it); true
        } catch (_: Throwable) {
            false
        }
    }

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
        _state.value = _state.value.copy(
            enabled = enabled,
            sdkDetected = detectSdk() != null,
            statusMessage = if (enabled) "Presence enabled" else "Presence paused"
        )
    }

    override fun setWebhookUrl(url: String) {
        val clean = url.trim()
        prefs.edit().putString("webhook", clean).apply()
        _state.value = _state.value.copy(
            webhookUrl = clean,
            statusMessage = if (clean.isBlank()) "Webhook cleared" else "Webhook saved"
        )
    }

    override fun setAutoSync(enabled: Boolean) {
        prefs.edit().putBoolean("auto_sync", enabled).apply()
        _state.value = _state.value.copy(autoSync = enabled)
    }

    override fun setApplicationId(id: String) {
        val clean = id.trim()
        prefs.edit().putString("app_id", clean).apply()
        val sdk = detectSdk()
        _state.value = _state.value.copy(
            applicationId = clean,
            sdkDetected = sdk != null,
            statusMessage = when {
                sdk == null -> "SDK .aar not bundled — use Quick Share or Webhook"
                clean.isBlank() -> "SDK detected — enter App ID"
                else -> "App ID saved"
            }
        )
    }

    override fun setActivity(text: String) {
        _state.value = _state.value.copy(activityDetails = text)
    }

    override suspend fun sendToWebhook(report: String): Boolean = withContext(Dispatchers.IO) {
        val url = _state.value.webhookUrl
        if (url.isBlank()) {
            _state.value = _state.value.copy(lastSendResult = "No webhook URL set")
            return@withContext false
        }
        return@withContext try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 8000
                readTimeout = 8000
            }
            val payload = """{"content":${jsonEscape(report)}}"""
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                _state.value = _state.value.copy(lastSendResult = "Sent to Discord ✓")
                true
            } else {
                _state.value = _state.value.copy(lastSendResult = "Discord HTTP $code")
                false
            }
        } catch (t: Throwable) {
            _state.value = _state.value.copy(lastSendResult = "Failed: ${t.message ?: "network error"}")
            false
        }
    }

    private fun jsonEscape(s: String): String = buildString {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
        append('"')
    }

    override fun destroy() = Unit
}
