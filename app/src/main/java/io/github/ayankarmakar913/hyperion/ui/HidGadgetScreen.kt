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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.data.HidGadgetRepository
import io.github.ayankarmakar913.hyperion.data.HidStatus
import io.github.ayankarmakar913.hyperion.ui.components.CollapsibleMiuixCard
import io.github.ayankarmakar913.hyperion.ui.components.InfoRow
import io.github.ayankarmakar913.hyperion.ui.components.MiuixSectionCard
import io.github.ayankarmakar913.hyperion.ui.components.ResultDialog
import io.github.ayankarmakar913.hyperion.ui.components.SectionHeader
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionGreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HidGadgetScreen() {
    val scope = rememberCoroutineScope()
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
                dialogResult = Triple("USB HID Error", res.text.ifBlank { "Exit ${res.code}" }, HyperionRed)
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val kbdOn = status?.hidg0Present == true || (status?.functions?.contains("hid.usb0") == true)
    val mouseOn = status?.hidg1Present == true || (status?.functions?.contains("hid.usb1") == true)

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
                SectionHeader("Virtual USB HID")
                IconButton(onClick = { refresh() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            }

            MiuixSectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Keyboard (hid.usb0)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Standard 63-byte USB HID boot descriptor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = kbdOn,
                        onCheckedChange = { applyToggle(it, mouseOn) },
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mouse (hid.usb1)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Standard 52-byte USB HID boot descriptor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = mouseOn,
                        onCheckedChange = { applyToggle(kbdOn, it) },
                    )
                }
            }

            CollapsibleMiuixCard(
                title = "Status & Details",
                subtitle = "configfs, UDC & /dev/hidg* nodes",
                initiallyExpanded = false,
            ) {
                val s = status
                if (s == null) {
                    Text("Loading status…", style = MaterialTheme.typography.bodySmall)
                } else {
                    InfoRow(
                        "configfs (/config)",
                        if (s.configfsMounted) "mounted" else "not mounted",
                        if (s.configfsMounted) HyperionGreen else HyperionRed,
                    )
                    InfoRow("Available UDC", s.availableUdc.ifBlank { "(none)" })
                    InfoRow(
                        "Active gadget",
                        if (s.activeGadget.isBlank()) "(none)"
                        else "${s.activeGadget.substringAfterLast('/')} [${if (s.isStandalone) "standalone" else "Android"}]",
                    )
                    InfoRow("Bound UDC", s.boundUdc.ifBlank { "(unbound)" })
                    InfoRow(
                        "Functions",
                        if (s.functions.isEmpty()) "(none)" else s.functions.joinToString(", "),
                    )
                    InfoRow(
                        "/dev/hidg0 (keyboard)",
                        if (s.hidg0Present) "present" else "absent",
                        if (s.hidg0Present) HyperionGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    InfoRow(
                        "/dev/hidg1 (mouse)",
                        if (s.hidg1Present) "present" else "absent",
                        if (s.hidg1Present) HyperionGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
        }
    }

    dialogResult?.let { (title, message, color) ->
        ResultDialog(title = title, message = message, accent = color, onDismiss = { dialogResult = null })
    }
}
