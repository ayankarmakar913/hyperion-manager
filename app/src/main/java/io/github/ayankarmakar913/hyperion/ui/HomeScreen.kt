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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.ayankarmakar913.hyperion.data.DeviceInfoRepository
import io.github.ayankarmakar913.hyperion.data.HomeDeviceInfo
import io.github.ayankarmakar913.hyperion.ui.design.HyperionBadge
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionInfoRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionPullToRefresh
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.hyperionVerticalScrollbar
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(topClearance: Dp = 84.dp) {
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current

    var loading by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<HomeDeviceInfo?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            info = DeviceInfoRepository.loadHomeInfo()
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
                    title = info?.let { "${it.model} (${it.codename})" } ?: s.homeDeviceOs,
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

            // Hero Kernel Card
            HyperionCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BasicText(
                        text = info?.kernelRelease ?: s.loading,
                        style = TextStyle(
                            color = colors.content,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                    BasicText(
                        text = info?.kernelCompiler ?: "",
                        style = TextStyle(
                            color = colors.contentSecondary,
                            fontSize = 12.sp,
                        ),
                    )
                    val d = info
                    if (d != null) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HyperionBadge(
                                label = d.selinux.uppercase(),
                                color = if (d.selinux.equals("Enforcing", ignoreCase = true)) colors.green else colors.amber,
                            )
                            HyperionBadge(
                                label = d.arch,
                                color = colors.accent,
                            )
                            HyperionBadge(
                                label = d.uptime,
                                color = colors.contentSecondary,
                            )
                        }
                    }
                }
            }

            // 1. Device & OS (collapsible)
            HyperionCollapsibleCard(
                title = s.homeDeviceOs,
                subtitle = info?.let { "${it.model} • Android ${it.androidVersion}" } ?: s.loading,
                initiallyExpanded = false,
            ) {
                val d = info
                if (d == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else {
                    HyperionInfoRow(s.model, d.model)
                    HyperionInfoRow(s.codename, d.codename)
                    HyperionInfoRow(s.androidVersion, d.androidVersion)
                    HyperionInfoRow(s.securityPatch, d.securityPatch)
                    HyperionInfoRow(s.romBuild, d.romBuild)
                    HyperionInfoRow(s.architecture, d.arch)
                    HyperionInfoRow(s.selinux, d.selinux)
                    HyperionInfoRow(s.uptime, d.uptime)
                }
            }

            // 2. Kernel & Compiler (collapsible)
            HyperionCollapsibleCard(
                title = s.homeKernel,
                subtitle = info?.kernelRelease ?: s.loading,
                initiallyExpanded = false,
            ) {
                val d = info
                if (d == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else {
                    HyperionInfoRow(s.kernelRelease, d.kernelRelease, colors.accent)
                    HyperionInfoRow(s.kernelCompiler, d.kernelCompiler)
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = d.kernelFullVersion,
                        style = TextStyle(
                            color = colors.contentSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp,
                        ),
                    )
                }
            }

            // 3. Hyperion Stack (collapsible)
            HyperionCollapsibleCard(
                title = s.homeStack,
                subtitle = info?.rootProvider ?: s.loading,
                initiallyExpanded = false,
            ) {
                val d = info
                if (d == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else {
                    HyperionInfoRow(s.rootProvider, d.rootProvider, colors.green)
                    HyperionInfoRow(s.automountModule, d.autoMountModule)
                    HyperionDivider(modifier = Modifier.padding(vertical = 6.dp))
                    StackBadgeRow("KSU / BakaSU", d.ksuEnabled, colors.green, colors.amber, colors.red)
                    StackBadgeRow("SuSFS", d.susfsEnabled, colors.green, colors.amber, colors.red)
                    StackBadgeRow("NoMount", d.noMountEnabled, colors.green, colors.amber, colors.red)
                    StackBadgeRow("WireGuard", d.wireguardEnabled, colors.green, colors.amber, colors.red)
                    StackBadgeRow("dm-crypt (LUKS2)", d.dmCryptEnabled, colors.green, colors.amber, colors.red)
                }
            }

            // 4. Quick Status (collapsible)
            HyperionCollapsibleCard(
                title = s.homeQuickStatus,
                subtitle = info?.let { "RAM ${it.ramUsage}" } ?: s.loading,
                initiallyExpanded = false,
            ) {
                val d = info
                if (d == null) {
                    BasicText(s.loading, style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp))
                } else {
                    HyperionInfoRow(s.ramUsage, d.ramUsage)
                    HyperionInfoRow(s.internalStorage, d.dataStorage)
                    HyperionInfoRow(s.externalMounts, "${d.externalMountsCount}")
                    HyperionInfoRow(
                        s.activeHidNodes,
                        d.activeHidSummary,
                        if (d.activeHidSummary != "off") colors.green else colors.contentSecondary,
                    )
                    HyperionInfoRow(s.enabledSafRoots, "${d.enabledSafCount}")
                    HyperionInfoRow(
                        s.automountState,
                        if (d.autoMountEnabled) s.onLabel else s.offLabel,
                        if (d.autoMountEnabled) colors.green else colors.contentSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun StackBadgeRow(
    label: String,
    status: String,
    green: Color,
    amber: Color,
    red: Color,
) {
    val colors = LocalHyperionColors.current
    val badgeColor = when (status) {
        "ON" -> green
        "MOD" -> amber
        else -> red
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp),
        )
        HyperionBadge(label = status, color = badgeColor)
    }
}
