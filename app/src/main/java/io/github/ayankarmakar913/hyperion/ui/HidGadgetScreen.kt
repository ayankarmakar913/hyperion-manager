package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.data.HidGadgetRepository
import io.github.ayankarmakar913.hyperion.data.HidStatus
import io.github.ayankarmakar913.hyperion.ui.components.InfoRow
import io.github.ayankarmakar913.hyperion.ui.components.ResultDialog
import io.github.ayankarmakar913.hyperion.ui.components.SectionHeader
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionAmber
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionGreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionMuted
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionSurface
import kotlinx.coroutines.launch

@Composable
fun HidGadgetScreen() {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<HidStatus?>(null) }
    var pendingAction by remember { mutableStateOf<Triple<String, Boolean, Boolean>?>(null) }
    var confirmDisable by remember { mutableStateOf(false) }
    var dialogResult by remember { mutableStateOf<Triple<String, String, Color>?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            status = HidGadgetRepository.getStatus()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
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
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Virtual USB HID via Linux configfs (f_hid).",
                    style = MaterialTheme.typography.bodySmall,
                    color = HyperionMuted,
                )
                IconButton(onClick = { refresh() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            }

            SectionHeader("Gadget Status")

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = HyperionSurface),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val s = status
                    if (s == null) {
                        Text("Loading configfs status…", color = HyperionMuted)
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
                            if (s.hidg0Present) HyperionGreen else HyperionMuted,
                        )
                        InfoRow(
                            "/dev/hidg1 (mouse)",
                            if (s.hidg1Present) "present" else "absent",
                            if (s.hidg1Present) HyperionGreen else HyperionMuted,
                        )
                    }
                }
            }

            SectionHeader("Controls")

            Button(
                onClick = { pendingAction = Triple("Keyboard (hid.usb0, 63B boot descriptor)", true, false) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Keyboard, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enable Virtual Keyboard (hid.usb0)")
            }

            Button(
                onClick = { pendingAction = Triple("Mouse (hid.usb1, 52B boot descriptor)", false, true) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Mouse, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enable Virtual Mouse (hid.usb1)")
            }

            Button(
                onClick = { pendingAction = Triple("Keyboard + Mouse (hid.usb0 & hid.usb1)", true, true) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Usb, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enable Keyboard + Mouse")
            }

            OutlinedButton(
                onClick = { confirmDisable = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HyperionRed),
            ) {
                Icon(Icons.Filled.PowerSettingsNew, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Disable & Clean Up HID Gadget")
            }

            Text(
                text = "Note: Binding or unbinding UDC briefly disconnects USB and re-enumerates on the host. When attached to Android's g1 gadget, only hid.usb0/hid.usb1 are removed and UDC is restored.",
                style = MaterialTheme.typography.bodySmall,
                color = HyperionMuted,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(16.dp))
        }
    }

    pendingAction?.let { (label, kbd, mouse) ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text("Enable USB HID Gadget") },
            text = { Text("Enable $label?\n\nUSB will briefly re-enumerate.") },
            dismissButton = { TextButton(onClick = { pendingAction = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        pendingAction = null
                        scope.launch {
                            loading = true
                            val res = HidGadgetRepository.enable(kbd, mouse)
                            refresh()
                            dialogResult = if (res.isSuccess) {
                                Triple("HID Enabled", res.text.ifBlank { "HID enabled." }, HyperionGreen)
                            } else {
                                Triple("HID Enable Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                            }
                        }
                    },
                ) { Text("Enable") }
            },
        )
    }

    if (confirmDisable) {
        AlertDialog(
            onDismissRequest = { confirmDisable = false },
            title = { Text("Disable USB HID Gadget") },
            text = { Text("Remove hid.usb0 / hid.usb1 and clean up?\n\nUSB will briefly re-enumerate.") },
            dismissButton = { TextButton(onClick = { confirmDisable = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDisable = false
                        scope.launch {
                            loading = true
                            val res = HidGadgetRepository.disable()
                            refresh()
                            dialogResult = if (res.isSuccess) {
                                Triple("HID Disabled", res.text.ifBlank { "Cleaned up." }, HyperionAmber)
                            } else {
                                Triple("Cleanup Warnings", res.text, HyperionRed)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HyperionRed),
                ) { Text("Disable") }
            },
        )
    }

    dialogResult?.let { (title, message, color) ->
        ResultDialog(title = title, message = message, accent = color, onDismiss = { dialogResult = null })
    }
}
