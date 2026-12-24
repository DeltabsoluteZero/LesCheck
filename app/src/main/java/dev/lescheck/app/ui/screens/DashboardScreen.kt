package dev.lescheck.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.lescheck.app.domain.model.Reading
import dev.lescheck.app.ui.components.AmbientMeshBackground
import dev.lescheck.app.ui.components.GlassCard
import org.koin.androidx.compose.koinViewModel

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = koinViewModel()) {
    val snap by viewModel.snapshot.collectAsState()
    val discord by viewModel.discordState.collectAsState()
    val hazeState = remember { HazeState() }
    var tab by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientMeshBackground(
            modifier = Modifier.hazeSource(hazeState),
            primary = MaterialTheme.colorScheme.primary,
            tertiary = MaterialTheme.colorScheme.tertiary,
            secondary = MaterialTheme.colorScheme.secondary
        )

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    tonalElevation = 8.dp,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    NavigationBar(containerColor = Color.Transparent) {
                        NavigationBarItem(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            icon = { Icon(Icons.Filled.Memory, null) },
                            label = { Text("Monitor") }
                        )
                        NavigationBarItem(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            icon = { Icon(Icons.Filled.PhoneAndroid, null) },
                            label = { Text("System") }
                        )
                        NavigationBarItem(
                            selected = tab == 2,
                            onClick = { tab = 2 },
                            icon = { Icon(Icons.Filled.Share, null) },
                            label = { Text("Discord") }
                        )
                    }
                }
            }
        ) { inner ->
            when (tab) {
                0 -> MonitorTab(hazeState, snap, inner)
                1 -> SystemTab(hazeState, snap, inner)
                else -> DiscordTab(
                    hazeState = hazeState,
                    state = discord,
                    inner = inner,
                    onToggleEnabled = viewModel::setDiscordEnabled,
                    onSaveWebhook = viewModel::setWebhookUrl,
                    onAutoSync = viewModel::setAutoSync,
                    onSaveAppId = viewModel::setApplicationId,
                    onActivity = viewModel::setActivity,
                    onSendNow = viewModel::sendWebhookNow,
                    reportProvider = viewModel::shareReportText
                )
            }
        }
    }
}

@Composable
private fun MonitorTab(hazeState: HazeState, snap: dev.lescheck.app.data.device.DashboardSnapshot, inner: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text("LesCheck", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                "Live device monitor",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Text("Overview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        title = "Battery",
                        value = snap.batteryPercent.readingText { "$it%" },
                        sub = snap.batteryTempC.readingText { "%.1f°C".format(it) },
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "RAM",
                        value = snap.ramUsedMb.readingText { "$it MB" },
                        sub = "of ${snap.ramTotalMb.readingText { "$it MB" }}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        title = "CPU",
                        value = snap.cpuUsagePercent.readingText { "$it%" },
                        sub = "${snap.cpuCores.readingText()} cores",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Storage",
                        value = snap.storageFreeGb.readingText(),
                        sub = "Uptime ${snap.uptime.readingText()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Text("Battery details", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                InfoRow("Health", snap.batteryHealth.readingText())
                InfoRow("Temperature", snap.batteryTempC.readingText { "%.1f °C".format(it) })
                InfoRow("Charge", snap.batteryPercent.readingText { "$it%" })
            }
        }
    }
}

@Composable
private fun SystemTab(hazeState: HazeState, snap: dev.lescheck.app.data.device.DashboardSnapshot, inner: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text("System", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Hardware & OS details",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Text("Device", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                InfoRow("Model", snap.deviceModel.readingText())
                InfoRow("OS", snap.androidVersion.readingText())
                InfoRow("Display", snap.displaySummary.readingText())
                InfoRow("Sensors", snap.sensorsCount.readingText())
            }
        }
        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Text("Architecture & Kernel", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                StackedInfo("ABI", snap.abi.readingText())
                StackedInfo("Kernel", snap.kernel.readingText())
                InfoRow("OpenGL ES", snap.glEsVersion.readingText())
                InfoRow("Root", snap.rootStatus.readingText())
            }
        }
    }
}

@Composable
private fun DiscordTab(
    hazeState: HazeState,
    state: dev.lescheck.app.data.discord.DiscordState,
    inner: PaddingValues,
    onToggleEnabled: (Boolean) -> Unit,
    onSaveWebhook: (String) -> Unit,
    onAutoSync: (Boolean) -> Unit,
    onSaveAppId: (String) -> Unit,
    onActivity: (String) -> Unit,
    onSendNow: () -> Unit,
    reportProvider: () -> String
) {
    val context = LocalContext.current
    var webhookInput by remember(state.webhookUrl) { mutableStateOf(state.webhookUrl) }
    var appIdInput by remember(state.applicationId) { mutableStateOf(state.applicationId) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text("Discord", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                state.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Text("1 · Quick Share", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Send your device report to any Discord chat or channel instantly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, reportProvider())
                        }
                        context.startActivity(Intent.createChooser(send, "Share to Discord"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share report to Discord")
                }
            }
        }

        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("2 · Webhook", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Posts live status to your channel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = state.autoSync, onCheckedChange = onAutoSync)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = webhookInput,
                    onValueChange = { webhookInput = it },
                    label = { Text("Discord Webhook URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveWebhook(webhookInput) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save URL") }
                    Button(
                        onClick = onSendNow,
                        modifier = Modifier.weight(1f)
                    ) { Text("Send now") }
                }
                state.lastSendResult?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            GlassCard(hazeState, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("3 · Rich Presence", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.sdkDetected) "SDK detected" else "Optional — requires Discord SDK .aar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = state.enabled, onCheckedChange = onToggleEnabled)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = appIdInput,
                        onValueChange = { appIdInput = it },
                        label = { Text("Application ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSaveAppId(appIdInput) }) { Text("Save") }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Inspecting device", "Monitoring CPU", "Battery check").forEach { txt ->
                        AssistChip(
                            onClick = { onActivity(txt) },
                            label = { Text(txt) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(title: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
private fun StackedInfo(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

private fun <T> Reading<T>.readingText(formatter: ((T) -> String)? = null): String = when (this) {
    is Reading.Available -> formatter?.invoke(value) ?: value.toString()
    Reading.Unavailable -> "Unavailable"
    Reading.RequiresRoot -> "Requires root"
    Reading.Restricted -> "Restricted"
}
