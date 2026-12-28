package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.data.DiagnosticsRepository
import io.github.ayankarmakar913.hyperion.data.HardwareDiagnostics
import io.github.ayankarmakar913.hyperion.data.KernelDiagnostics
import io.github.ayankarmakar913.hyperion.ui.components.CollapsibleMiuixCard
import io.github.ayankarmakar913.hyperion.ui.components.InfoRow
import io.github.ayankarmakar913.hyperion.ui.components.SectionHeader
import io.github.ayankarmakar913.hyperion.ui.components.StatusPill
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionAmber
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionGreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen() {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var kernelDiag by remember { mutableStateOf<KernelDiagnostics?>(null) }
    var hwDiag by remember { mutableStateOf<HardwareDiagnostics?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            kernelDiag = DiagnosticsRepository.getKernelDiagnostics()
            hwDiag = DiagnosticsRepository.getHardwareDiagnostics()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = loading,
            onRefresh = { refresh() },
            modifier = Modifier.fillMaxSize(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader("Kernel: ${kernelDiag?.uname ?: "loading…"}")
                IconButton(onClick = { refresh() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            }

            // 1. Kernel Features (/proc/config.gz)
            CollapsibleMiuixCard(
                title = "Kernel Features (/proc/config.gz)",
                subtitle = kernelDiag?.let {
                    if (it.configError != null) it.configError
                    else "${it.configEntries.count { e -> e.status == "ON" }} ON / ${it.configEntries.size} checked"
                } ?: "Tap to inspect",
                initiallyExpanded = false,
            ) {
                val kd = kernelDiag
                if (kd == null) {
                    Text("Loading…", style = MaterialTheme.typography.bodySmall)
                } else {
                    kd.runtimeChecks.forEach { chk ->
                        InfoRow(
                            label = chk.label,
                            value = chk.detail,
                            valueColor = if (chk.ok) HyperionGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (kd.configError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(kd.configError, color = HyperionRed, style = MaterialTheme.typography.bodySmall)
                    } else {
                        kd.configEntries.forEach { entry ->
                            val c = when (entry.status) {
                                "ON" -> HyperionGreen
                                "MOD" -> HyperionAmber
                                else -> HyperionRed
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.key,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusPill(label = "${entry.status}=${entry.value}", color = c)
                            }
                        }
                    }
                }
            }

            // 2. USB & Network Devices
            CollapsibleMiuixCard(
                title = "USB & Network Devices",
                subtitle = hwDiag?.let { "${it.usbDevices.size} USB • ${it.netInterfaces.size} net" } ?: "Tap to inspect",
                initiallyExpanded = false,
            ) {
                val hw = hwDiag
                if (hw == null) {
                    Text("Loading…", style = MaterialTheme.typography.bodySmall)
                } else {
                    if (hw.usbDevices.isEmpty()) {
                        Text("No USB devices.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        hw.usbDevices.forEach { dev ->
                            InfoRow(
                                label = "${dev.busId}  ${dev.name}",
                                value = dev.vidPid,
                                valueColor = if (dev.hasUnbound) HyperionAmber else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    hw.netInterfaces.forEach { ni ->
                        InfoRow(
                            label = "${ni.name}${if (ni.isWifi) " [WIFI]" else ""}",
                            value = "${ni.state} (${ni.driver})",
                            valueColor = if (ni.isWifi) HyperionGreen else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // 3. ACM / Gamepads
            CollapsibleMiuixCard(
                title = "ACM / Gamepads",
                subtitle = hwDiag?.let { "${it.acmDevices.size} ACM • ${it.gamepads.size} js*" } ?: "Tap to inspect",
                initiallyExpanded = false,
            ) {
                val hw = hwDiag
                if (hw == null) {
                    Text("Loading…", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(
                        text = if (hw.acmDevices.isEmpty()) "ACM serial: (none)" else "ACM: ${hw.acmDevices.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (hw.gamepads.isEmpty()) "Gamepads: (none)" else "Gamepads: ${hw.gamepads.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            // 4. Firmware Warnings
            CollapsibleMiuixCard(
                title = "Firmware Warnings",
                subtitle = hwDiag?.let {
                    val wc = it.firmwareMessages.count { m -> m.isWarning } + it.unboundWarnings.size
                    "$wc warning(s)"
                } ?: "Tap to inspect",
                initiallyExpanded = false,
            ) {
                val hw = hwDiag
                if (hw == null) {
                    Text("Loading…", style = MaterialTheme.typography.bodySmall)
                } else if (hw.unboundWarnings.isEmpty() && hw.firmwareMessages.isEmpty()) {
                    Text("No firmware or unbound USB warnings.", style = MaterialTheme.typography.bodySmall, color = HyperionGreen)
                } else {
                    hw.unboundWarnings.forEach { w ->
                        Text("Unbound: $w", color = HyperionAmber, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                    hw.firmwareMessages.forEach { fm ->
                        Text(
                            fm.line,
                            color = if (fm.isWarning) HyperionAmber else HyperionGreen,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
        }
    }
}
