package dev.lescheck.app.data.discord

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class DiscordState(
    val enabled: Boolean = false,
    val webhookUrl: String = "",
    val autoSync: Boolean = false,
    val tempAlertEnabled: Boolean = false,
    val tempThresholdC: Float = 42f,
    val applicationId: String = "",
    val activityDetails: String = "Inspecting device",
    val sdkDetected: Boolean = false,
    val statusMessage: String = "Ready — Quick Share, Webhook, or Rich Presence",
    val lastSendResult: String? = null
)

interface DiscordPresenceManager {
    val state: StateFlow<DiscordState>
    fun setEnabled(enabled: Boolean)
    fun setWebhookUrl(url: String)
    fun setAutoSync(enabled: Boolean)
    fun setTempAlertEnabled(enabled: Boolean)
    fun setTempThreshold(c: Float)
    fun setApplicationId(id: String)
    fun setActivity(text: String)
    suspend fun sendEmbed(embed: JSONObject, fallbackText: String): Boolean
    suspend fun sendTempAlert(deviceName: String, tempC: Float, thresholdC: Float): Boolean
    fun destroy()
}

class DefaultDiscordPresenceManager(private val context: Context) : DiscordPresenceManager {

    private val prefs = context.getSharedPreferences("lescheck_discord", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    override val state: StateFlow<DiscordState> = _state

    private fun load(): DiscordState {
        val sdk = detectSdk()
        val webhook = prefs.getString("webhook", "").orEmpty()
        return DiscordState(
            enabled = prefs.getBoolean("enabled", false),
            webhookUrl = webhook,
            autoSync = prefs.getBoolean("auto_sync", false),
            tempAlertEnabled = prefs.getBoolean("temp_alert", false),
            tempThresholdC = prefs.getFloat("temp_threshold", 42f),
            applicationId = prefs.getString("app_id", "").orEmpty(),
            sdkDetected = sdk != null,
            statusMessage = when {
                sdk != null -> "Rich Presence SDK detected"
                webhook.isNotBlank() -> "Webhook configured"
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

    override fun setTempAlertEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("temp_alert", enabled).apply()
        _state.value = _state.value.copy(tempAlertEnabled = enabled)
    }

    override fun setTempThreshold(c: Float) {
        val clamped = c.coerceIn(30f, 60f)
        prefs.edit().putFloat("temp_threshold", clamped).apply()
        _state.value = _state.value.copy(tempThresholdC = clamped)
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

    override suspend fun sendEmbed(embed: JSONObject, fallbackText: String): Boolean = withContext(Dispatchers.IO) {
        val url = _state.value.webhookUrl
        if (url.isBlank()) {
            _state.value = _state.value.copy(lastSendResult = "No webhook URL set")
            return@withContext false
        }
        val payload = try {
            JSONObject().apply {
                put("username", "LesCheck")
                put("embeds", JSONArray().put(embed))
            }.toString()
        } catch (_: Throwable) {
            JSONObject().put("content", fallbackText).toString()
        }
        val (ok, msg) = postJson(url, payload)
        _state.value = _state.value.copy(lastSendResult = msg)
        ok
    }

    override suspend fun sendTempAlert(deviceName: String, tempC: Float, thresholdC: Float): Boolean =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val last = prefs.getLong("last_alert_ms", 0L)
            if (now - last < 5 * 60 * 1000L) return@withContext false
            val url = _state.value.webhookUrl
            if (url.isBlank()) return@withContext false
            val embed = JSONObject().apply {
                put("title", "🌡️ High Battery Temperature")
                put("description", "$deviceName reached ${"%.1f".format(tempC)}°C (threshold ${"%.1f".format(thresholdC)}°C)")
                put("color", 0xE53935)
                put("fields", JSONArray().apply {
                    put(JSONObject().put("name", "Current temp").put("value", "${"%.1f".format(tempC)}°C").put("inline", true))
                    put(JSONObject().put("name", "Threshold").put("value", "${"%.1f".format(thresholdC)}°C").put("inline", true))
                })
                put("footer", JSONObject().put("text", "LesCheck · Thermal alert"))
            }
            val payload = JSONObject().apply {
                put("username", "LesCheck")
                put("embeds", JSONArray().put(embed))
            }.toString()
            val (ok, msg) = postJson(url, payload)
            if (ok) {
                prefs.edit().putLong("last_alert_ms", now).apply()
                _state.value = _state.value.copy(lastSendResult = "Temp alert sent ✓")
            } else {
                _state.value = _state.value.copy(lastSendResult = msg)
            }
            ok
        }

    private fun postJson(url: String, payload: String): Pair<Boolean, String> {
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "LesCheck/1.0")
                doOutput = true
                connectTimeout = 8000
                readTimeout = 8000
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            val body = runCatching {
                if (code in 200..299) {
                    conn.inputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
            }.getOrDefault("")
            conn.disconnect()
            if (code in 200..299) {
                true to "Sent to Discord ✓"
            } else {
                val detail = runCatching { JSONObject(body).optString("message") }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: body.take(120)
                false to "Discord HTTP $code${if (detail.isNotBlank()) ": $detail" else ""}"
            }
        } catch (t: Throwable) {
            false to "Failed: ${t.message ?: "network error"}"
        }
    }

    override fun destroy() = Unit
}
