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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.data.BlockDevice
import io.github.ayankarmakar913.hyperion.data.DrivesRepository
import io.github.ayankarmakar913.hyperion.data.ExternalMount
import io.github.ayankarmakar913.hyperion.data.HelperStatus
import io.github.ayankarmakar913.hyperion.data.HyperionStateStore
import android.content.Intent
import io.github.ayankarmakar913.hyperion.luks.LuksNotifications
import io.github.ayankarmakar913.hyperion.luks.LuksRepository
import io.github.ayankarmakar913.hyperion.luks.UnlockLuksActivity
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import io.github.ayankarmakar913.hyperion.saf.HyperionDocumentsProvider
import io.github.ayankarmakar913.hyperion.ui.components.CollapsibleMiuixCard
import io.github.ayankarmakar913.hyperion.ui.components.InfoRow
import io.github.ayankarmakar913.hyperion.ui.components.MiuixSectionCard
import io.github.ayankarmakar913.hyperion.ui.components.ResultDialog
import io.github.ayankarmakar913.hyperion.ui.components.SectionHeader
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionAmber
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionGreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrivesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<BlockDevice>>(emptyList()) }
    var networkMounts by remember { mutableStateOf<List<ExternalMount>>(emptyList()) }
    var allExternalMounts by remember { mutableStateOf<List<ExternalMount>>(emptyList()) }
    var safRoots by remember { mutableStateOf<List<String>>(emptyList()) }
    var autoMountEnabled by remember { mutableStateOf(true) }
    var helpers by remember { mutableStateOf<List<HelperStatus>>(emptyList()) }
    val logs = remember { mutableStateListOf<String>() }

    var mountTarget by remember { mutableStateOf<BlockDevice?>(null) }
    var detailTarget by remember { mutableStateOf<BlockDevice?>(null) }
    var formatTarget by remember { mutableStateOf<BlockDevice?>(null) }
    var unmountTarget by remember { mutableStateOf<String?>(null) }
    var showCifsDialog by remember { mutableStateOf(false) }
    var showNfsDialog by remember { mutableStateOf(false) }
    var showAddSafDialog by remember { mutableStateOf(false) }
    var dialogResult by remember { mutableStateOf<Triple<String, String, Color>?>(null) }

    fun addLog(msg: String) {
        logs.add(0, msg)
        if (logs.size > 40) logs.removeAt(logs.lastIndex)
    }

    fun refresh(notifySaf: Boolean = false) {
        scope.launch {
            loading = true
            devices = DrivesRepository.detectRemovableBlocks()
            networkMounts = DrivesRepository.getNetworkMounts()
            allExternalMounts = DrivesRepository.getExternalMounts()
            safRoots = HyperionStateStore.getSafRoots()
            autoMountEnabled = DrivesRepository.getAutoMountEnabled()
            loading = false
            if (notifySaf) {
                HyperionDocumentsProvider.notifyRootsChanged(context)
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = loading,
            onRefresh = { refresh() },
            modifier = Modifier.fillMaxSize(),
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
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader("Settings")
                    IconButton(onClick = { refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                }
            }

            // 1. Settings Card: Hyperion Auto-Mount
            item {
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
                                text = "Hyperion Auto-Mount",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Shared toggle (/data/adb/hyperion-ctl/state.json)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = autoMountEnabled,
                            onCheckedChange = { next ->
                                autoMountEnabled = next
                                scope.launch {
                                    val res = DrivesRepository.setAutoMountEnabled(next)
                                    if (res.isSuccess) {
                                        addLog("Auto-Mount set to ${if (next) "ON" else "OFF"}")
                                    } else {
                                        autoMountEnabled = !next
                                        addLog("Auto-Mount error: ${res.text}")
                                        dialogResult = Triple("Auto-Mount Error", res.text, HyperionRed)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            // 2. External Drives Card
            item { SectionHeader("External Drives (${devices.size})") }
            item {
                MiuixSectionCard {
                    if (devices.isEmpty()) {
                        Text(
                            text = "No SD card (mmcblk1*) or USB OTG (sd*) drives detected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        devices.forEachIndexed { idx, dev ->
                            val isMounted = dev.mounts.isNotEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { detailTarget = dev }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dev.label.ifBlank { dev.name }}  •  ${dev.sizeHuman}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = if (isMounted) {
                                            dev.mounts.first()
                                        } else {
                                            "${dev.path}  •  ${dev.fsType}${if (dev.readOnly) " (RO)" else ""}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isMounted) HyperionGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                Switch(
                                    checked = isMounted,
                                    onCheckedChange = { wantMount ->
                                        if (wantMount) {
                                            if (dev.fsType.equals("crypto_LUKS", ignoreCase = true) ||
                                                dev.fsType.equals("crypt_LUKS", ignoreCase = true)
                                            ) {
                                                scope.launch {
                                                    val uRes = RootShell.exec(
                                                        "blkid -s UUID -o value ${shQuote(dev.path)} 2>/dev/null | head -n 1"
                                                    )
                                                    val uuid = uRes.out.firstOrNull()?.trim().orEmpty()
                                                    context.startActivity(
                                                        Intent(context, UnlockLuksActivity::class.java).apply {
                                                            putExtra(UnlockLuksActivity.EXTRA_DEVICE, dev.path)
                                                            putExtra(UnlockLuksActivity.EXTRA_UUID, uuid)
                                                        }
                                                    )
                                                }
                                            } else {
                                                mountTarget = dev
                                            }
                                        } else {
                                            if (dev.fsType.equals("crypto_LUKS", ignoreCase = true) ||
                                                dev.fsType.equals("crypt_LUKS", ignoreCase = true)
                                            ) {
                                                scope.launch {
                                                    loading = true
                                                    val uRes = RootShell.exec(
                                                        "blkid -s UUID -o value ${shQuote(dev.path)} 2>/dev/null | head -n 1"
                                                    )
                                                    val uuid = uRes.out.firstOrNull()?.trim().orEmpty()
                                                    val mapper = LuksRepository.defaultMapperName(uuid)
                                                    val mnt = dev.mounts.firstOrNull()?.substringBefore(" (").orEmpty()
                                                    val res = LuksRepository.lockAndEject(context, uuid, mapper, mnt)
                                                    if (res.isSuccess) {
                                                        LuksNotifications.cancelMounted(context, uuid, mapper)
                                                        LuksNotifications.cancelUnlockPrompt(context, uuid, device = dev.path)
                                                        addLog("Locked & ejected ${dev.name} ($mapper)")
                                                    } else {
                                                        dialogResult = Triple("Lock Failed", res.text.ifBlank { "Exit ${res.code}" }, HyperionRed)
                                                    }
                                                    refresh(notifySaf = true)
                                                }
                                            } else {
                                                val target = dev.mounts.firstOrNull()?.substringBefore(" (")
                                                if (target != null) unmountTarget = target
                                            }
                                        }
                                    },
                                )
                            }
                            if (idx < devices.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Network Shares Card
            item { SectionHeader("Network Shares") }
            item {
                MiuixSectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCifsDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Add SMB / CIFS Share", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showNfsDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Add NFS Export", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    if (networkMounts.isNotEmpty()) {
                        networkMounts.forEach { mnt ->
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mnt.target,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                    Text(
                                        text = "${mnt.source} [${mnt.fsType}]",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = true,
                                    onCheckedChange = { if (!it) unmountTarget = mnt.target },
                                )
                            }
                        }
                    }
                }
            }

            // 4. SAF Directories Card
            item { SectionHeader("SAF Directories (${safRoots.size})") }
            item {
                MiuixSectionCard {
                    if (safRoots.isEmpty()) {
                        Text(
                            text = "No directories exposed to Android's system file picker yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    } else {
                        safRoots.forEachIndexed { idx, rootPath ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rootPath.substringAfterLast('/').ifBlank { rootPath },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = rootPath,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                Switch(
                                    checked = true,
                                    onCheckedChange = { enabled ->
                                        if (!enabled) {
                                            scope.launch {
                                                val res = HyperionStateStore.removeSafRoot(rootPath)
                                                if (res.isSuccess) {
                                                    addLog("Removed SAF root: $rootPath")
                                                    refresh(notifySaf = true)
                                                } else {
                                                    addLog("Failed to remove SAF root: ${res.text}")
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                            if (idx < safRoots.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAddSafDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Add Directory to SAF",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // 5. Collapsible Logs & Helpers Card (closed by default)
            item {
                CollapsibleMiuixCard(
                    title = "Logs & Helpers",
                    subtitle = "Filesystem tools & recent actions (${logs.size})",
                    initiallyExpanded = false,
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                loading = true
                                helpers = DrivesRepository.checkHelpers()
                                loading = false
                                addLog("Checked ${helpers.size} filesystem helper binaries")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Check Helper Binaries")
                    }
                    if (helpers.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        val missing = helpers.filterNot { it.installed }.map { it.termuxPkg }.distinct().sorted()
                        helpers.forEach { h ->
                            InfoRow(
                                label = h.binary,
                                value = if (h.installed) "OK" else "pkg: ${h.termuxPkg}",
                                valueColor = if (h.installed) HyperionGreen else HyperionAmber,
                            )
                        }
                        if (missing.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Termux (non-root): pkg install ${missing.joinToString(" ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = HyperionAmber,
                            )
                        }
                    }
                    if (logs.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        logs.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
        }
    }

    // Drive details & Format dialog
    detailTarget?.let { dev ->
        AlertDialog(
            onDismissRequest = { detailTarget = null },
            title = { Text(dev.name) },
            text = {
                Column {
                    InfoRow("Path", dev.path)
                    InfoRow("Size", dev.sizeHuman)
                    InfoRow("Filesystem", dev.fsType)
                    InfoRow("Label", dev.label.ifBlank { "(none)" })
                    InfoRow("Read-only", if (dev.readOnly) "yes" else "no")
                    InfoRow("Mounts", dev.mounts.joinToString(", ").ifBlank { "(not mounted)" })
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        detailTarget = null
                        formatTarget = dev
                    },
                    enabled = dev.mounts.isEmpty() && !dev.readOnly && !DrivesRepository.isInternalBlock(dev.name),
                    colors = ButtonDefaults.textButtonColors(contentColor = HyperionRed),
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Format")
                }
            },
            confirmButton = {
                TextButton(onClick = { detailTarget = null }) { Text("Close") }
            },
        )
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
                    addLog(if (res.isSuccess) "Mounted ${dev.name} -> $mnt" else "Mount failed ${dev.name}: ${res.text}")
                    refresh(notifySaf = true)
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
                    addLog(if (res.isSuccess) "Formatted ${dev.name} as $fs" else "Format failed ${dev.name}")
                    refresh(notifySaf = true)
                    dialogResult = if (res.isSuccess) {
                        Triple("Format Complete", "Formatted ${dev.path} as $fs.", HyperionGreen)
                    } else {
                        Triple("Format Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                    }
                }
            },
        )
    }

    unmountTarget?.let { target ->
        var lazy by remember(target) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { unmountTarget = null },
            title = { Text("Confirm Unmount") },
            text = {
                Column {
                    Text("Unmount $target?", style = MaterialTheme.typography.bodySmall)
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
            dismissButton = { TextButton(onClick = { unmountTarget = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        unmountTarget = null
                        scope.launch {
                            loading = true
                            val res = DrivesRepository.unmountPath(target, lazy)
                            addLog(if (res.isSuccess) "Unmounted $target" else "Unmount failed $target")
                            refresh(notifySaf = true)
                            dialogResult = if (res.isSuccess) {
                                Triple(if (lazy) "Lazy Unmounted" else "Unmounted", target, if (lazy) HyperionAmber else HyperionGreen)
                            } else {
                                Triple("Unmount Failed", res.text.ifBlank { "Device busy" }, HyperionRed)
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
                    addLog(if (res.isSuccess) "CIFS mounted $mnt" else "CIFS failed: $share")
                    refresh(notifySaf = true)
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
                    addLog(if (res.isSuccess) "NFS mounted $mnt" else "NFS failed: $exportPath")
                    refresh(notifySaf = true)
                    dialogResult = if (res.isSuccess) {
                        Triple("NFS Mounted", "$exportPath -> $mnt", HyperionGreen)
                    } else {
                        Triple("NFS Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, HyperionRed)
                    }
                }
            },
        )
    }

    if (showAddSafDialog) {
        val quickPicks = allExternalMounts
            .map { it.target }
            .filter { it.startsWith("/mnt/media_rw/") && it !in safRoots }
            .distinct()
        var customPath by remember { mutableStateOf(quickPicks.firstOrNull() ?: "/mnt/media_rw/") }
        AlertDialog(
            onDismissRequest = { showAddSafDialog = false },
            title = { Text("Add Directory to SAF") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = customPath,
                        onValueChange = { customPath = it },
                        label = { Text("Directory path") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (quickPicks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Quick picks (mounted /mnt/media_rw/*):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        quickPicks.forEach { pick ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { customPath = pick },
                            ) {
                                RadioButton(selected = customPath == pick, onClick = { customPath = pick })
                                Text(pick, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showAddSafDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        val p = customPath.trim()
                        showAddSafDialog = false
                        scope.launch {
                            val res = HyperionStateStore.addSafRoot(p)
                            if (res.isSuccess) {
                                addLog("Added SAF root: $p")
                                refresh(notifySaf = true)
                            } else {
                                dialogResult = Triple("SAF Error", res.text, HyperionRed)
                            }
                        }
                    },
                ) { Text("Add") }
            },
        )
    }

    dialogResult?.let { (title, message, color) ->
        ResultDialog(title = title, message = message, accent = color, onDismiss = { dialogResult = null })
    }
}

@Composable
private fun MountDeviceDialog(
    dev: BlockDevice,
    onDismiss: () -> Unit,
    onConfirm: (fs: String, mnt: String, ro: Boolean) -> Unit,
) {
    val defaultName = remember(dev) { DrivesRepository.sanitizeName(dev.label).ifBlank { dev.name } }
    var selectedFs by remember { mutableStateOf("auto") }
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
        confirmButton = { Button(onClick = { onConfirm(selectedFs, mnt.trim(), ro) }) { Text("Mount") } },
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
                    Text(blockedReason, color = HyperionRed)
                } else {
                    Text(
                        "PERMANENT DATA LOSS WARNING\n${dev.path} (${dev.sizeHuman})",
                        style = MaterialTheme.typography.bodySmall,
                        color = HyperionAmber,
                        fontFamily = FontFamily.Monospace,
                    )
                    Spacer(Modifier.height(6.dp))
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
        title = { Text("Add SMB / CIFS Share") },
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
        confirmButton = { Button(onClick = { onConfirm(share, mnt, user, pass, vers) }) { Text("Mount") } },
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
        title = { Text("Add NFS Export") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = exportPath, onValueChange = { exportPath = it }, label = { Text("Export (ip:/path)") }, singleLine = true)
                OutlinedTextField(value = mnt, onValueChange = { mnt = it }, label = { Text("Mountpoint") }, singleLine = true)
                OutlinedTextField(value = opts, onValueChange = { opts = it }, label = { Text("Options") }, singleLine = true)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = { Button(onClick = { onConfirm(exportPath, mnt, opts) }) { Text("Mount") } },
    )
}
