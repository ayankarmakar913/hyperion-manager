package io.github.ayankarmakar913.hyperion.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.ayankarmakar913.hyperion.data.BlockDevice
import io.github.ayankarmakar913.hyperion.data.DrivesRepository
import io.github.ayankarmakar913.hyperion.data.ExternalMount
import io.github.ayankarmakar913.hyperion.data.HelperStatus
import io.github.ayankarmakar913.hyperion.data.HyperionStateStore
import io.github.ayankarmakar913.hyperion.data.SafRootEntry
import io.github.ayankarmakar913.hyperion.luks.LuksNotifications
import io.github.ayankarmakar913.hyperion.luks.LuksRepository
import io.github.ayankarmakar913.hyperion.luks.UnlockLuksActivity
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import io.github.ayankarmakar913.hyperion.saf.HyperionDocumentsProvider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionBadge
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCheckboxRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionInfoRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionPullToRefresh
import io.github.ayankarmakar913.hyperion.ui.design.hyperionLazyScrollbar
import io.github.ayankarmakar913.hyperion.ui.design.HyperionRadioRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionResultDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionTextField
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.launch

@Composable
fun DrivesScreen(topClearance: Dp = 84.dp) {
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val strings = LocalHyperionStrings.current
    val backdrop = LocalAppBackdrop.current

    var loading by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<BlockDevice>>(emptyList()) }
    var networkMounts by remember { mutableStateOf<List<ExternalMount>>(emptyList()) }
    var allExternalMounts by remember { mutableStateOf<List<ExternalMount>>(emptyList()) }
    var safEntries by remember { mutableStateOf<List<SafRootEntry>>(emptyList()) }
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
            safEntries = HyperionStateStore.getSafEntries()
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

    HyperionPullToRefresh(
        isRefreshing = loading,
        onRefresh = { refresh() },
        topInset = topClearance,
        modifier = Modifier.fillMaxSize(),
    ) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hyperionLazyScrollbar(listState, topPadding = topClearance + 2.dp, bottomPadding = 104.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HyperionSectionTitle(strings.sectionSettings)
                    HyperionIconButton(onClick = { refresh() }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.refresh,
                            tint = colors.content,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // 1. Settings Card: Hyperion Auto-Mount
            item {
                HyperionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            BasicText(
                                text = strings.hyperionAutoMount,
                                style = TextStyle(
                                    color = colors.content,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                            Spacer(Modifier.height(2.dp))
                            BasicText(
                                text = strings.sharedToggleSub,
                                style = TextStyle(
                                    color = colors.contentSecondary,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                        HyperionToggle(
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
                                        dialogResult = Triple("Auto-Mount Error", res.text, colors.red)
                                    }
                                }
                            },
                            backdrop = backdrop,
                        )
                    }
                }
            }

            // 2. External Drives Card
            item { HyperionSectionTitle("${strings.sectionExternalDrives} (${devices.size})") }
            item {
                HyperionCard {
                    if (devices.isEmpty()) {
                        BasicText(
                            text = strings.noDrivesDetected,
                            style = TextStyle(color = colors.contentSecondary, fontSize = 13.sp),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        )
                    } else {
                        devices.forEachIndexed { idx, dev ->
                            val isMounted = dev.mounts.isNotEmpty()
                            val isLuks = dev.fsType.equals("crypto_LUKS", ignoreCase = true) ||
                                dev.fsType.equals("crypt_LUKS", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        performClickHaptic(view, hapticsEnabled)
                                        playClickSound(view, touchSoundsEnabled)
                                        detailTarget = dev
                                    }
                                    .padding(horizontal = 18.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        BasicText(
                                            text = "${dev.label.ifBlank { dev.name }} • ${dev.sizeHuman}",
                                            style = TextStyle(
                                                color = colors.content,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                        if (isLuks) {
                                            HyperionBadge(
                                                label = "LUKS2",
                                                color = if (isMounted) colors.green else colors.amber,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    BasicText(
                                        text = if (isMounted) {
                                            dev.mounts.first()
                                        } else {
                                            "${dev.path} • ${dev.fsType}${if (dev.readOnly) " (RO)" else ""}"
                                        },
                                        style = TextStyle(
                                            color = if (isMounted) colors.green else colors.contentSecondary,
                                            fontSize = 11.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                        ),
                                    )
                                }
                                HyperionToggle(
                                    checked = isMounted,
                                    backdrop = backdrop,
                                    onCheckedChange = { wantMount ->
                                        if (wantMount) {
                                            if (isLuks) {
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
                                            if (isLuks) {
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
                                                        dialogResult = Triple(
                                                            "Lock Failed",
                                                            res.text.ifBlank { "Exit ${res.code}" },
                                                            colors.red,
                                                        )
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
                            if (idx < devices.lastIndex) HyperionDivider()
                        }
                    }
                }
            }

            // 3. Network Shares Card
            item { HyperionSectionTitle(strings.sectionNetworkShares) }
            item {
                HyperionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                performClickHaptic(view, hapticsEnabled)
                                playClickSound(view, touchSoundsEnabled)
                                showCifsDialog = true
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cloud,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        BasicText(
                            text = strings.addSmbShare,
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    HyperionDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                performClickHaptic(view, hapticsEnabled)
                                playClickSound(view, touchSoundsEnabled)
                                showNfsDialog = true
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cloud,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        BasicText(
                            text = strings.addNfsExport,
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    if (networkMounts.isNotEmpty()) {
                        networkMounts.forEach { mnt ->
                            HyperionDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    BasicText(
                                        text = mnt.target,
                                        style = TextStyle(
                                            color = colors.content,
                                            fontSize = 13.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    )
                                    BasicText(
                                        text = "${mnt.source} [${mnt.fsType}]",
                                        style = TextStyle(
                                            color = colors.contentSecondary,
                                            fontSize = 11.5.sp,
                                        ),
                                    )
                                }
                                HyperionToggle(
                                    checked = true,
                                    backdrop = backdrop,
                                    onCheckedChange = { if (!it) unmountTarget = mnt.target },
                                )
                            }
                        }
                    }
                }
            }

            // 4. SAF Directories Card
            item {
                val activeCount = safEntries.count { it.enabled }
                val title = if (safEntries.isEmpty()) "${strings.sectionSafDirectories} (0)"
                else "${strings.sectionSafDirectories} ($activeCount/${safEntries.size})"
                HyperionSectionTitle(title)
            }
            item {
                HyperionCard {
                    if (safEntries.isEmpty()) {
                        BasicText(
                            text = strings.noSafDirs,
                            style = TextStyle(color = colors.contentSecondary, fontSize = 13.sp),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        )
                    } else {
                        safEntries.forEachIndexed { idx, entry ->
                            val rootPath = entry.path
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    BasicText(
                                        text = rootPath.substringAfterLast('/').ifBlank { rootPath },
                                        style = TextStyle(
                                            color = if (entry.enabled) colors.content else colors.contentSecondary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    )
                                    BasicText(
                                        text = if (entry.enabled) rootPath else "$rootPath ${strings.disabledSuffix}",
                                        style = TextStyle(
                                            color = colors.contentSecondary.copy(alpha = if (entry.enabled) 1f else 0.72f),
                                            fontSize = 11.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                        ),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.red.copy(alpha = 0.14f), CircleShape)
                                            .border(0.75.dp, colors.red.copy(alpha = 0.36f), CircleShape)
                                            .clickable(role = Role.Button) {
                                                performClickHaptic(view, hapticsEnabled)
                                                playClickSound(view, touchSoundsEnabled)
                                                val prev = safEntries
                                                safEntries = safEntries.filterNot { it.path == rootPath }
                                                scope.launch {
                                                    val res = HyperionStateStore.removeSafRoot(rootPath)
                                                    if (res.isSuccess) {
                                                        addLog("Removed SAF root: $rootPath")
                                                        HyperionDocumentsProvider.notifyRootsChanged(context)
                                                    } else {
                                                        safEntries = prev
                                                        addLog("Failed to remove SAF root: ${res.text}")
                                                        dialogResult = Triple("SAF Error", res.text, colors.red)
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = strings.removeSafDir,
                                            tint = colors.red,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    HyperionToggle(
                                        checked = entry.enabled,
                                        backdrop = backdrop,
                                        onCheckedChange = { enabled ->
                                            val prev = safEntries
                                            safEntries = safEntries.map {
                                                if (it.path == rootPath) it.copy(enabled = enabled) else it
                                            }
                                            scope.launch {
                                                val res = HyperionStateStore.setSafRootEnabled(rootPath, enabled)
                                                if (res.isSuccess) {
                                                    addLog("${if (enabled) "Enabled" else "Disabled"} SAF root: $rootPath")
                                                    HyperionDocumentsProvider.notifyRootsChanged(context)
                                                } else {
                                                    safEntries = prev
                                                    addLog("Failed to update SAF root: ${res.text}")
                                                    dialogResult = Triple("SAF Error", res.text, colors.red)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                            if (idx < safEntries.lastIndex) HyperionDivider()
                        }
                    }
                    HyperionDivider()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        HyperionButton(
                            onClick = { showAddSafDialog = true },
                            backdrop = backdrop,
                            tint = colors.button,
                            height = 42.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = contrastOn(colors.button),
                                modifier = Modifier.size(18.dp),
                            )
                            BasicText(
                                text = strings.addDirToSaf,
                                style = TextStyle(
                                    color = contrastOn(colors.button),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }

            // 5. Collapsible Logs & Helpers Card (closed by default)
            item {
                HyperionCollapsibleCard(
                    title = strings.logsAndHelpers,
                    subtitle = "${strings.logsAndHelpersSub} (${logs.size})",
                    initiallyExpanded = false,
                ) {
                    HyperionButton(
                        onClick = {
                            scope.launch {
                                loading = true
                                helpers = DrivesRepository.checkHelpers()
                                loading = false
                                addLog("Checked ${helpers.size} filesystem helper binaries")
                            }
                        },
                        backdrop = backdrop,
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = null,
                            tint = colors.content,
                            modifier = Modifier.size(16.dp),
                        )
                        BasicText(
                            text = strings.checkHelperBinaries,
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    if (helpers.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        val missing = helpers.filterNot { it.installed }.map { it.termuxPkg }.distinct().sorted()
                        helpers.forEach { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = h.binary,
                                    style = TextStyle(
                                        color = colors.content,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                )
                                HyperionBadge(
                                    label = if (h.installed) "OK" else "pkg: ${h.termuxPkg}",
                                    color = if (h.installed) colors.green else colors.amber,
                                )
                            }
                        }
                        if (missing.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            BasicText(
                                text = "Termux (non-root): pkg install ${missing.joinToString(" ")}",
                                style = TextStyle(
                                    color = colors.amber,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                    if (logs.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        logs.forEach { line ->
                            BasicText(
                                text = "• $line",
                                style = TextStyle(
                                    color = colors.contentSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                modifier = Modifier.padding(vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Drive details & Format dialog
    detailTarget?.let { dev ->
        val canFormat = dev.mounts.isEmpty() && !dev.readOnly && !DrivesRepository.isInternalBlock(dev.name)
        HyperionDialog(
            title = dev.name,
            onDismissRequest = { detailTarget = null },
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = {
                        detailTarget = null
                        formatTarget = dev
                    },
                    backdrop = dlgBackdrop,
                    enabled = canFormat,
                    tint = colors.red,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    BasicText(
                        text = strings.format,
                        style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold),
                    )
                }
                HyperionButton(
                    onClick = { detailTarget = null },
                    backdrop = dlgBackdrop,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(
                        text = strings.close,
                        style = TextStyle(colors.content, 14.sp, FontWeight.Medium),
                    )
                }
            },
        ) {
            HyperionInfoRow("Path", dev.path)
            HyperionInfoRow("Size", dev.sizeHuman)
            HyperionInfoRow("Filesystem", dev.fsType)
            HyperionInfoRow("Label", dev.label.ifBlank { "(none)" })
            HyperionInfoRow("Read-only", if (dev.readOnly) strings.yes else strings.no)
            HyperionInfoRow("Mounts", dev.mounts.joinToString(", ").ifBlank { "(not mounted)" })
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
                    addLog(if (res.isSuccess) "Mounted ${dev.name} -> $mnt" else "Mount failed ${dev.name}: ${res.text}")
                    refresh(notifySaf = true)
                    dialogResult = if (res.isSuccess) {
                        Triple("Mounted", "${dev.path}\n-> $mnt ($fs${if (ro) ", ro" else ""})", colors.green)
                    } else {
                        Triple("Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, colors.red)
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
                        Triple("Format Complete", "Formatted ${dev.path} as $fs.", colors.green)
                    } else {
                        Triple("Format Failed", res.text.ifBlank { "Exit code ${res.code}" }, colors.red)
                    }
                }
            },
        )
    }

    unmountTarget?.let { target ->
        var lazy by remember(target) { mutableStateOf(false) }
        HyperionDialog(
            title = strings.confirmUnmount,
            onDismissRequest = { unmountTarget = null },
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = { unmountTarget = null },
                    backdrop = dlgBackdrop,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(strings.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
                }
                HyperionButton(
                    onClick = {
                        unmountTarget = null
                        scope.launch {
                            loading = true
                            val res = DrivesRepository.unmountPath(target, lazy)
                            addLog(if (res.isSuccess) "Unmounted $target" else "Unmount failed $target")
                            refresh(notifySaf = true)
                            dialogResult = if (res.isSuccess) {
                                Triple(
                                    if (lazy) "Lazy Unmounted" else "Unmounted",
                                    target,
                                    if (lazy) colors.amber else colors.green,
                                )
                            } else {
                                Triple("Unmount Failed", res.text.ifBlank { "Device busy" }, colors.red)
                            }
                        }
                    },
                    backdrop = dlgBackdrop,
                    tint = colors.button,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(strings.unmount, style = TextStyle(contrastOn(colors.button), 14.sp, FontWeight.SemiBold))
                }
            },
        ) {
            BasicText(
                text = "$target",
                style = TextStyle(color = colors.content, fontSize = 13.5.sp, fontFamily = FontFamily.Monospace),
            )
            HyperionCheckboxRow(
                checked = lazy,
                label = strings.lazyUnmount,
                onCheckedChange = { lazy = it },
            )
        }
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
                        Triple("CIFS Mounted", "$share -> $mnt", colors.green)
                    } else {
                        Triple("CIFS Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, colors.red)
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
                        Triple("NFS Mounted", "$exportPath -> $mnt", colors.green)
                    } else {
                        Triple("NFS Mount Failed", res.text.ifBlank { "Exit code ${res.code}" }, colors.red)
                    }
                }
            },
        )
    }

    if (showAddSafDialog) {
        val knownPaths = safEntries.map { it.path }.toSet()
        val quickPicks = allExternalMounts
            .map { it.target }
            .filter { it.startsWith("/mnt/media_rw/") && it !in knownPaths }
            .distinct()
        var customPath by remember { mutableStateOf(quickPicks.firstOrNull() ?: "/mnt/media_rw/") }
        HyperionDialog(
            title = strings.addDirToSaf,
            onDismissRequest = { showAddSafDialog = false },
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = { showAddSafDialog = false },
                    backdrop = dlgBackdrop,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(strings.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
                }
                HyperionButton(
                    onClick = {
                        val p = customPath.trim()
                        showAddSafDialog = false
                        scope.launch {
                            val res = HyperionStateStore.addSafRoot(p)
                            if (res.isSuccess) {
                                addLog("Added SAF root: $p")
                                refresh(notifySaf = true)
                            } else {
                                dialogResult = Triple("SAF Error", res.text, colors.red)
                            }
                        }
                    },
                    backdrop = dlgBackdrop,
                    tint = colors.button,
                    enabled = customPath.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(strings.add, style = TextStyle(contrastOn(colors.button), 14.sp, FontWeight.SemiBold))
                }
            },
        ) {
            HyperionTextField(
                value = customPath,
                onValueChange = { customPath = it },
                placeholder = strings.directoryPath,
                monospace = true,
            )
            if (quickPicks.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = strings.quickPicks,
                    style = TextStyle(
                        color = colors.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                quickPicks.forEach { pick ->
                    HyperionRadioRow(
                        selected = customPath == pick,
                        label = pick,
                        onClick = { customPath = pick },
                        monospace = true,
                    )
                }
            }
        }
    }

    dialogResult?.let { (title, message, color) ->
        HyperionResultDialog(
            title = title,
            message = message,
            accent = color,
            onDismiss = { dialogResult = null },
        )
    }
}

@Composable
private fun MountDeviceDialog(
    dev: BlockDevice,
    onDismiss: () -> Unit,
    onConfirm: (fs: String, mnt: String, ro: Boolean) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val strings = LocalHyperionStrings.current
    val defaultName = remember(dev) { DrivesRepository.sanitizeName(dev.label).ifBlank { dev.name } }
    var selectedFs by remember { mutableStateOf("auto") }
    var mnt by remember { mutableStateOf("${DrivesRepository.DEFAULT_MNT_ROOT}/$defaultName") }
    var ro by remember { mutableStateOf(dev.readOnly) }

    HyperionDialog(
        title = "${strings.mount} ${dev.name}",
        onDismissRequest = onDismiss,
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = onDismiss,
                backdrop = dlgBackdrop,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
            }
            HyperionButton(
                onClick = { onConfirm(selectedFs, mnt.trim(), ro) },
                backdrop = dlgBackdrop,
                tint = colors.button,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.mount, style = TextStyle(contrastOn(colors.button), 14.sp, FontWeight.SemiBold))
            }
        },
    ) {
        HyperionTextField(
            value = mnt,
            onValueChange = { mnt = it },
            placeholder = strings.mountpoint,
            monospace = true,
        )
        val roForced = selectedFs == "iso9660" || selectedFs == "udf"
        val dialogBackdrop = LocalDialogBackdrop.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (roForced) 0.55f else 1f)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = strings.readOnlyOpt,
                style = TextStyle(
                    color = colors.content,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            HyperionToggle(
                checked = ro || roForced,
                onCheckedChange = { ro = it },
                backdrop = dialogBackdrop,
                enabled = !roForced,
                accentColor = colors.toggle,
            )
        }
        for ((key, label) in DrivesRepository.MOUNT_FS_OPTIONS) {
            HyperionRadioRow(
                selected = selectedFs == key,
                label = label,
                onClick = { selectedFs = key },
            )
        }
    }
}

@Composable
private fun FormatDeviceDialog(
    dev: BlockDevice,
    onDismiss: () -> Unit,
    onConfirm: (fs: String) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val strings = LocalHyperionStrings.current
    var selectedFs by remember { mutableStateOf("exfat") }
    var confirmWord by remember { mutableStateOf("") }
    val blockedReason = when {
        DrivesRepository.isInternalBlock(dev.name) -> "Internal/protected device is blocked."
        dev.mounts.isNotEmpty() -> "Device is mounted. Unmount it first."
        else -> null
    }

    HyperionDialog(
        title = "${strings.format.uppercase()} ${dev.name}",
        titleColor = colors.red,
        onDismissRequest = onDismiss,
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = onDismiss,
                backdrop = dlgBackdrop,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
            }
            HyperionButton(
                onClick = { onConfirm(selectedFs) },
                backdrop = dlgBackdrop,
                tint = colors.red,
                enabled = blockedReason == null && confirmWord == "FORMAT",
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.format, style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold))
            }
        },
    ) {
        if (blockedReason != null) {
            BasicText(
                text = blockedReason,
                style = TextStyle(color = colors.red, fontSize = 13.5.sp),
            )
        } else {
            BasicText(
                text = "${strings.formatWarning}\n${dev.path} (${dev.sizeHuman})",
                style = TextStyle(
                    color = colors.amber,
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            )
            for ((key, spec) in DrivesRepository.FORMAT_FS_OPTIONS) {
                HyperionRadioRow(
                    selected = selectedFs == key,
                    label = spec.third,
                    onClick = { selectedFs = key },
                )
            }
            HyperionTextField(
                value = confirmWord,
                onValueChange = { confirmWord = it },
                placeholder = strings.typeFormatConfirm,
                monospace = true,
            )
        }
    }
}

@Composable
private fun CifsMountDialog(
    onDismiss: () -> Unit,
    onConfirm: (share: String, mnt: String, user: String, pass: String, vers: String) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val strings = LocalHyperionStrings.current
    var share by remember { mutableStateOf("//") }
    var mnt by remember { mutableStateOf("${DrivesRepository.DEFAULT_MNT_ROOT}/smb") }
    var user by remember { mutableStateOf("guest") }
    var pass by remember { mutableStateOf("") }
    var vers by remember { mutableStateOf("3.0") }

    HyperionDialog(
        title = strings.addSmbShare,
        onDismissRequest = onDismiss,
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = onDismiss,
                backdrop = dlgBackdrop,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
            }
            HyperionButton(
                onClick = { onConfirm(share, mnt, user, pass, vers) },
                backdrop = dlgBackdrop,
                tint = colors.button,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.mount, style = TextStyle(contrastOn(colors.button), 14.sp, FontWeight.SemiBold))
            }
        },
    ) {
        HyperionTextField(
            value = share,
            onValueChange = { share = it },
            placeholder = strings.sharePlaceholder,
            monospace = true,
        )
        HyperionTextField(
            value = mnt,
            onValueChange = { mnt = it },
            placeholder = strings.mountpoint,
            monospace = true,
        )
        HyperionTextField(
            value = user,
            onValueChange = { user = it },
            placeholder = strings.usernamePlaceholder,
        )
        if (user.isNotBlank() && !user.equals("guest", ignoreCase = true)) {
            HyperionTextField(
                value = pass,
                onValueChange = { pass = it },
                placeholder = strings.passwordPlaceholder,
                isPassword = true,
            )
        }
        HyperionTextField(
            value = vers,
            onValueChange = { vers = it },
            placeholder = strings.smbVersionPlaceholder,
            monospace = true,
        )
    }
}

@Composable
private fun NfsMountDialog(
    onDismiss: () -> Unit,
    onConfirm: (exportPath: String, mnt: String, opts: String) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val strings = LocalHyperionStrings.current
    var exportPath by remember { mutableStateOf("") }
    var mnt by remember { mutableStateOf("${DrivesRepository.DEFAULT_MNT_ROOT}/nfs") }
    var opts by remember { mutableStateOf("nolock,vers=3") }

    HyperionDialog(
        title = strings.addNfsExport,
        onDismissRequest = onDismiss,
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = onDismiss,
                backdrop = dlgBackdrop,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
            }
            HyperionButton(
                onClick = { onConfirm(exportPath, mnt, opts) },
                backdrop = dlgBackdrop,
                tint = colors.button,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(strings.mount, style = TextStyle(contrastOn(colors.button), 14.sp, FontWeight.SemiBold))
            }
        },
    ) {
        HyperionTextField(
            value = exportPath,
            onValueChange = { exportPath = it },
            placeholder = strings.nfsExportPlaceholder,
            monospace = true,
        )
        HyperionTextField(
            value = mnt,
            onValueChange = { mnt = it },
            placeholder = strings.mountpoint,
            monospace = true,
        )
        HyperionTextField(
            value = opts,
            onValueChange = { opts = it },
            placeholder = strings.optionsPlaceholder,
            monospace = true,
        )
    }
}
