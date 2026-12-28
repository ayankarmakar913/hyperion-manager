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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.data.HidGadgetRepository
import io.github.ayankarmakar913.hyperion.data.HidStatus
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidApplePullToRefresh
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidDivider
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidGlassCard
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidIconButton
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidInfoRow
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidResultDialog
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSectionTitle
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import kotlinx.coroutines.launch

@Composable
fun HidGadgetScreen(topClearance: Dp = 84.dp) {
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val backdrop = LocalAppBackdrop.current

    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<HidStatus?>(null) }
    var dialogResult by remember { mutableStateOf<Triple<String, String, Color>?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            status = HidGadgetRepository.getStatus()
            loading = false
        }
    }

    fun applyToggle(nextKbd: Boolean, nextMouse: Boolean) {
        scope.launch {
            loading = true
            val res = if (!nextKbd && !nextMouse) {
                HidGadgetRepository.disable()
            } else {
                HidGadgetRepository.disable()
                HidGadgetRepository.enable(nextKbd, nextMouse)
            }
            refresh()
            if (!res.isSuccess) {
                dialogResult = Triple("USB HID Error", res.text.ifBlank { "Exit ${res.code}" }, colors.red)
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val kbdOn = status?.hidg0Present == true || (status?.functions?.contains("hid.usb0") == true)
    val mouseOn = status?.hidg1Present == true || (status?.functions?.contains("hid.usb1") == true)

    LiquidApplePullToRefresh(
        isRefreshing = loading,
        onRefresh = { refresh() },
        topInset = topClearance,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidSectionTitle("Virtual USB HID")
                LiquidIconButton(onClick = { refresh() }) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh",
                        tint = colors.content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            LiquidGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        BasicText(
                            text = "Keyboard (hid.usb0)",
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "Standard 63-byte USB HID boot descriptor",
                            style = TextStyle(
                                color = colors.contentSecondary,
                                fontSize = 12.sp,
                            ),
                        )
                    }
                    LiquidToggle(
                        checked = kbdOn,
                        onCheckedChange = { applyToggle(it, mouseOn) },
                        backdrop = backdrop,
                        accentColor = colors.green,
                    )
                }
                LiquidDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        BasicText(
                            text = "Mouse (hid.usb1)",
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "Standard 52-byte USB HID boot descriptor",
                            style = TextStyle(
                                color = colors.contentSecondary,
                                fontSize = 12.sp,
                            ),
                        )
                    }
                    LiquidToggle(
                        checked = mouseOn,
                        onCheckedChange = { applyToggle(kbdOn, it) },
                        backdrop = backdrop,
                        accentColor = colors.green,
                    )
                }
            }

            LiquidCollapsibleCard(
                title = "Status & Details",
                subtitle = "configfs, UDC & /dev/hidg* nodes",
                initiallyExpanded = false,
            ) {
                val s = status
                if (s == null) {
                    BasicText(
                        text = "Loading status…",
                        style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp),
                    )
                } else {
                    LiquidInfoRow(
                        "configfs (/config)",
                        if (s.configfsMounted) "mounted" else "not mounted",
                        if (s.configfsMounted) colors.green else colors.red,
                    )
                    LiquidInfoRow("Available UDC", s.availableUdc.ifBlank { "(none)" })
                    LiquidInfoRow(
                        "Active gadget",
                        if (s.activeGadget.isBlank()) "(none)"
                        else "${s.activeGadget.substringAfterLast('/')} [${if (s.isStandalone) "standalone" else "Android"}]",
                    )
                    LiquidInfoRow("Bound UDC", s.boundUdc.ifBlank { "(unbound)" })
                    LiquidInfoRow(
                        "Functions",
                        if (s.functions.isEmpty()) "(none)" else s.functions.joinToString(", "),
                    )
                    LiquidInfoRow(
                        "/dev/hidg0 (keyboard)",
                        if (s.hidg0Present) "present" else "absent",
                        if (s.hidg0Present) colors.green else colors.contentSecondary,
                    )
                    LiquidInfoRow(
                        "/dev/hidg1 (mouse)",
                        if (s.hidg1Present) "present" else "absent",
                        if (s.hidg1Present) colors.green else colors.contentSecondary,
                    )
                }
            }
        }
    }

    dialogResult?.let { (title, message, color) ->
        LiquidResultDialog(
            title = title,
            message = message,
            accent = color,
            onDismiss = { dialogResult = null },
        )
    }
}
