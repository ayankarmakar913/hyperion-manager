package io.github.ayankarmakar913.hyperion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.WallpaperImportController
import io.github.ayankarmakar913.hyperion.data.WallpaperMeta
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionElasticColumn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SelectedWallpapersScreen(
    topClearance: Dp = 84.dp,
    selectionMode: Boolean,
    selectedFiles: Set<String>,
    confirmRemove: Boolean,
    onSelectionModeChange: (Boolean) -> Unit,
    onSelectedFilesChange: (Set<String>) -> Unit,
    onConfirmRemoveChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val importState by WallpaperImportController.state.collectAsState()

    var removing by remember { mutableStateOf(false) }

    val metadata by produceState<Map<String, WallpaperMeta>>(
        initialValue = emptyMap(),
        key1 = settings.wallpapers,
    ) {
        value = withContext(Dispatchers.IO) {
            WallpaperRepository.getWallpaperMetadata(context, settings.wallpapers)
        }
    }

    LaunchedEffect(settings.wallpapers) {
        val currentSet = settings.wallpapers.toSet()
        val pruned = selectedFiles.intersect(currentSet)
        if (pruned != selectedFiles) onSelectedFilesChange(pruned)
        if (settings.wallpapers.isEmpty() && selectionMode) {
            onSelectionModeChange(false)
            onSelectedFilesChange(emptySet())
        }
    }

    BackHandler(enabled = selectionMode && !confirmRemove) {
        onSelectionModeChange(false)
        onSelectedFilesChange(emptySet())
    }

    val indexByName = remember(settings.wallpapers) {
        settings.wallpapers.withIndex().associate { (idx, name) -> name to idx }
    }
    val activeFileName = settings.wallpapers.getOrNull(
        settings.activeWallpaperIndex.coerceIn(0, (settings.wallpapers.size - 1).coerceAtLeast(0)),
    )

    val (localGroups, onlineGroups) = remember(settings.wallpapers, metadata) {
        val localMap = linkedMapOf<String, MutableList<String>>()
        val onlineMap = linkedMapOf<String, MutableList<String>>()
        for (name in settings.wallpapers) {
            val meta = metadata[name] ?: WallpaperRepository.inferMeta(name)
            if (meta.origin == WallpaperRepository.ORIGIN_ONLINE) {
                onlineMap.getOrPut(meta.group) { mutableListOf() }.add(name)
            } else {
                localMap.getOrPut(meta.group) { mutableListOf() }.add(name)
            }
        }
        val sortedLocal = localMap.entries
            .sortedWith(
                compareBy<Map.Entry<String, MutableList<String>>> {
                    if (it.key == WallpaperRepository.DEFAULT_LOCAL_GROUP) 0 else 1
                }.thenBy { it.key.lowercase() },
            )
            .map { it.key to it.value.toList() }
        val sortedOnline = onlineMap.entries
            .sortedBy { it.key.lowercase() }
            .map { it.key to it.value.toList() }
        sortedLocal to sortedOnline
    }

    val localTotal = remember(localGroups) { localGroups.sumOf { it.second.size } }
    val onlineTotal = remember(onlineGroups) { onlineGroups.sumOf { it.second.size } }

    fun toggleFileSelection(fileName: String) {
        val next = if (fileName in selectedFiles) selectedFiles - fileName else selectedFiles + fileName
        onSelectedFilesChange(next)
    }

    fun toggleGroupSelection(files: List<String>) {
        val allIn = files.isNotEmpty() && files.all { it in selectedFiles }
        val next = if (allIn) selectedFiles - files.toSet() else selectedFiles + files
        onSelectedFilesChange(next)
    }

    HyperionElasticColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topClearance + 4.dp,
            bottom = if (selectionMode) 108.dp else 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Live non-blocking folder import status banner
        if (importState.active || !importState.finishedMessage.isNullOrBlank()) {
            HyperionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (importState.active) {
                        HyperionSpinner(size = 18.dp, strokeWidth = 2.dp, color = colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = "Adding from \"${importState.folderName}\"",
                                style = TextStyle(colors.content, 13.5.sp, FontWeight.SemiBold),
                            )
                            BasicText(
                                text = if (importState.discovered > 0) {
                                    "${importState.processed} / ${importState.discovered} scanned • ${importState.added} added live"
                                } else {
                                    "Scanning folder…"
                                },
                                style = TextStyle(colors.contentSecondary, 11.5.sp),
                            )
                        }
                    } else {
                        BasicText(
                            text = importState.finishedMessage.orEmpty(),
                            style = TextStyle(colors.content, 13.sp, FontWeight.Medium),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { WallpaperImportController.dismissNotice() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = colors.contentSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        if (settings.wallpapers.isEmpty()) {
            HyperionCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BasicText(
                        text = "No selected wallpapers",
                        style = TextStyle(colors.content, 15.5.sp, FontWeight.SemiBold),
                    )
                    BasicText(
                        text = "Import local images, pick a local folder, or apply online wallpapers to manage them here by directory and category.",
                        style = TextStyle(colors.contentSecondary, 12.5.sp, lineHeight = 18.sp),
                    )
                }
            }
            return@HyperionElasticColumn
        }

        // Compact summary & Select toggle (Select All / Clear All / Remove live in bottom floating pill)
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
                        text = if (selectionMode) {
                            "${selectedFiles.size} selected"
                        } else {
                            "${settings.wallpapers.size} wallpaper(s)"
                        },
                        style = TextStyle(colors.content, 15.5.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = if (selectionMode) {
                            "Use the floating pill below to select all or delete"
                        } else {
                            "$localTotal local • $onlineTotal downloaded • Long-press to select"
                        },
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                if (!selectionMode) {
                    HyperionButton(
                        onClick = {
                            performClickHaptic(view, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            onSelectionModeChange(true)
                        },
                        backdrop = backdrop,
                        height = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelectAll,
                            contentDescription = null,
                            tint = colors.content,
                            modifier = Modifier.size(16.dp),
                        )
                        BasicText(
                            text = "Select",
                            style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                        )
                    }
                } else {
                    HyperionButton(
                        onClick = {
                            performClickHaptic(view, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            onSelectionModeChange(false)
                            onSelectedFilesChange(emptySet())
                        },
                        backdrop = backdrop,
                        height = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.content,
                            modifier = Modifier.size(16.dp),
                        )
                        BasicText(
                            text = "Close",
                            style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                        )
                    }
                }
            }
        }

        // Local Directories Section (collapsed by default, 2 wallpapers per row)
        if (localGroups.isNotEmpty()) {
            HyperionSectionTitle("Local Wallpapers")
            localGroups.forEach { (groupName, groupFiles) ->
                WallpaperCategoryGroupCard(
                    groupTitle = groupName,
                    files = groupFiles,
                    activeFileName = activeFileName,
                    selectionMode = selectionMode,
                    selectedFiles = selectedFiles,
                    onTapFile = { fileName ->
                        if (selectionMode) {
                            performLightToggleHaptic(view, fileName !in selectedFiles, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            toggleFileSelection(fileName)
                        } else {
                            val idx = indexByName[fileName]
                            if (idx != null) {
                                performLightToggleHaptic(view, true, hapticsEnabled)
                                playClickSound(view, touchSoundsEnabled)
                                AppPreferences.selectWallpaper(idx)
                            }
                        }
                    },
                    onLongPressFile = { fileName ->
                        performClickHaptic(view, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        if (!selectionMode) onSelectionModeChange(true)
                        toggleFileSelection(fileName)
                    },
                    onToggleGroupSelection = {
                        performLightToggleHaptic(view, !groupFiles.all { it in selectedFiles }, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        toggleGroupSelection(groupFiles)
                    },
                )
            }
        }

        // Downloaded from Internet Section (collapsed by default, 2 wallpapers per row)
        if (onlineGroups.isNotEmpty()) {
            HyperionSectionTitle("Downloaded from Internet")
            onlineGroups.forEach { (groupName, groupFiles) ->
                WallpaperCategoryGroupCard(
                    groupTitle = groupName,
                    files = groupFiles,
                    activeFileName = activeFileName,
                    selectionMode = selectionMode,
                    selectedFiles = selectedFiles,
                    onTapFile = { fileName ->
                        if (selectionMode) {
                            performLightToggleHaptic(view, fileName !in selectedFiles, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            toggleFileSelection(fileName)
                        } else {
                            val idx = indexByName[fileName]
                            if (idx != null) {
                                performLightToggleHaptic(view, true, hapticsEnabled)
                                playClickSound(view, touchSoundsEnabled)
                                AppPreferences.selectWallpaper(idx)
                            }
                        }
                    },
                    onLongPressFile = { fileName ->
                        performClickHaptic(view, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        if (!selectionMode) onSelectionModeChange(true)
                        toggleFileSelection(fileName)
                    },
                    onToggleGroupSelection = {
                        performLightToggleHaptic(view, !groupFiles.all { it in selectedFiles }, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        toggleGroupSelection(groupFiles)
                    },
                )
            }
        }
    }

    if (confirmRemove) {
        val count = selectedFiles.size
        val toRemove = selectedFiles.toSet()
        HyperionDialog(
            title = "Remove $count wallpaper${if (count == 1) "" else "s"}?",
            onDismissRequest = { if (!removing) onConfirmRemoveChange(false) },
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = { onConfirmRemoveChange(false) },
                    backdrop = dlgBackdrop,
                    enabled = !removing,
                    height = 42.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(
                        text = s.cancel,
                        style = TextStyle(colors.content, 13.5.sp, FontWeight.SemiBold),
                    )
                }
                HyperionButton(
                    onClick = {
                        removing = true
                        scope.launch {
                            AppPreferences.removeWallpapers(toRemove)
                            withContext(Dispatchers.IO) {
                                WallpaperRepository.deleteWallpapers(context, toRemove)
                            }
                            onSelectedFilesChange(emptySet())
                            onSelectionModeChange(false)
                            removing = false
                            onConfirmRemoveChange(false)
                        }
                    },
                    backdrop = dlgBackdrop,
                    tint = colors.red,
                    enabled = !removing,
                    height = 42.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(
                        text = "Remove",
                        style = TextStyle(Color.White, 13.5.sp, FontWeight.SemiBold),
                    )
                }
            },
        ) {
            BasicText(
                text = "Selected wallpapers will be deleted from Hyperion Manager's internal storage. Original files in your phone storage or online repos are not affected.",
                style = TextStyle(colors.contentSecondary, 13.sp, lineHeight = 19.sp),
            )
        }
    }
}

@Composable
private fun WallpaperCategoryGroupCard(
    groupTitle: String,
    files: List<String>,
    activeFileName: String?,
    selectionMode: Boolean,
    selectedFiles: Set<String>,
    onTapFile: (String) -> Unit,
    onLongPressFile: (String) -> Unit,
    onToggleGroupSelection: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val selectedInGroup = remember(files, selectedFiles) { files.count { it in selectedFiles } }
    val allSelected = selectedInGroup == files.size && files.isNotEmpty()
    val subtitle = if (selectionMode) {
        "$selectedInGroup / ${files.size} selected"
    } else {
        "${files.size} wallpaper${if (files.size == 1) "" else "s"}"
    }

    HyperionCollapsibleCard(
        title = groupTitle,
        subtitle = subtitle,
        initiallyExpanded = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.fieldSurface, CircleShape)
                            .border(0.75.dp, colors.cardBorder, CircleShape)
                            .clickable(role = Role.Button, onClick = onToggleGroupSelection)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        BasicText(
                            text = if (allSelected) "Deselect Category" else "Select Category",
                            style = TextStyle(
                                color = if (allSelected) colors.toggle else colors.content,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }

            files.chunked(2).forEach { rowFiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowFiles.forEach { fileName ->
                        SelectableWallpaperTile(
                            fileName = fileName,
                            isActive = fileName == activeFileName,
                            selectionMode = selectionMode,
                            isChecked = fileName in selectedFiles,
                            modifier = Modifier.weight(1f),
                            onClick = { onTapFile(fileName) },
                            onLongClick = { onLongPressFile(fileName) },
                        )
                    }
                    if (rowFiles.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectableWallpaperTile(
    fileName: String,
    isActive: Boolean,
    selectionMode: Boolean,
    isChecked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHyperionColors.current
    val shape = RoundedCornerShape(16.dp)

    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = fileName) {
        value = WallpaperRepository.loadThumbnail(context, fileName)
    }

    val borderColor = when {
        selectionMode && isChecked -> colors.toggle
        isActive -> colors.accent
        else -> colors.cardBorder
    }
    val borderWidth = if ((selectionMode && isChecked) || isActive) 2.5.dp else 0.75.dp

    Box(
        modifier = modifier
            .aspectRatio(0.64f)
            .clip(shape)
            .background(colors.fieldSurface, shape)
            .border(borderWidth, borderColor, shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        val img = thumb
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (selectionMode && isChecked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f)),
            )
        }

        if (selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isChecked) colors.toggle else Color.Black.copy(alpha = 0.42f),
                        CircleShape,
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isChecked) colors.toggle else Color.White.copy(alpha = 0.85f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isChecked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = contrastOn(colors.toggle),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Active wallpaper",
                    tint = contrastOn(colors.accent),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
