package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.data.DiagnosticsRepository
import io.github.ayankarmakar913.hyperion.data.HardwareDiagnostics
import io.github.ayankarmakar913.hyperion.data.KernelDiagnostics
import io.github.ayankarmakar913.hyperion.ui.design.HyperionBadge
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionInfoRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionPullToRefresh
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.design.hyperionVerticalScrollbar
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import kotlinx.coroutines.launch

@Composable
fun DiagnosticsScreen(topClearance: Dp = 84.dp) {
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val backdrop = LocalAppBackdrop.current

    var loading by remember { mutableStateOf(false) }
    var missingOnly by remember { mutableStateOf(false) }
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

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    HyperionPullToRefresh(
        isRefreshing = loading,
        onRefresh = { refresh() },
        topInset = topClearance,
        modifier = Modifier.fillMaxSize(),
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hyperionVerticalScrollbar(scrollState, topPadding = topClearance + 2.dp, bottomPadding = 104.dp)
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HyperionSectionTitle(
                    title = "${s.kernelLabel}: ${kernelDiag?.uname ?: s.loading}",
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                HyperionIconButton(onClick = { refresh() }) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = s.refresh,
                        tint = colors.content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 1. Kernel Features (/proc/config.gz)
            HyperionCollapsibleCard(
                title = s.kernelFeaturesTitle,
                subtitle = kernelDiag?.let {
                    if (it.configError != null) it.configError
                    else {
                        val onCount = it.configEntries.count { e -> e.status == "ON" }
                        val missCount = it.configEntries.count { e -> e.status == "OFF" }
                        "$onCount ON • $missCount missing/off (${it.configEntries.size} total)"
                    }
                } ?: s.tapToInspect,
                initiallyExpanded = false,
            ) {
                val kd = kernelDiag
                if (kd == null) {
                    BasicText(
                        text = s.loading,
                        style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp),
                    )
                } else {
                    kd.runtimeChecks.forEach { chk ->
                        HyperionInfoRow(
                            label = chk.label,
                            value = chk.detail,
                            valueColor = if (chk.ok) colors.green else colors.contentSecondary,
                        )
                    }
                    if (kd.configError != null) {
                        Spacer(Modifier.height(6.dp))
                        BasicText(
                            text = kd.configError,
                            style = TextStyle(color = colors.red, fontSize = 12.sp),
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = s.showMissingOnly,
                                style = TextStyle(color = colors.content, fontSize = 13.sp),
                            )
                            HyperionToggle(
                                checked = missingOnly,
                                onCheckedChange = { missingOnly = it },
                                backdrop = backdrop,
                                accentColor = colors.toggle,
                            )
                        }
                        val filtered = if (missingOnly) {
                            kd.configEntries.filter { it.status == "OFF" }
                        } else {
                            kd.configEntries
                        }
                        if (filtered.isEmpty()) {
                            BasicText(
                                text = s.allFeaturesEnabled,
                                style = TextStyle(color = colors.green, fontSize = 12.5.sp),
                            )
                        } else {
                            filtered.groupBy { it.group }.forEach { (groupName, groupEntries) ->
                                HyperionSectionTitle(
                                    title = "$groupName (${groupEntries.size})",
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                )
                                groupEntries.forEach { entry ->
                                    val c = when (entry.status) {
                                        "ON" -> colors.green
                                        "MOD" -> colors.amber
                                        else -> colors.red
                                    }
                                    val badgeText = when (entry.value) {
                                        "missing" -> "MISS"
                                        else -> "${entry.status}=${entry.value}"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        BasicText(
                                            text = entry.key,
                                            style = TextStyle(
                                                color = colors.content,
                                                fontSize = 11.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        )
                                        HyperionBadge(label = badgeText, color = c)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. USB & Network Devices
            HyperionCollapsibleCard(
                title = s.usbNetDevicesTitle,
                subtitle = hwDiag?.let { "${it.usbDevices.size} USB • ${it.netInterfaces.size} net" } ?: s.tapToInspect,
                initiallyExpanded = false,
            ) {
                val hw = hwDiag
                if (hw == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else {
                    if (hw.usbDevices.isEmpty()) {
                        BasicText(s.noUsbDevices, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                    } else {
                        hw.usbDevices.forEach { dev ->
                            HyperionInfoRow(
                                label = "${dev.busId}  ${dev.name}",
                                value = dev.vidPid,
                                valueColor = if (dev.hasUnbound) colors.amber else colors.accent,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    hw.netInterfaces.forEach { ni ->
                        HyperionInfoRow(
                            label = "${ni.name}${if (ni.isWifi) " [WIFI]" else ""}",
                            value = "${ni.state} (${ni.driver})",
                            valueColor = if (ni.isWifi) colors.green else colors.content,
                        )
                    }
                }
            }

            // 3. ACM / Gamepads
            HyperionCollapsibleCard(
                title = s.acmGamepadsTitle,
                subtitle = hwDiag?.let { "${it.acmDevices.size} ACM • ${it.gamepads.size} js*" } ?: s.tapToInspect,
                initiallyExpanded = false,
            ) {
                val hw = hwDiag
                if (hw == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else {
                    BasicText(
                        text = if (hw.acmDevices.isEmpty()) "ACM serial: (none)" else "ACM: ${hw.acmDevices.joinToString(", ")}",
                        style = TextStyle(color = colors.content, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                    )
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = if (hw.gamepads.isEmpty()) "Gamepads: (none)" else "Gamepads: ${hw.gamepads.joinToString(", ")}",
                        style = TextStyle(color = colors.content, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                    )
                }
            }

            // 4. Firmware Warnings
            HyperionCollapsibleCard(
                title = s.firmwareWarningsTitle,
                subtitle = hwDiag?.let {
                    val wc = it.firmwareMessages.count { m -> m.isWarning } + it.unboundWarnings.size
                    "$wc warning(s)"
                } ?: s.tapToInspect,
                initiallyExpanded = false,
            ) {
                val hw = hwDiag
                if (hw == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else if (hw.unboundWarnings.isEmpty() && hw.firmwareMessages.isEmpty()) {
                    BasicText(s.noFirmwareWarnings, style = TextStyle(color = colors.green, fontSize = 12.5.sp))
                } else {
                    hw.unboundWarnings.forEach { w ->
                        BasicText(
                            text = "Unbound: $w",
                            style = TextStyle(color = colors.amber, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                    hw.firmwareMessages.forEach { fm ->
                        BasicText(
                            text = fm.line,
                            style = TextStyle(
                                color = if (fm.isWarning) colors.amber else colors.green,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                            ),
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
