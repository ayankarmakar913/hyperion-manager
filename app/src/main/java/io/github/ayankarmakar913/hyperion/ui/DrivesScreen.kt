package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Eject
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.data.BlockDevice
import io.github.ayankarmakar913.hyperion.data.DrivesRepository
import io.github.ayankarmakar913.hyperion.data.ExternalMount
import io.github.ayankarmakar913.hyperion.data.HelperStatus
import io.github.ayankarmakar913.hyperion.ui.components.EmptyCard
import io.github.ayankarmakar913.hyperion.ui.components.ResultDialog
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
fun DrivesScreen() {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<BlockDevice>>(emptyList()) }
    var mounts by remember { mutableStateOf<List<ExternalMount>>(emptyList()) }
    var autoMountEnabled by remember { mutableStateOf(true) }

    var mountTarget by remember { mutableStateOf<BlockDevice?>(null) }
    var formatTarget by remember { mutableStateOf<BlockDevice?>(null) }
    var unmountTarget by remember { mutableStateOf<ExternalMount?>(null) }
    var showCifsDialog by remember { mutableStateOf(false) }
    var showNfsDialog by remember { mutableStateOf(false) }
    var helpersResult by remember { mutableStateOf<List<HelperStatus>?>(null) }
    var dialogResult by remember { mutableStateOf<Triple<String, String, Color>?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            devices = DrivesRepository.detectRemovableBlocks()
            mounts = DrivesRepository.getExternalMounts()
            autoMountEnabled = DrivesRepository.getAutoMountEnabled()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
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
                        text = "Internal mmcblk0* / dm-* / zram* hard-blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HyperionMuted,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = HyperionSurface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hyperion Auto-Mount",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Synced with /data/adb/hyperion-ctl/state.json",
                                style = MaterialTheme.typography.bodySmall,
                                color = HyperionMuted,
                            )
                        }
                        Switch(
                            checked = autoMountEnabled,
                            onCheckedChange = { next ->
                                autoMountEnabled = next
                                scope.launch {
                                    val res = DrivesRepository.setAutoMountEnabled(next)
                                    if (!res.isSuccess) {
                                        autoMountEnabled = !next
                                        dialogResult = Triple("Auto-Mount Error", res.text, HyperionRed)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            item { SectionHeader("External Block Devices (${devices.size})") }

            if (devices.isEmpty()) {
                item {
                    EmptyCard("No SD card (mmcblk1*) or USB OTG (sd*) block devices detected.")
                }
            } else {
                items(devices, key = { it.name }) { dev ->
                    BlockDeviceCard(
                        dev = dev,
                        onMount = { mountTarget = dev },
                        onFormat = { formatTarget = dev },
                    )
                }
            }

            item { SectionHeader("External & Network Mounts (${mounts.size})") }

            if (mounts.isEmpty()) {
                item { EmptyCard("No active /mnt/, /storage/, or network mounts.") }
            } else {
                items(mounts, key = { "${it.source}:${it.target}" }) { mnt ->
                    MountCard(mnt = mnt, onUnmount = { unmountTarget = mnt })
                }
            }

            item { SectionHeader("Network Shares & Tools") }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showCifsDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Cloud, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("CIFS / SMB")
                    }
                    OutlinedButton(
                        onClick = { showNfsDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Cloud, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("NFS")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            loading = true
                            helpersResult = DrivesRepository.checkHelpers()
                            loading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Check Filesystem Helper Binaries")
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    mountTarget?.let { dev ->
        MountDeviceDialog(
            dev = dev,
            onDismiss = { mountTarget = null },
            onConfirm = { fs, mnt, ro ->
                mountTarget = null
                scope.launch {
                    loading = true
                    val res = DrivesRepository.mountDevice(dev, fs, mnt, ro)
                    refresh()
                    dialogResult = if (res.isSuccess) {
                        Triple("Mounted", "${dev.path}\n-> $mnt ($fs${if (ro) ", ro" else ""})", HyperionGreen)
                    } else {
                        Triple("Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                    }
                }
            },
        )
    }

    formatTarget?.let { dev ->
        FormatDeviceDialog(
            dev = dev,
            onDismiss = { formatTarget = null },
            onConfirm = { fs ->
                formatTarget = null
                scope.launch {
                    loading = true
                    val res = DrivesRepository.formatDevice(dev, fs)
                    refresh()
                    dialogResult = if (res.isSuccess) {
                        Triple("Format Complete", "Formatted ${dev.path} as $fs.\n\n${res.text}", HyperionGreen)
                    } else {
                        Triple("Format Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                    }
                }
            },
        )
    }

    unmountTarget?.let { mnt ->
        var lazy by remember(mnt) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { unmountTarget = null },
            title = { Text("Confirm Unmount") },
            text = {
                Column {
                    Text("Unmount:\n${mnt.target}\n(${mnt.source} [${mnt.fsType}])", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { lazy = !lazy },
                    ) {
                        Checkbox(checked = lazy, onCheckedChange = { lazy = it })
                        Text("Lazy unmount (umount -l)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { unmountTarget = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        unmountTarget = null
                        scope.launch {
                            loading = true
                            val res = DrivesRepository.unmountPath(mnt.target, lazy)
                            refresh()
                            dialogResult = if (res.isSuccess) {
                                Triple(
                                    if (lazy) "Lazy Unmount Requested" else "Unmounted",
                                    "${mnt.target} unmounted.",
                                    if (lazy) HyperionAmber else HyperionGreen,
                                )
                            } else {
                                Triple("Unmount Failed", res.text.ifBlank { "Device busy or error (exit ${res.code})." }, HyperionRed)
                            }
                        }
                    },
                ) { Text("Unmount") }
            },
        )
    }

    if (showCifsDialog) {
        CifsMountDialog(
            onDismiss = { showCifsDialog = false },
            onConfirm = { share, mnt, user, pass, vers ->
                showCifsDialog = false
                scope.launch {
                    loading = true
                    val res = DrivesRepository.mountCifs(share, mnt, user, pass, vers)
                    refresh()
                    dialogResult = if (res.isSuccess) {
                        Triple("CIFS Mounted", "$share -> $mnt", HyperionGreen)
                    } else {
                        Triple("CIFS Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                    }
                }
            },
        )
    }

    if (showNfsDialog) {
        NfsMountDialog(
            onDismiss = { showNfsDialog = false },
            onConfirm = { exportPath, mnt, opts ->
                showNfsDialog = false
                scope.launch {
                    loading = true
                    val res = DrivesRepository.mountNfs(exportPath, mnt, opts)
                    refresh()
                    dialogResult = if (res.isSuccess) {
                        Triple("NFS Mounted", "$exportPath -> $mnt", HyperionGreen)
                    } else {
                        Triple("NFS Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                    }
                }
            },
        )
    }

    helpersResult?.let { list ->
        val missingPkgs = list.filterNot { it.installed }.map { it.termuxPkg }.distinct().sorted()
        val msg = buildString {
            for (h in list) {
                val tag = if (h.installed) "[OK]  " else "[MISS]"
                appendLine("$tag ${h.binary.padEnd(13)} ${h.description}")
                if (!h.installed) appendLine("       -> pkg: ${h.termuxPkg}")
            }
            if (missingPkgs.isNotEmpty()) {
                appendLine()
                appendLine("Install in non-root Termux:")
                appendLine("pkg install ${missingPkgs.joinToString(" ")}")
            }
        }
        ResultDialog(
            title = "Filesystem Helpers",
            message = msg,
            accent = if (missingPkgs.isEmpty()) HyperionGreen else HyperionAmber,
            onDismiss = { helpersResult = null },
        )
    }

    dialogResult?.let { (title, message, color) ->
        ResultDialog(title = title, message = message, accent = color, onDismiss = { dialogResult = null })
    }
}

@Composable
private fun BlockDeviceCard(dev: BlockDevice, onMount: () -> Unit, onFormat: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${dev.name}  (${dev.sizeHuman})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusPill(
                    label = if (dev.mounts.isNotEmpty()) "MOUNTED" else dev.fsType.uppercase(),
                    color = if (dev.mounts.isNotEmpty()) HyperionGreen else HyperionCyan,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(dev.path)
                    append(if (dev.isPartition) " • Partition" else " • Whole disk")
                    if (dev.readOnly) append(" • RO")
                    if (dev.label.isNotBlank()) append(" • \"${dev.label}\"")
                },
                style = MaterialTheme.typography.bodySmall,
                color = HyperionMuted,
                fontFamily = FontFamily.Monospace,
            )
            if (dev.mounts.isNotEmpty()) {
                Text(
                    text = "Mounted: ${dev.mounts.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HyperionGreen,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onMount, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Mount")
                }
                OutlinedButton(
                    onClick = onFormat,
                    modifier = Modifier.weight(1f),
                    enabled = dev.mounts.isEmpty() && !dev.readOnly,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HyperionRed),
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Format")
                }
            }
        }
    }
}

@Composable
private fun MountCard(mnt: ExternalMount, onUnmount: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = HyperionSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mnt.target,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "${mnt.source} [${mnt.fsType}]",
                    style = MaterialTheme.typography.bodySmall,
                    color = HyperionMuted,
                    fontFamily = FontFamily.Monospace,
                )
            }
            IconButton(onClick = onUnmount) {
                Icon(Icons.Filled.Eject, contentDescription = "Unmount", tint = HyperionAmber)
            }
        }
    }
}

@Composable
private fun MountDeviceDialog(
    dev: BlockDevice,
    onDismiss: () -> Unit,
    onConfirm: (fs: String, mnt: String, ro: Boolean) -> Unit,
) {
    var selectedFs by remember { mutableStateOf("auto") }
    val defaultName = remember(dev) {
        DrivesRepository.sanitizeName(dev.label).ifBlank { dev.name }
    }
    var mnt by remember { mutableStateOf("${DrivesRepository.DEFAULT_MNT_ROOT}/$defaultName") }
    var ro by remember { mutableStateOf(dev.readOnly) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mount ${dev.name}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = mnt,
                    onValueChange = { mnt = it },
                    label = { Text("Mountpoint") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { ro = !ro },
                ) {
                    Checkbox(
                        checked = ro || selectedFs == "iso9660" || selectedFs == "udf",
                        onCheckedChange = { ro = it },
                        enabled = selectedFs != "iso9660" && selectedFs != "udf",
                    )
                    Text("Read-only (-o ro)", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                Text("Filesystem:", style = MaterialTheme.typography.labelMedium, color = HyperionCyan)
                for ((key, label) in DrivesRepository.MOUNT_FS_OPTIONS) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFs = key },
                    ) {
                        RadioButton(selected = selectedFs == key, onClick = { selectedFs = key })
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { onConfirm(selectedFs, mnt.trim(), ro) }) { Text("Mount") }
        },
    )
}

@Composable
private fun FormatDeviceDialog(
    dev: BlockDevice,
    onDismiss: () -> Unit,
    onConfirm: (fs: String) -> Unit,
) {
    var selectedFs by remember { mutableStateOf("exfat") }
    var confirmWord by remember { mutableStateOf("") }

    val blockedReason = when {
        DrivesRepository.isInternalBlock(dev.name) -> "Internal/protected device is blocked."
        dev.mounts.isNotEmpty() -> "Device is mounted. Unmount it first."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("FORMAT ${dev.name}", color = HyperionRed, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (blockedReason != null) {
                    Text(blockedReason, color = HyperionRed, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        "PERMANENT DATA LOSS WARNING\nDevice: ${dev.path} (${dev.sizeHuman})\nCurrent: ${dev.fsType}${if (dev.label.isNotBlank()) " \"${dev.label}\"" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = HyperionAmber,
                        fontFamily = FontFamily.Monospace,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "ISO9660 and UDF are read-only optical formats (mount only).",
                        style = MaterialTheme.typography.labelSmall,
                        color = HyperionMuted,
                    )
                    Spacer(Modifier.height(4.dp))
                    for ((key, spec) in DrivesRepository.FORMAT_FS_OPTIONS) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedFs = key },
                        ) {
                            RadioButton(selected = selectedFs == key, onClick = { selectedFs = key })
                            Text(spec.third, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmWord,
                        onValueChange = { confirmWord = it },
                        label = { Text("Type FORMAT to confirm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedFs) },
                enabled = blockedReason == null && confirmWord == "FORMAT",
                colors = ButtonDefaults.buttonColors(containerColor = HyperionRed),
            ) { Text("Format") }
        },
    )
}

@Composable
private fun CifsMountDialog(
    onDismiss: () -> Unit,
    onConfirm: (share: String, mnt: String, user: String, pass: String, vers: String) -> Unit,
) {
    var share by remember { mutableStateOf("//") }
    var mnt by remember { mutableStateOf("${DrivesRepository.DEFAULT_MNT_ROOT}/smb") }
    var user by remember { mutableStateOf("guest") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var vers by remember { mutableStateOf("3.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mount CIFS / SMB Share") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = share, onValueChange = { share = it }, label = { Text("Share (//ip/Share)") }, singleLine = true)
                OutlinedTextField(value = mnt, onValueChange = { mnt = it }, label = { Text("Mountpoint") }, singleLine = true)
                OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Username (or guest)") }, singleLine = true)
                if (user.isNotBlank() && !user.equals("guest", ignoreCase = true)) {
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password",
                                )
                            }
                        },
                    )
                }
                OutlinedTextField(value = vers, onValueChange = { vers = it }, label = { Text("SMB Version (3.0, 2.1, or empty)") }, singleLine = true)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { onConfirm(share, mnt, user, pass, vers) }) { Text("Mount") }
        },
    )
}

@Composable
private fun NfsMountDialog(
    onDismiss: () -> Unit,
    onConfirm: (exportPath: String, mnt: String, opts: String) -> Unit,
) {
    var exportPath by remember { mutableStateOf("") }
    var mnt by remember { mutableStateOf("${DrivesRepository.DEFAULT_MNT_ROOT}/nfs") }
    var opts by remember { mutableStateOf("nolock,vers=3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mount NFS Export") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = exportPath, onValueChange = { exportPath = it }, label = { Text("Export (ip:/path)") }, singleLine = true)
                OutlinedTextField(value = mnt, onValueChange = { mnt = it }, label = { Text("Mountpoint") }, singleLine = true)
                OutlinedTextField(value = opts, onValueChange = { opts = it }, label = { Text("Options") }, singleLine = true)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { onConfirm(exportPath, mnt, opts) }) { Text("Mount") }
        },
    )
}
