package dev.lescheck.app.data.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaCodecList
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import dev.lescheck.app.domain.model.Reading
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class SensorItem(
    val name: String,
    val vendor: String,
    val typeLabel: String,
    val powerMa: Float,
    val maxRange: Float,
    val wakeUp: Boolean
)

data class CameraItem(
    val id: String,
    val facing: String,
    val flash: Boolean,
    val megapixels: String,
    val resolution: String
)

data class NetworkSnapshot(
    val transport: Reading<String>,
    val interfaceName: Reading<String>,
    val ipAddresses: Reading<String>,
    val dnsServers: Reading<String>,
    val linkSpeed: Reading<String>,
    val ssidNote: Reading<String>
)

data class BatteryPro(
    val status: Reading<String>,
    val plugged: Reading<String>,
    val voltageMv: Reading<Int>,
    val currentMa: Reading<Float>,
    val wattageW: Reading<Float>,
    val technology: Reading<String>,
    val cycleCount: Reading<Int>,
    val thermalStatus: Reading<String>
)

data class DashboardSnapshot(
    val cpuUsagePercent: Reading<Int>,
    val cpuCores: Reading<Int>,
    val ramUsedMb: Reading<Long>,
    val ramTotalMb: Reading<Long>,
    val batteryPercent: Reading<Int>,
    val batteryTempC: Reading<Float>,
    val batteryHealth: Reading<String>,
    val storageFreeGb: Reading<String>,
    val deviceModel: Reading<String>,
    val androidVersion: Reading<String>,
    val abi: Reading<String>,
    val kernel: Reading<String>,
    val glEsVersion: Reading<String>,
    val gpuInfo: Reading<String>,
    val codecSummary: Reading<String>,
    val displaySummary: Reading<String>,
    val refreshRates: Reading<String>,
    val sensorsCount: Reading<Int>,
    val uptime: Reading<String>,
    val rootStatus: Reading<String>,
    val batteryPro: BatteryPro,
    val network: NetworkSnapshot,
    val sensors: List<SensorItem>,
    val cameras: List<CameraItem>,
    val timestampMs: Long
) {
    fun toReportText(): String = buildString {
        appendLine("LesCheck Diagnostic Report")
        appendLine("Device: ${deviceModel.readingText()}")
        appendLine("OS: ${androidVersion.readingText()}")
        appendLine("ABI: ${abi.readingText()}")
        appendLine("Kernel: ${kernel.readingText()}")
        appendLine("CPU: ${cpuUsagePercent.readingText { "$it%" }} (${cpuCores.readingText()} cores)")
        appendLine("RAM: ${ramUsedMb.readingText { "$it MB" }} / ${ramTotalMb.readingText { "$it MB" }}")
        appendLine("Storage: ${storageFreeGb.readingText()}")
        appendLine("Battery: ${batteryPercent.readingText { "$it%" }} · ${batteryTempC.readingText { "%.1f°C".format(it) }} · ${batteryHealth.readingText()}")
        appendLine("Battery status: ${batteryPro.status.readingText()} · ${batteryPro.plugged.readingText()}")
        appendLine("Battery power: ${batteryPro.voltageMv.readingText { "%.2f V".format(it / 1000.0) }} · ${batteryPro.currentMa.readingText { "%.0f mA".format(it) }} · ${batteryPro.wattageW.readingText { "%.2f W".format(it) }}")
        appendLine("Battery tech/cycles: ${batteryPro.technology.readingText()} · ${batteryPro.cycleCount.readingText()}")
        appendLine("Thermal: ${batteryPro.thermalStatus.readingText()}")
        appendLine("Display: ${displaySummary.readingText()} · ${refreshRates.readingText()}")
        appendLine("GPU: ${gpuInfo.readingText()}")
        appendLine("Codecs: ${codecSummary.readingText()}")
        appendLine("Network: ${network.transport.readingText()} · ${network.interfaceName.readingText()}")
        appendLine("IP: ${network.ipAddresses.readingText()}")
        appendLine("DNS: ${network.dnsServers.readingText()}")
        appendLine("Link speed: ${network.linkSpeed.readingText()}")
        appendLine("Sensors: ${sensorsCount.readingText()} · Cameras: ${cameras.size}")
        appendLine("Root: ${rootStatus.readingText()}")
        appendLine("Uptime: ${uptime.readingText()}")
        append("Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestampMs))}")
    }

    fun toJsonString(): String {
        val root = JSONObject().apply {
            put("app", "LesCheck")
            put("timestampMs", timestampMs)
            put("deviceModel", deviceModel.readingText())
            put("androidVersion", androidVersion.readingText())
            put("abi", abi.readingText())
            put("kernel", kernel.readingText())
            put("cpu", JSONObject().apply {
                put("usagePercent", cpuUsagePercent.readingText { "$it%" })
                put("cores", cpuCores.readingText())
            })
            put("ram", JSONObject().apply {
                put("usedMb", ramUsedMb.readingText())
                put("totalMb", ramTotalMb.readingText())
            })
            put("storage", storageFreeGb.readingText())
            put("battery", JSONObject().apply {
                put("percent", batteryPercent.readingText { "$it%" })
                put("tempC", batteryTempC.readingText { "%.1f".format(it) })
                put("health", batteryHealth.readingText())
                put("status", batteryPro.status.readingText())
                put("plugged", batteryPro.plugged.readingText())
                put("voltageMv", batteryPro.voltageMv.readingText())
                put("currentMa", batteryPro.currentMa.readingText { "%.1f".format(it) })
                put("wattageW", batteryPro.wattageW.readingText { "%.2f".format(it) })
                put("technology", batteryPro.technology.readingText())
                put("cycleCount", batteryPro.cycleCount.readingText())
                put("thermalStatus", batteryPro.thermalStatus.readingText())
            })
            put("display", JSONObject().apply {
                put("summary", displaySummary.readingText())
                put("refreshRates", refreshRates.readingText())
            })
            put("graphics", JSONObject().apply {
                put("glEsVersion", glEsVersion.readingText())
                put("gpu", gpuInfo.readingText())
                put("codecs", codecSummary.readingText())
            })
            put("network", JSONObject().apply {
                put("transport", network.transport.readingText())
                put("interface", network.interfaceName.readingText())
                put("ipAddresses", network.ipAddresses.readingText())
                put("dnsServers", network.dnsServers.readingText())
                put("linkSpeed", network.linkSpeed.readingText())
                put("ssid", network.ssidNote.readingText())
            })
            put("sensors", JSONArray().apply {
                sensors.forEach { s ->
                    put(JSONObject().apply {
                        put("name", s.name)
                        put("vendor", s.vendor)
                        put("type", s.typeLabel)
                        put("powerMa", s.powerMa)
                        put("maxRange", s.maxRange)
                        put("wakeUp", s.wakeUp)
                    })
                }
            })
            put("cameras", JSONArray().apply {
                cameras.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("facing", c.facing)
                        put("flash", c.flash)
                        put("megapixels", c.megapixels)
                        put("resolution", c.resolution)
                    })
                }
            })
            put("root", rootStatus.readingText())
            put("uptime", uptime.readingText())
        }
        return root.toString(2)
    }

    fun toDiscordEmbedJson(): JSONObject {
        val thermal = batteryPro.thermalStatus.readingText()
        val tempVal = batteryTempC.valueOrNull()
        val color = when {
            tempVal != null && tempVal >= 45f -> 0xE53935
            tempVal != null && tempVal >= 40f -> 0xFB8C00
            thermal.contains("Severe", true) || thermal.contains("Critical", true) -> 0xE53935
            else -> 0x26A69A
        }
        val fields = JSONArray().apply {
            put(field("Device", deviceModel.readingText(), true))
            put(field("OS", androidVersion.readingText(), true))
            put(field("CPU", "${cpuUsagePercent.readingText { "$it%" }} · ${cpuCores.readingText()} cores", true))
            put(field("RAM", "${ramUsedMb.readingText { "$it MB" }} / ${ramTotalMb.readingText { "$it MB" }}", true))
            put(field("Battery", "${batteryPercent.readingText { "$it%" }} · ${batteryTempC.readingText { "%.1f°C".format(it) }} · ${batteryHealth.readingText()}", true))
            put(field("Power", "${batteryPro.voltageMv.readingText { "%.2f V".format(it / 1000.0) }} · ${batteryPro.currentMa.readingText { "%.0f mA".format(it) }} · ${batteryPro.wattageW.readingText { "%.2f W".format(it) }}", true))
            put(field("Thermal", "${batteryPro.thermalStatus.readingText()} · ${batteryPro.status.readingText()}", true))
            put(field("Storage", storageFreeGb.readingText(), true))
            put(field("Display", "${displaySummary.readingText()} · ${refreshRates.readingText()}", false))
            put(field("GPU", truncate(gpuInfo.readingText(), 1024), false))
            put(field("Network", "${network.transport.readingText()} · ${network.interfaceName.readingText()}\nIP: ${truncate(network.ipAddresses.readingText(), 900)}", false))
            put(field("Sensors / Cameras", "${sensorsCount.readingText()} sensors · ${cameras.size} cameras", true))
            put(field("Root", rootStatus.readingText(), true))
        }
        val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(timestampMs))
        return JSONObject().apply {
            put("title", "LesCheck Device Report")
            put("color", color)
            put("fields", fields)
            put("footer", JSONObject().put("text", "LesCheck · Honest diagnostics"))
            put("timestamp", ts)
        }
    }

    private fun field(name: String, value: String, inline: Boolean): JSONObject =
        JSONObject()
            .put("name", name)
            .put("value", truncate(value.ifBlank { "Unavailable" }, 1024))
            .put("inline", inline)

    private fun truncate(s: String, max: Int): String =
        if (s.length <= max) s else s.take(max - 1) + "…"
}

interface DeviceInfoRepository {
    fun snapshot(): DashboardSnapshot
}

class AndroidDeviceInfoRepository(private val context: Context) : DeviceInfoRepository {

    private val sensorsCache: List<SensorItem> by lazy { readSensorsList() }
    private val camerasCache: List<CameraItem> by lazy { readCamerasList() }
    private val codecSummaryCache: Reading<String> by lazy { readCodecSummary() }
    private val gpuInfoCache: Reading<String> by lazy { queryGpuInfo() }
    private val glEsCache: Reading<String> by lazy { readGlEsVersion() }
    private val refreshRatesCache: Reading<String> by lazy { readRefreshRates() }
    private val displaySummaryCache: Reading<String> by lazy { readDisplaySummary() }

    override fun snapshot(): DashboardSnapshot = DashboardSnapshot(
        cpuUsagePercent = readCpuPercent(),
        cpuCores = Reading.Available(Runtime.getRuntime().availableProcessors()),
        ramUsedMb = readRamUsedMb(),
        ramTotalMb = readRamTotalMb(),
        batteryPercent = readBatteryPercent(),
        batteryTempC = readBatteryTemp(),
        batteryHealth = readBatteryHealth(),
        storageFreeGb = readStorageFree(),
        deviceModel = Reading.Available("${Build.MANUFACTURER} ${Build.MODEL}"),
        androidVersion = Reading.Available("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
        abi = Reading.Available(Build.SUPPORTED_ABIS.joinToString()),
        kernel = Reading.Available(System.getProperty("os.version").orEmpty()),
        glEsVersion = glEsCache,
        gpuInfo = gpuInfoCache,
        codecSummary = codecSummaryCache,
        displaySummary = displaySummaryCache,
        refreshRates = refreshRatesCache,
        sensorsCount = Reading.Available(sensorsCache.size),
        uptime = readUptime(),
        rootStatus = checkRoot(),
        batteryPro = readBatteryPro(),
        network = readNetwork(),
        sensors = sensorsCache,
        cameras = camerasCache,
        timestampMs = System.currentTimeMillis()
    )

    private fun readCpuPercent(): Reading<Int> {
        return try {
            val stat1 = readProcStat()
            Thread.sleep(120)
            val stat2 = readProcStat()
            val deltaTotal = stat2.first - stat1.first
            val deltaIdle = stat2.second - stat1.second
            if (deltaTotal <= 0) return Reading.Available(0)
            val usage = ((deltaTotal - deltaIdle) * 100f / deltaTotal).toInt().coerceIn(0, 100)
            Reading.Available(usage)
        } catch (_: Throwable) {
            Reading.Restricted
        }
    }

    private fun readProcStat(): Pair<Long, Long> {
        val line = File("/proc/stat").readLines().firstOrNull { it.startsWith("cpu ") }
            ?: throw IllegalStateException("No cpu line")
        val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        val idle = parts.getOrElse(3) { 0L } + parts.getOrElse(4) { 0L }
        return parts.sum() to idle
    }

    private fun readRamTotalMb(): Reading<Long> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return Reading.Unavailable
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return Reading.Available(mi.totalMem / (1024 * 1024))
    }

    private fun readRamUsedMb(): Reading<Long> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return Reading.Unavailable
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return Reading.Available((mi.totalMem - mi.availMem) / (1024 * 1024))
    }

    private fun batteryIntent(): Intent? =
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    private fun readBatteryPercent(): Reading<Int> {
        val intent = batteryIntent() ?: return Reading.Unavailable
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return Reading.Unavailable
        return Reading.Available((level * 100f / scale).toInt())
    }

    private fun readBatteryTemp(): Reading<Float> {
        val intent = batteryIntent() ?: return Reading.Unavailable
        val tenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        if (tenths == Int.MIN_VALUE) return Reading.Unavailable
        return Reading.Available(tenths / 10f)
    }

    private fun readBatteryHealth(): Reading<String> {
        val intent = batteryIntent() ?: return Reading.Unavailable
        val code = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val label = when (code) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }
        return Reading.Available(label)
    }

    private fun readBatteryPro(): BatteryPro {
        val intent = batteryIntent()
        val statusLabel = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> null
        }
        val status = if (statusLabel != null) Reading.Available(statusLabel) else Reading.Unavailable

        val plugged = when (val p = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) {
            0 -> Reading.Available("Unplugged")
            else -> {
                val labels = buildList {
                    if (p and BatteryManager.BATTERY_PLUGGED_AC != 0) add("AC")
                    if (p and BatteryManager.BATTERY_PLUGGED_USB != 0) add("USB")
                    if (p and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0) add("Wireless")
                }
                if (labels.isNotEmpty()) Reading.Available(labels.joinToString(" + "))
                else Reading.Available("Plugged ($p)")
            }
        }

        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltage = if (voltageMv > 0) Reading.Available(voltageMv) else Reading.Unavailable

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        val currentMa = if (currentUa != Int.MIN_VALUE) Reading.Available(currentUa / 1000f) else Reading.Unavailable

        val vVal = voltage.valueOrNull()
        val cVal = currentMa.valueOrNull()
        val wattage = if (vVal != null && cVal != null)
            Reading.Available(abs(cVal) / 1000f * (vVal / 1000f))
        else Reading.Unavailable

        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
        val technology = if (!tech.isNullOrBlank()) Reading.Available(tech) else Reading.Unavailable

        val cycles = if (Build.VERSION.SDK_INT >= 34) {
            intent?.getIntExtra("android.os.extra.CYCLE_COUNT", -1) ?: -1
        } else -1
        val cycleCount = when {
            cycles >= 0 -> Reading.Available(cycles)
            Build.VERSION.SDK_INT < 34 -> Reading.Restricted
            else -> Reading.Unavailable
        }

        return BatteryPro(
            status = status,
            plugged = plugged,
            voltageMv = voltage,
            currentMa = currentMa,
            wattageW = wattage,
            technology = technology,
            cycleCount = cycleCount,
            thermalStatus = readThermalStatus()
        )
    }

    private fun readThermalStatus(): Reading<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return Reading.Restricted
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return Reading.Unavailable
            val label = when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "None"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown"
            }
            Reading.Available(label)
        } catch (_: Throwable) {
            Reading.Restricted
        }
    }

    private fun readStorageFree(): Reading<String> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val gb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            Reading.Available(String.format(Locale.US, "%.2f GB free", gb))
        } catch (_: Throwable) {
            Reading.Unavailable
        }
    }

    private fun readGlEsVersion(): Reading<String> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return Reading.Unavailable
        val info = am.deviceConfigurationInfo ?: return Reading.Unavailable
        return Reading.Available(info.glEsVersion)
    }

    private fun queryGpuInfo(): Reading<String> {
        return try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) return Reading.Unavailable
            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            val chosen = EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)
            val config = configs[0]
            if (!chosen || config == null) {
                EGL14.eglTerminate(display)
                return Reading.Unavailable
            }
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val eglContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val surface = EGL14.eglCreatePbufferSurface(display, config, surfAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT || surface == null || surface == EGL14.EGL_NO_SURFACE) {
                EGL14.eglTerminate(display)
                return Reading.Unavailable
            }
            val made = EGL14.eglMakeCurrent(display, surface, surface, eglContext)
            val text = if (made) {
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty()
                val vendor = GLES20.glGetString(GLES20.GL_VENDOR).orEmpty()
                val glVer = GLES20.glGetString(GLES20.GL_VERSION).orEmpty()
                listOf(renderer, vendor, glVer).filter { it.isNotBlank() }.joinToString(" · ")
            } else ""
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, eglContext)
            EGL14.eglTerminate(display)
            if (text.isNotBlank()) Reading.Available(text) else Reading.Unavailable
        } catch (_: Throwable) {
            Reading.Restricted
        }
    }

    private fun readCodecSummary(): Reading<String> {
        return try {
            val infos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            val decoders = infos.count { it.isDecoder }
            val encoders = infos.count { it.isEncoder }
            val mimes = infos.flatMap { it.supportedTypes.toList() }.distinct().size
            Reading.Available("$decoders decoders · $encoders encoders · $mimes MIME types")
        } catch (_: Throwable) {
            Reading.Unavailable
        }
    }

    private fun readDisplaySummary(): Reading<String> {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            Reading.Available("${metrics.widthPixels}×${metrics.heightPixels} @ ${metrics.densityDpi}dpi")
        } catch (_: Throwable) {
            Reading.Unavailable
        }
    }

    private fun readRefreshRates(): Reading<String> {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION")
            val display = wm.defaultDisplay
            val current = display.refreshRate
            val modes = display.supportedModes.map { it.refreshRate }.distinct().sorted()
            val supportedText = modes.joinToString(", ") { "%.0f".format(Locale.US, it) }
            Reading.Available("%.0f Hz (supported: %s Hz)".format(Locale.US, current, supportedText))
        } catch (_: Throwable) {
            Reading.Unavailable
        }
    }

    private fun readSensorsList(): List<SensorItem> {
        return try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return emptyList()
            sm.getSensorList(Sensor.TYPE_ALL).map { s ->
                val typeLabel = s.stringType?.substringAfterLast('.', "sensor").orEmpty().ifBlank { "type_${s.type}" }
                SensorItem(
                    name = s.name,
                    vendor = s.vendor,
                    typeLabel = typeLabel,
                    powerMa = s.power,
                    maxRange = s.maximumRange,
                    wakeUp = s.isWakeUpSensor
                )
            }.sortedBy { it.typeLabel }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun readCamerasList(): List<CameraItem> {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return emptyList()
            cm.cameraIdList.mapNotNull { id ->
                try {
                    val chars = cm.getCameraCharacteristics(id)
                    val facing = when (chars.get(CameraCharacteristics.LENS_FACING)) {
                        CameraCharacteristics.LENS_FACING_FRONT -> "Front"
                        CameraCharacteristics.LENS_FACING_BACK -> "Back"
                        CameraCharacteristics.LENS_FACING_EXTERNAL -> "External"
                        else -> "Unknown"
                    }
                    val flash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    val size = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                    val res = if (size != null) "${size.width}×${size.height}" else "Unknown"
                    val mp = if (size != null) {
                        "%.1f MP".format(Locale.US, (size.width.toLong() * size.height) / 1_000_000.0)
                    } else "Unknown"
                    CameraItem(id, facing, flash, mp, res)
                } catch (_: Throwable) {
                    null
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun readNetwork(): NetworkSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = if (network != null) cm?.getNetworkCapabilities(network) else null
        val lp = if (network != null) cm?.getLinkProperties(network) else null

        val transport = when {
            caps == null -> Reading.Unavailable
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Reading.Available("Wi-Fi")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Reading.Available("Cellular")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Reading.Available("Ethernet")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> Reading.Available("VPN")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> Reading.Available("Bluetooth")
            else -> Reading.Available("Other")
        }

        val iface = lp?.interfaceName?.let { Reading.Available(it) } ?: Reading.Unavailable
        val ips = collectIpAddresses(lp)
        val dns = lp?.dnsServers?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ") { it.hostAddress ?: it.toString() }
            ?.let { Reading.Available(it) } ?: Reading.Unavailable
        val speed = lp?.linkSpeed?.takeIf { it > 0 }?.let { Reading.Available("$it Mbps") } ?: Reading.Unavailable

        return NetworkSnapshot(
            transport = transport,
            interfaceName = iface,
            ipAddresses = ips,
            dnsServers = dns,
            linkSpeed = speed,
            ssidNote = Reading.Restricted
        )
    }

    private fun collectIpAddresses(lp: LinkProperties?): Reading<String> {
        return try {
            val fromLp = lp?.linkAddresses?.mapNotNull { it.address?.hostAddress }
                ?.filter { it.isNotBlank() }.orEmpty()
            val list = if (fromLp.isNotEmpty()) fromLp else {
                Collections.list(NetworkInterface.getNetworkInterfaces())
                    .filter { it.isUp && !it.isLoopback }
                    .flatMap { nif -> Collections.list(nif.inetAddresses).mapNotNull { it.hostAddress } }
                    .filter { it.isNotBlank() }
            }
            val clean = list.distinct()
            if (clean.isEmpty()) Reading.Unavailable else Reading.Available(clean.joinToString("\n"))
        } catch (_: Throwable) {
            Reading.Unavailable
        }
    }

    private fun readUptime(): Reading<String> {
        val totalMin = SystemClock.elapsedRealtime() / 60000
        return Reading.Available("${totalMin / 60}h ${totalMin % 60}m")
    }

    private fun checkRoot(): Reading<String> {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su")
        return if (paths.any { File(it).exists() }) Reading.Available("su binary found") else Reading.RequiresRoot
    }
}

private fun <T> Reading<T>.readingText(formatter: ((T) -> String)? = null): String = when (this) {
    is Reading.Available -> formatter?.invoke(value) ?: value.toString()
    Reading.Unavailable -> "Unavailable"
    Reading.RequiresRoot -> "Requires root"
    Reading.Restricted -> "Restricted"
}
