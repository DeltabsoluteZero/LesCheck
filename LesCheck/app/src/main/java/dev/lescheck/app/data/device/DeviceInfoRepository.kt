package dev.lescheck.app.data.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import dev.lescheck.app.domain.model.Reading
import java.io.File
import java.util.Locale

data class DashboardSnapshot(
    val cpuUsagePercent: Reading<Int>,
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
    val rootStatus: Reading<String>,
    val timestampMs: Long
)

interface DeviceInfoRepository {
    fun snapshot(): DashboardSnapshot
}

class AndroidDeviceInfoRepository(private val context: Context) : DeviceInfoRepository {

    override fun snapshot(): DashboardSnapshot = DashboardSnapshot(
        cpuUsagePercent = readCpuPercent(),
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
        rootStatus = checkRoot(),
        timestampMs = System.currentTimeMillis()
    )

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
        val used = mi.totalMem - mi.availMem
        return Reading.Available(used / (1024 * 1024))
    }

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
        val total = parts.sum()
        return total to idle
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

    private fun readStorageFree(): Reading<String> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val bytes = stat.availableBytes
            val gb = bytes / (1024.0 * 1024.0 * 1024.0)
            Reading.Available(String.format(Locale.US, "%.2f GB free", gb))
        } catch (_: Throwable) {
            Reading.Unavailable
        }
    }

    private fun checkRoot(): Reading<String> {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su")
        val found = paths.any { File(it).exists() }
        return if (found) Reading.Available("su binary found") else Reading.RequiresRoot
    }
}
