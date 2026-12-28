package io.github.ayankarmakar913.hyperion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.ReleaseInfo
import io.github.ayankarmakar913.hyperion.data.UpdateRepository
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.ui.DiagnosticsScreen
import io.github.ayankarmakar913.hyperion.ui.DrivesScreen
import io.github.ayankarmakar913.hyperion.ui.HidGadgetScreen
import io.github.ayankarmakar913.hyperion.ui.HomeScreen
import io.github.ayankarmakar913.hyperion.ui.SettingsScreen
import io.github.ayankarmakar913.hyperion.ui.UpdateAvailableDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBottomTab
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBottomTabs
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidGlassBackground
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidOverlayController
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidOverlayHost
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalLiquidOverlay
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import kotlinx.coroutines.launch

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional notification permission for LUKS2 alerts */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppPreferences.init(this)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            HyperionTheme {
                HyperionRootGate()
            }
        }
    }
}

@Composable
private fun HyperionRootGate() {
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val glassEnabled = LocalLiquidGlassEnabled.current

    var checking by remember { mutableStateOf(true) }
    var rooted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var autoUpdateRelease by remember { mutableStateOf<ReleaseInfo?>(null) }

    // Separate backdrop layers prevent recursive GraphicsLayer capture:
    // - bgBackdrop: solid black/white background only (safe for in-content controls)
    // - contentBackdrop: solid bg + scrolling tab content (used by floating frosted header & bottom bar)
    // - dialogBackdrop: whole screen + chrome (used by modal dialogs)
    val bgBackdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()
    val dialogBackdrop = rememberLayerBackdrop()
    val overlayController = remember { LiquidOverlayController() }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerClearance = statusBarTop + 76.dp

    fun checkRoot() {
        scope.launch {
            checking = true
            rooted = RootShell.hasRoot()
            checking = false
        }
    }

    LaunchedEffect(Unit) {
        checkRoot()
        // Auto-check GitHub Releases once on app launch; show popup if a newer non-dismissed release exists.
        val rel = UpdateRepository.checkLatestRelease().getOrNull()
        if (rel != null && rel.isNewer && rel.tagName != settings.dismissedUpdateTag) {
            autoUpdateRelease = rel
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    val tabs = listOf(
        NavTab(s.tabHome, Icons.Filled.Home),
        NavTab(s.tabDrives, Icons.Filled.Storage),
        NavTab(s.tabHid, Icons.Filled.Usb),
        NavTab(s.tabDiagnostics, Icons.Filled.Analytics),
    )

    CompositionLocalProvider(
        LocalAppBackdrop provides bgBackdrop,
        LocalDialogBackdrop provides dialogBackdrop,
        LocalLiquidOverlay provides overlayController,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(dialogBackdrop),
            ) {
                LiquidGlassBackground(
                    backdrop = bgBackdrop,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(contentBackdrop),
                ) {
                    when {
                        checking -> {
                            HyperionCard(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 32.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    HyperionSpinner(size = 28.dp, strokeWidth = 2.6.dp)
                                    BasicText(
                                        text = s.requestingRoot,
                                        style = TextStyle(
                                            color = colors.contentSecondary,
                                            fontSize = 13.5.sp,
                                        ),
                                    )
                                }
                            }
                        }
                        !rooted -> {
                            HyperionCard(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = null,
                                        tint = colors.red,
                                        modifier = Modifier.size(38.dp),
                                    )
                                    BasicText(
                                        text = s.rootRequiredTitle,
                                        style = TextStyle(
                                            color = colors.content,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    BasicText(
                                        text = s.rootRequiredBody,
                                        style = TextStyle(
                                            color = colors.contentSecondary,
                                            fontSize = 13.5.sp,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 19.sp,
                                        ),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    HyperionButton(
                                        onClick = { checkRoot() },
                                        backdrop = bgBackdrop,
                                        tint = colors.accent,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        BasicText(
                                            text = s.retryRoot,
                                            style = TextStyle(Color.White, 14.5.sp, FontWeight.SemiBold),
                                        )
                                    }
                                }
                            }
                        }
                        showSettings -> SettingsScreen(topClearance = headerClearance)
                        else -> {
                            when (selectedTab) {
                                0 -> HomeScreen(topClearance = headerClearance)
                                1 -> DrivesScreen(topClearance = headerClearance)
                                2 -> HidGadgetScreen(topClearance = headerClearance)
                                3 -> DiagnosticsScreen(topClearance = headerClearance)
                            }
                        }
                    }
                }

                // Top Bar: Floating liquid glass pill (Glass mode) OR clean solid Miuix top bar (Miuix mode)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            horizontal = if (glassEnabled) 16.dp else 0.dp,
                            vertical = if (glassEnabled) 10.dp else 0.dp,
                        ),
                ) {
                    val headerModifier = if (glassEnabled) {
                        Modifier
                            .fillMaxWidth()
                            .drawBackdrop(
                                backdrop = contentBackdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(2.dp.toPx())
                                    lens(12.dp.toPx(), 24.dp.toPx())
                                },
                                highlight = { Highlight.Default },
                                shadow = {
                                    Shadow(
                                        radius = 16.dp,
                                        color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f),
                                    )
                                },
                                onDrawSurface = { drawRect(colors.chromeSurface) },
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .background(colors.background)
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    }

                    Row(
                        modifier = headerModifier,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (showSettings) {
                                HyperionIconButton(
                                    onClick = { showSettings = false },
                                    size = 34.dp,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = s.back,
                                        tint = colors.content,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                            }
                            Column {
                                BasicText(
                                    text = if (showSettings) s.settings else s.appName,
                                    style = TextStyle(
                                        color = colors.content,
                                        fontSize = 18.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                BasicText(
                                    text = if (showSettings) s.appName else s.appSubtitle,
                                    style = TextStyle(
                                        color = colors.contentSecondary,
                                        fontSize = 11.sp,
                                    ),
                                )
                            }
                        }

                        if (!showSettings) {
                            HyperionIconButton(
                                onClick = { showSettings = true },
                                size = 36.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = s.settings,
                                    tint = colors.content,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                // Bottom Nav Bar: Liquid Glass pill (Glass mode) OR clean Miuix rounded bottom bar (Miuix mode)
                if (rooted && !showSettings) {
                    if (glassEnabled) {
                        LiquidBottomTabs(
                            selectedTabIndex = { selectedTab },
                            onTabSelected = { selectedTab = it },
                            backdrop = contentBackdrop,
                            tabsCount = tabs.size,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                val selected = index == selectedTab
                                val tint by animateColorAsState(
                                    targetValue = if (selected) colors.activeTab else colors.contentSecondary,
                                    label = "glass_tab_tint",
                                )
                                LiquidBottomTab(onClick = { selectedTab = index }) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    BasicText(
                                        text = tab.label,
                                        style = TextStyle(
                                            color = tint,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    } else {
                        MiuixBottomBar(
                            tabs = tabs,
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                        )
                    }
                }
            }

            // Same-window modal overlay layer rendered above captured screen
            LiquidOverlayHost(controller = overlayController)
        }
    }

    autoUpdateRelease?.let { rel ->
        UpdateAvailableDialog(
            release = rel,
            onLater = {
                AppPreferences.setDismissedUpdateTag(rel.tagName)
                autoUpdateRelease = null
            },
            onDismiss = { autoUpdateRelease = null },
        )
    }
}

@Composable
private fun MiuixBottomBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    Column(
        modifier = modifier
            .background(if (colors.isLight) Color(0xFFF9F9FB) else Color(0xFF141416))
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(colors.divider),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.activeTab else colors.contentSecondary,
                    label = "miuix_tab_tint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) colors.activeTab.copy(alpha = 0.12f) else Color.Transparent,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                    BasicText(
                        text = tab.label,
                        style = TextStyle(
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
