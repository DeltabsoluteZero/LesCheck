package dev.lescheck.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var appIdInput by remember(discord.applicationId) { mutableStateOf(discord.applicationId) }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientMeshBackground(
            modifier = Modifier.hazeSource(hazeState),
            primary = MaterialTheme.colorScheme.primary,
            tertiary = MaterialTheme.colorScheme.tertiary,
            secondary = MaterialTheme.colorScheme.secondary
        )

        Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { inner ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "LesCheck",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Honest device diagnostics · frosted glass",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                }

                item {
                    GlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                        Text("Live Monitor", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        InfoRow("CPU load", snap.cpuUsagePercent.readingText { it?.let { "$it%" } ?: "" })
                        InfoRow("CPU cores", snap.cpuCores.readingText())
                        InfoRow("RAM used", snap.ramUsedMb.readingText { it?.let { "$it MB" } ?: "" })
                        InfoRow("RAM total", snap.ramTotalMb.readingText { it?.let { "$it MB" } ?: "" })
                        InfoRow("Battery", snap.batteryPercent.readingText { it?.let { "$it%" } ?: "" })
                        InfoRow("Battery temp", snap.batteryTempC.readingText { it?.let { "%.1f °C".format(it) } ?: "" })
                        InfoRow("Battery health", snap.batteryHealth.readingText())
                        InfoRow("Storage", snap.storageFreeGb.readingText())
                        InfoRow("Uptime", snap.uptime.readingText())
                    }
                }

                item {
                    GlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                        Text("Hardware & System", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Device", snap.deviceModel.readingText())
                        InfoRow("OS", snap.androidVersion.readingText())
                        InfoRow("ABI", snap.abi.readingText())
                        InfoRow("Kernel", snap.kernel.readingText())
                        InfoRow("OpenGL ES", snap.glEsVersion.readingText())
                        InfoRow("Display", snap.displaySummary.readingText())
                        InfoRow("Sensors", snap.sensorsCount.readingText())
                        InfoRow("Root check", snap.rootStatus.readingText())
                    }
                }

                item {
                    GlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Discord Rich Presence", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = discord.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = discord.enabled,
                                onCheckedChange = viewModel::setDiscordEnabled
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = appIdInput,
                                onValueChange = { appIdInput = it },
                                label = { Text("Discord App ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { viewModel.setApplicationId(appIdInput) }) {
                                Text("Save")
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "SDK: ${if (discord.sdkDetected) "detected (${discord.sdkClassName})" else "drop discord_partner_sdk.aar into libs/"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (discord.enabled) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Inspecting device", "Monitoring CPU", "Battery check", "Network check").forEach { txt ->
                                    AssistChip(
                                        onClick = { viewModel.setDiscordActivity(txt) },
                                        label = { Text(txt) },
                                        colors = AssistChipDefaults.assistChipColors()
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "No fake data: unavailable values show reason codes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.62f)
        )
    }
}

private fun <T> Reading<T>.readingText(formatter: ((T?) -> String)? = null): String = when (this) {
    is Reading.Available -> formatter?.invoke(value) ?: value.toString()
    Reading.Unavailable -> "Unavailable"
    Reading.RequiresRoot -> "Requires root"
    Reading.Restricted -> "Restricted"
}
