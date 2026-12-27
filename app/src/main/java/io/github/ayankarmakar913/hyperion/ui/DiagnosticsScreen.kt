package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.data.DiagnosticsRepository
import io.github.ayankarmakar913.hyperion.data.HardwareDiagnostics
import io.github.ayankarmakar913.hyperion.data.KernelDiagnostics
import io.github.ayankarmakar913.hyperion.ui.components.EmptyCard
import io.github.ayankarmakar913.hyperion.ui.components.InfoRow
import io.github.ayankarmakar913.hyperion.ui.components.SectionHeader
import io.github.ayankarmakar913.hyperion.ui.components.StatusPill
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionAmber
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionCyan
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionGreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionMuted
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionSurface
import kotlinx.coroutines.launch

@Composable
fun DiagnosticsScreen() {
    val scope = rememberCoroutineScope()
    var subTab by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var kernelDiag by remember { mutableStateOf<KernelDiagnostics?>(null) }
    var hwDiag by remember { mutableStateOf<HardwareDiagnostics?>(null) }
    var filter by remember { mutableStateOf("ALL") }

    fun refresh() {
        scope.launch {
            loading = true
            if (subTab == 0) {
                kernelDiag = DiagnosticsRepository.getKernelDiagnostics()
            } else {
                hwDiag = DiagnosticsRepository.getHardwareDiagnostics()
            }
            loading = false
        }
    }

    LaunchedEffect(subTab) {
        if ((subTab == 0 && kernelDiag == null) || (subTab == 1 && hwDiag == null)) {
            refresh()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Kernel Config") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Hardware Scan") })
        }
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (subTab == 0) {
            KernelConfigList(
                diag = kernelDiag,
                filter = filter,
                onFilterChange = { filter = it },
                onRefresh = { refresh() },
            )
        } else {
            HardwareScanList(
                diag = hwDiag,
                onRefresh = { refresh() },
            )
        }
    }
}

@Composable
private fun KernelConfigList(
    diag: KernelDiagnostics?,
    filter: String,
    onFilterChange: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Kernel: ${diag?.uname ?: "loading…"}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = HyperionCyan,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            }
        }

        if (diag != null) {
            item { SectionHeader("Live Runtime Checks") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        for (chk in diag.runtimeChecks) {
                            InfoRow(
                                label = chk.label,
                                value = chk.detail,
                                valueColor = if (chk.ok) HyperionGreen else HyperionMuted,
                            )
                        }
                    }
                }
            }

            if (diag.configError != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Text(
                            text = diag.configError,
                            color = HyperionRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            } else {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        for (opt in listOf("ALL", "ON", "MOD", "OFF")) {
                            FilterChip(
                                selected = filter == opt,
                                onClick = { onFilterChange(opt) },
                                label = { Text(opt) },
                            )
                        }
                    }
                }

                val filtered = diag.configEntries.filter { filter == "ALL" || it.status == filter }
                val grouped = filtered.groupBy { it.group }
                for ((group, entries) in grouped) {
                    item { SectionHeader("$group (${entries.size})") }
                    items(entries, key = { it.key }) { entry ->
                        val color = when (entry.status) {
                            "ON" -> HyperionGreen
                            "MOD" -> HyperionAmber
                            else -> HyperionRed
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.key,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusPill(label = "${entry.status}=${entry.value}", color = color)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HardwareScanList(diag: HardwareDiagnostics?, onRefresh: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "USB, Net, ACM serial, Gamepads & dmesg firmware.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HyperionMuted,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            }
        }

        if (diag != null) {
            if (diag.unboundWarnings.isNotEmpty()) {
                item { SectionHeader("Unbound USB Interfaces") }
                items(diag.unboundWarnings) { warn ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Text(
                            text = "No driver bound: $warn",
                            color = HyperionAmber,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            item { SectionHeader("USB Devices (${diag.usbDevices.size})") }
            if (diag.usbDevices.isEmpty()) {
                item { EmptyCard("No USB devices detected.") }
            } else {
                items(diag.usbDevices, key = { it.busId }) { dev ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = dev.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusPill(
                                    label = dev.vidPid,
                                    color = if (dev.hasUnbound) HyperionAmber else HyperionCyan,
                                )
                            }
                            Text(
                                text = "bus ${dev.busId} • ${if (dev.drivers.isEmpty()) "no interfaces" else dev.drivers.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HyperionMuted,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }

            item { SectionHeader("Network Interfaces (${diag.netInterfaces.size})") }
            if (diag.netInterfaces.isEmpty()) {
                item { EmptyCard("No active non-loopback interfaces.") }
            } else {
                items(diag.netInterfaces, key = { it.name }) { ni ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ni.name, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "state=${ni.state} • drv=${ni.driver}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HyperionMuted,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            if (ni.isWifi) {
                                StatusPill("WIFI", HyperionGreen)
                            }
                        }
                    }
                }
            }

            item { SectionHeader("ACM Serial / Modems (/dev/ttyACM*)") }
            item {
                if (diag.acmDevices.isEmpty()) {
                    EmptyCard("(none connected)")
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            diag.acmDevices.forEach { Text(it, fontFamily = FontFamily.Monospace, color = HyperionGreen) }
                        }
                    }
                }
            }

            item { SectionHeader("Gamepads / Joysticks (/dev/input/js*)") }
            item {
                if (diag.gamepads.isEmpty()) {
                    EmptyCard("(none connected)")
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            diag.gamepads.forEach { Text(it, fontFamily = FontFamily.Monospace, color = HyperionGreen) }
                        }
                    }
                }
            }

            if (diag.firmwareMessages.isNotEmpty()) {
                item { SectionHeader("Recent Firmware Messages (dmesg)") }
                items(diag.firmwareMessages) { fw ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                    ) {
                        Text(
                            text = fw.line,
                            color = if (fw.isWarning) HyperionAmber else HyperionGreen,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
