package io.github.ayankarmakar913.hyperion

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIcons
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperCategory
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperItem
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperRepository
import io.github.ayankarmakar913.hyperion.data.ReleaseInfo
import io.github.ayankarmakar913.hyperion.data.UpdateRepository
import io.github.ayankarmakar913.hyperion.data.WallpaperSwitchMode
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.ui.DiagnosticsScreen
import io.github.ayankarmakar913.hyperion.ui.DrivesScreen
import io.github.ayankarmakar913.hyperion.ui.HidGadgetScreen
import io.github.ayankarmakar913.hyperion.ui.GlassSettingsScreen
import io.github.ayankarmakar913.hyperion.ui.HomeScreen
import io.github.ayankarmakar913.hyperion.ui.OnlineCategoryBottomBar
import io.github.ayankarmakar913.hyperion.ui.OnlineWallpapersScreen
import io.github.ayankarmakar913.hyperion.ui.SelectedWallpapersScreen
import io.github.ayankarmakar913.hyperion.ui.SettingsScreen
import io.github.ayankarmakar913.hyperion.ui.SetupScreen
import io.github.ayankarmakar913.hyperion.ui.ThemeScreen
import io.github.ayankarmakar913.hyperion.ui.UpdateAvailableDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.design.LocalHyperionChromeState
import io.github.ayankarmakar913.hyperion.ui.design.rememberHyperionChromeState
import io.github.ayankarmakar913.hyperion.ui.design.setHyperionCardExpanded
import io.github.ayankarmakar913.hyperion.ui.glass.InteractiveHighlight
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBottomTab
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBottomTabs
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidGlassBackground
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidOverlayController
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidOverlayHost
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogStartPaneFraction
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalLiquidOverlay
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performEdgeHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAmoledEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalProgressiveStatusBlurEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private fun GraphicsLayerScope.applyLiquidStretch(highlight: InteractiveHighlight) {
    val width = size.width
    val heightPx = size.height
    val progress = highlight.pressProgress
    val scale = lerp(1f, 1f + 4.dp.toPx() / heightPx.coerceAtLeast(1f), progress)

    val maxOffset = size.minDimension.coerceAtLeast(1f)
    val initialDerivative = 0.05f
    val offset = highlight.offset
    translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
    translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

    val maxDragScale = 4.dp.toPx() / heightPx.coerceAtLeast(1f)
    val offsetAngle = atan2(offset.y, offset.x)
    scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) *
        (width / heightPx.coerceAtLeast(1f)).fastCoerceAtMost(1f)
    scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) *
        (heightPx / width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
}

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
    val frosted = LocalFrostedGlassEnabled.current
    val progressiveStatusBlur = LocalProgressiveStatusBlurEnabled.current
    val amoled = LocalAmoledEnabled.current
    val view = LocalView.current

    // Sync window background, system bar icon contrast, and touch sound flag ONLY when values change
    // (avoid running window flag updates on every recomposition/touch which caused 1-frame wake/resume flickers)
    LaunchedEffect(colors.isLight, colors.background, settings.touchSoundsEnabled) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        window.setBackgroundDrawable(ColorDrawable(colors.background.toArgb()))
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = colors.isLight
        controller.isAppearanceLightNavigationBars = colors.isLight
        view.isSoundEffectsEnabled = settings.touchSoundsEnabled
    }

    val showSetup = !settings.onboardingCompleted
    var checking by remember { mutableStateOf(settings.onboardingCompleted) }
    var rootChecked by remember { mutableStateOf(false) }
    var rooted by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsPaneSection by rememberSaveable { mutableIntStateOf(0) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var showOnlineWallpapers by rememberSaveable { mutableStateOf(false) }
    var showSelectedWallpapers by rememberSaveable { mutableStateOf(false) }
    var showGlassSettings by rememberSaveable { mutableStateOf(false) }
    var autoUpdateRelease by remember { mutableStateOf<ReleaseInfo?>(null) }

    // Shared Selected Wallpapers multi-select state so actions live in the bottom floating pill
    var selectedWpSelectionMode by remember { mutableStateOf(false) }
    var selectedWpFiles by remember { mutableStateOf(setOf<String>()) }
    var selectedWpConfirmRemove by remember { mutableStateOf(false) }

    LaunchedEffect(showSelectedWallpapers) {
        if (!showSelectedWallpapers) {
            selectedWpSelectionMode = false
            selectedWpFiles = emptySet()
            selectedWpConfirmRemove = false
        }
    }

    // Online Wallpapers shared state so the floating bottom category bar stays synced
    var onlineCategories by remember { mutableStateOf<List<OnlineWallpaperCategory>>(emptyList()) }
    var onlineSelectedIdx by rememberSaveable { mutableIntStateOf(0) }
    var pendingOnlineCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var onlineItems by remember { mutableStateOf<List<OnlineWallpaperItem>>(emptyList()) }
    var onlineLoadingCats by remember { mutableStateOf(false) }
    var onlineLoadingItems by remember { mutableStateOf(false) }
    var onlineError by remember { mutableStateOf<String?>(null) }
    var onlineLoadJob by remember { mutableStateOf<Job?>(null) }
    var onlineLoadedCatId by remember { mutableStateOf<String?>(null) }

    fun loadOnlineCategory(idx: Int) {
        val cat = onlineCategories.getOrNull(idx) ?: return
        val isSwitch = !cat.id.equals(onlineLoadedCatId, ignoreCase = true)
        onlineSelectedIdx = idx
        onlineLoadedCatId = cat.id
        if (isSwitch) {
            onlineItems = emptyList()
        }
        onlineLoadingItems = true
        onlineError = null
        onlineLoadJob?.cancel()
        onlineLoadJob = scope.launch {
            val result = OnlineWallpaperRepository.fetchWallpapers(cat)
            if (onlineLoadedCatId != cat.id) return@launch
            result
                .onSuccess { onlineItems = it }
                .onFailure { onlineError = io.github.ayankarmakar913.hyperion.data.friendlyNetworkError(it) }
            onlineLoadingItems = false
        }
    }

    fun loadOnlineGallery() {
        onlineLoadingCats = true
        onlineError = null
        scope.launch {
            OnlineWallpaperRepository.fetchCategories()
                .onSuccess { cats ->
                    onlineCategories = cats
                    if (cats.isNotEmpty()) {
                        val pendingId = pendingOnlineCategoryId
                        pendingOnlineCategoryId = null
                        val pendingIdx = if (!pendingId.isNullOrBlank()) {
                            cats.indexOfFirst { it.id.equals(pendingId, ignoreCase = true) }
                        } else {
                            -1
                        }
                        val targetIdx = if (pendingIdx >= 0) pendingIdx else onlineSelectedIdx.coerceIn(0, cats.lastIndex)
                        loadOnlineCategory(targetIdx)
                    } else {
                        onlineItems = emptyList()
                    }
                }
                .onFailure { onlineError = io.github.ayankarmakar913.hyperion.data.friendlyNetworkError(it) }
            onlineLoadingCats = false
        }
    }

    LaunchedEffect(showOnlineWallpapers) {
        if (showOnlineWallpapers && onlineCategories.isEmpty()) {
            loadOnlineGallery()
        }
    }

    // Scroll-linked auto-hide state + top/bottom overscroll haptic bounce
    val chromeState = rememberHyperionChromeState(
        onEdgeBounce = { performEdgeHaptic(view, settings.hapticsEnabled) },
    )
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }

    // Always reset floating bars to visible on navigation or engine toggle
    LaunchedEffect(selectedTab, showSettings, showTheme, showOnlineWallpapers, showSelectedWallpapers, showGlassSettings, selectedWpSelectionMode, glassEnabled) {
        chromeState.show()
    }

    // Multi-wallpaper auto-switch: custom editable H/M timed rotation
    LaunchedEffect(
        settings.wallpaperEnabled,
        settings.wallpaperSwitchMode,
        settings.wallpaperIntervalHours,
        settings.wallpaperIntervalMinutes,
        settings.wallpapers.size,
    ) {
        val intervalMs = settings.timedIntervalMs
        if (settings.wallpaperEnabled && settings.wallpapers.size >= 2 && intervalMs != null) {
            while (true) {
                delay(intervalMs)
                AppPreferences.nextWallpaper()
            }
        }
    }

    // Multi-wallpaper auto-switch: cycle on app resume (skips initial composition resume)
    val lifecycleOwner = LocalLifecycleOwner.current
    val curSettings by rememberUpdatedState(settings)
    var sawFirstResume by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sawFirstResume) {
                    val st = curSettings
                    if (st.wallpaperEnabled &&
                        st.wallpapers.size >= 2 &&
                        st.wallpaperSwitchMode == WallpaperSwitchMode.ON_OPEN
                    ) {
                        AppPreferences.nextWallpaper()
                    }
                } else {
                    sawFirstResume = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hideProgress by animateFloatAsState(
        targetValue = if (chromeState.barsVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "chrome_hide_progress",
    )

    // Separate backdrop layers prevent recursive GraphicsLayer capture in Liquid Glass mode:
    val bgBackdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()
    val dialogBackdrop = rememberLayerBackdrop()
    val overlayController = remember { LiquidOverlayController() }
    val topBarHighlight = remember(scope) { InteractiveHighlight(animationScope = scope) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerClearance = statusBarTop + 76.dp
    val config = LocalConfiguration.current
    val isDualPane = config.screenWidthDp >= 720
    val isTablet = config.smallestScreenWidthDp >= 600
    val effectivePredictiveBack = !isTablet && settings.predictiveBackEnabled

    fun checkRoot(forceRefresh: Boolean = false) {
        scope.launch {
            checking = true
            rooted = RootShell.hasRoot(forceRefresh = forceRefresh)
            rootChecked = true
            checking = false
        }
    }

    LaunchedEffect(settings.onboardingCompleted) {
        if (settings.onboardingCompleted) {
            if (!rootChecked) checkRoot()
            val rel = UpdateRepository.checkLatestRelease().getOrNull()
            if (rel != null && rel.isNewer && rel.tagName != curSettings.dismissedUpdateTag) {
                autoUpdateRelease = rel
            }
        }
    }

    var backDragProgress by remember { mutableFloatStateOf(0f) }
    var backSwipeEdge by remember { mutableIntStateOf(0) }
    var skipNextSlide by remember { mutableStateOf(false) }
    val canGoBack = !showSetup && (showOnlineWallpapers || showSelectedWallpapers || showGlassSettings || showTheme || showSettings || selectedTab != 0)
    LaunchedEffect(effectivePredictiveBack) {
        if (!effectivePredictiveBack) backDragProgress = 0f
    }
    PredictiveBackHandler(enabled = canGoBack && effectivePredictiveBack) { progress ->
        try {
            progress.collect { backEvent ->
                backDragProgress = backEvent.progress.coerceIn(0f, 1f)
                backSwipeEdge = backEvent.swipeEdge
            }
            skipNextSlide = true
            backDragProgress = 0f
            when {
                showOnlineWallpapers -> showOnlineWallpapers = false
                showSelectedWallpapers -> showSelectedWallpapers = false
                showGlassSettings -> showGlassSettings = false
                showTheme -> showTheme = false
                showSettings -> showSettings = false
                selectedTab != 0 -> selectedTab = 0
            }
        } catch (_: CancellationException) {
            backDragProgress = 0f
        }
    }
    BackHandler(enabled = canGoBack && !effectivePredictiveBack) {
        backSwipeEdge = 0
        skipNextSlide = false
        when {
            showOnlineWallpapers -> showOnlineWallpapers = false
            showSelectedWallpapers -> showSelectedWallpapers = false
            showGlassSettings -> showGlassSettings = false
            showTheme -> showTheme = false
            showSettings -> showSettings = false
            selectedTab != 0 -> selectedTab = 0
        }
    }

    val tabs = listOf(
        NavTab(s.tabHome, HyperionIcons.HomeFilled, HyperionIcons.HomeOutlined),
        NavTab(s.tabDrives, HyperionIcons.DrivesFilled, HyperionIcons.DrivesOutlined),
        NavTab(s.tabHid, HyperionIcons.UsbFilled, HyperionIcons.UsbOutlined),
        NavTab(s.tabDiagnostics, HyperionIcons.DiagnosticsFilled, HyperionIcons.DiagnosticsOutlined),
    )

    CompositionLocalProvider(
        LocalAppBackdrop provides bgBackdrop,
        LocalDialogBackdrop provides dialogBackdrop,
        LocalDialogStartPaneFraction provides if (isDualPane && showSettings) 0.38f else 0f,
        LocalLiquidOverlay provides overlayController,
        LocalHyperionChromeState provides chromeState,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Keep body content outside the engine branch so switching Liquid Glass <-> Miuix
            // never destroys screen state (expanded cards, scroll position, loaded data).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(dialogBackdrop),
            ) {
                if (showSetup) {
                    LiquidGlassBackground(
                        backdrop = bgBackdrop,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        SetupScreen(
                            statusBarTop = statusBarTop,
                            rootChecking = checking,
                            rootChecked = rootChecked,
                            rooted = rooted,
                            onCheckRoot = { checkRoot(forceRefresh = true) },
                            onComplete = { AppPreferences.completeOnboarding() },
                        )
                    }
                } else {
                LiquidGlassBackground(
                    backdrop = bgBackdrop,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(contentBackdrop)
                        .nestedScroll(chromeState.nestedScrollConnection),
                ) {
                    HyperionBodyContent(
                        isDualPane = isDualPane,
                        checking = checking,
                        rooted = rooted,
                        showSettings = showSettings,
                        showTheme = showTheme,
                        showOnlineWallpapers = showOnlineWallpapers,
                        showSelectedWallpapers = showSelectedWallpapers,
                        showGlassSettings = showGlassSettings,
                        selectedTab = selectedTab,
                        topClearance = headerClearance,
                        backDragProgress = backDragProgress,
                        backSwipeEdge = backSwipeEdge,
                        skipNextSlide = skipNextSlide,
                        onConsumedSkipSlide = { skipNextSlide = false },
                        onlineCategories = onlineCategories,
                        onlineSelectedIdx = onlineSelectedIdx,
                        onlineItems = onlineItems,
                        onlineLoadingCats = onlineLoadingCats,
                        onlineLoadingItems = onlineLoadingItems,
                        onlineError = onlineError,
                        onRefreshOnline = { loadOnlineGallery() },
                        onOpenTheme = {
                            if (showSettings) {
                                showOnlineWallpapers = false
                                showSelectedWallpapers = false
                                showGlassSettings = false
                                showTheme = true
                            }
                        },
                        onOpenGlassSettings = {
                            if (showSettings) {
                                showOnlineWallpapers = false
                                showSelectedWallpapers = false
                                showTheme = false
                                showGlassSettings = true
                            }
                        },
                        onOpenOnlineWallpapers = {
                            if (showSettings) {
                                showGlassSettings = false
                                showSelectedWallpapers = false
                                showTheme = true
                                showOnlineWallpapers = true
                            }
                        },
                        onOpenSelectedWallpapers = {
                            if (showSettings) {
                                showGlassSettings = false
                                showOnlineWallpapers = false
                                showTheme = true
                                showSelectedWallpapers = true
                            }
                        },
                        onOpenOnlineCategory = { catId ->
                            showGlassSettings = false
                            showSelectedWallpapers = false
                            showTheme = true
                            showOnlineWallpapers = true
                            val foundIdx = onlineCategories.indexOfFirst { it.id.equals(catId, ignoreCase = true) }
                            if (foundIdx >= 0) {
                                loadOnlineCategory(foundIdx)
                            } else {
                                pendingOnlineCategoryId = catId
                                if (onlineCategories.isNotEmpty()) loadOnlineCategory(onlineSelectedIdx.coerceIn(0, onlineCategories.lastIndex))
                            }
                        },
                        onNavigateToTab = { tabIdx ->
                            showOnlineWallpapers = false
                            showSelectedWallpapers = false
                            showGlassSettings = false
                            showTheme = false
                            showSettings = false
                            selectedTab = tabIdx.coerceIn(0, tabs.lastIndex)
                        },
                        onClearSettingsSubRoutes = {
                            showOnlineWallpapers = false
                            showSelectedWallpapers = false
                            showGlassSettings = false
                            showTheme = false
                        },
                        settingsPaneSection = settingsPaneSection,
                        onSelectSettingsPaneSection = { settingsPaneSection = it },
                        selectedWpSelectionMode = selectedWpSelectionMode,
                        selectedWpFiles = selectedWpFiles,
                        selectedWpConfirmRemove = selectedWpConfirmRemove,
                        onSelectedWpSelectionModeChange = { selectedWpSelectionMode = it },
                        onSelectedWpFilesChange = { selectedWpFiles = it },
                        onSelectedWpConfirmRemoveChange = { selectedWpConfirmRemove = it },
                        onRetryRoot = { checkRoot(forceRefresh = true) },
                    )
                }

                // Status bar progressive blur (when enabled) or subtle auto-hide scrim
                StatusBarScrim(
                    statusBarTop = statusBarTop,
                    color = colors.background,
                    hideProgress = hideProgress,
                    progressiveBlur = progressiveStatusBlur,
                    backdrop = contentBackdrop,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                val pillBg = when {
                    amoled -> Color(0xFF000000)
                    colors.isLight -> Color(0xFFFFFFFF)
                    else -> Color(0xFF1E1E22)
                }
                val pillShadowAlpha = if (colors.isLight) 0.12f else 0.45f
                val iconBtnBg = when {
                    frosted && colors.isLight -> Color.White.copy(alpha = 0.58f)
                    frosted && !colors.isLight -> Color(0xFF2C2C32).copy(alpha = 0.54f)
                    amoled -> Color(0xFF18181B)
                    colors.isLight -> Color(0xFFEBEBF0)
                    else -> Color(0xFF2C2C2E)
                }

                if (glassEnabled) {
                    // Floating Liquid Glass top pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .onSizeChanged { topBarHeightPx = it.height }
                            .graphicsLayer {
                                translationY = -topBarHeightPx * hideProgress
                                alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                            }
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBackdrop(
                                    backdrop = contentBackdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        vibrancy()
                                        val topBright = if (frosted) settings.frostedBrightness else settings.glassBrightness
                                        val topSat = if (frosted) settings.frostedSaturation else settings.glassSaturation
                                        if (topBright != 0f || topSat != 1f) {
                                            colorControls(
                                                brightness = topBright,
                                                saturation = topSat,
                                            )
                                        }
                                        val topBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
                                        if (topBlurDp > 0.1f) {
                                            blur(topBlurDp.dp.toPx())
                                        }
                                        if (settings.glassLensHeightDp > 0.1f && settings.glassLensAmountDp > 0.1f) {
                                            lens(
                                                settings.glassLensHeightDp.dp.toPx(),
                                                (settings.glassLensAmountDp * 0.75f).dp.toPx(),
                                                depthEffect = settings.glassDepthEffect,
                                                chromaticAberration = settings.glassChromaticAberration,
                                            )
                                        }
                                    },
                                    highlight = { Highlight.Default },
                                    shadow = {
                                        Shadow(
                                            radius = 16.dp,
                                            color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f),
                                        )
                                    },
                                    layerBlock = { applyLiquidStretch(topBarHighlight) },
                                    onDrawSurface = { drawRect(colors.chromeSurface) },
                                )
                                .then(topBarHighlight.modifier.then(topBarHighlight.gestureModifier))
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                if (showSettings || showTheme || showOnlineWallpapers || showSelectedWallpapers || showGlassSettings) {
                                    HyperionIconButton(
                                        onClick = {
                                            backSwipeEdge = 0
                                            when {
                                                showOnlineWallpapers -> showOnlineWallpapers = false
                                                showSelectedWallpapers -> showSelectedWallpapers = false
                                                showGlassSettings -> showGlassSettings = false
                                                showTheme -> showTheme = false
                                                else -> showSettings = false
                                            }
                                        },
                                        size = 34.dp,
                                        enabled = chromeState.barsVisible,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = s.back,
                                            tint = colors.content,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column {
                                    BasicText(
                                        text = when {
                                            showOnlineWallpapers -> s.onlineWallpaper
                                            showSelectedWallpapers -> "Selected Wallpapers"
                                            showGlassSettings -> s.glassSettings
                                            showTheme -> s.themeSection
                                            showSettings -> s.settings
                                            else -> s.appName
                                        },
                                        style = TextStyle(
                                            color = colors.content,
                                            fontSize = 18.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    BasicText(
                                        text = when {
                                            showOnlineWallpapers -> s.themeSection
                                            showSelectedWallpapers -> s.themeSection
                                            showGlassSettings -> s.settings
                                            showTheme -> s.settings
                                            showSettings -> s.appName
                                            else -> s.appSubtitle
                                        },
                                        style = TextStyle(
                                            color = colors.contentSecondary,
                                            fontSize = 11.sp,
                                        ),
                                    )
                                }
                            }
                            if (!showSettings && !showTheme && !showOnlineWallpapers && !showSelectedWallpapers && !showGlassSettings) {
                                HyperionIconButton(
                                    onClick = {
                                        if (!showSettings && !showTheme && !showOnlineWallpapers && !showSelectedWallpapers && !showGlassSettings) {
                                            settingsPaneSection = 0
                                            if (isDualPane) {
                                                setHyperionCardExpanded("settings_appearance", true)
                                                setHyperionCardExpanded("settings_language_behavior", false)
                                                setHyperionCardExpanded("settings_tools_updates", false)
                                            }
                                            showSettings = true
                                        }
                                    },
                                    size = 36.dp,
                                    enabled = chromeState.barsVisible,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = s.settings,
                                        tint = colors.content,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Floating Liquid Glass bottom pill (Home tabs, Online Wallpaper categories, OR Selected Wallpapers actions)
                    val rightPaneBottomActive = isDualPane && showSettings
                    if (rooted && showSelectedWallpapers && selectedWpSelectionMode) {
                        val allSelected = settings.wallpapers.isNotEmpty() && selectedWpFiles.size == settings.wallpapers.size
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .graphicsLayer {
                                    translationY = bottomBarHeightPx * hideProgress
                                    alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                                }
                                .navigationBarsPadding()
                                .padding(vertical = 12.dp),
                        ) {
                            if (rightPaneBottomActive) Spacer(Modifier.weight(0.38f))
                            Box(
                                modifier = Modifier.weight(if (rightPaneBottomActive) 0.62f else 1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                SelectedWallpapersActionPill(
                                    selectedCount = selectedWpFiles.size,
                                    allSelected = allSelected,
                                    glassEnabled = true,
                                    frosted = frosted,
                                    pillBg = colors.chromeSurface,
                                    backdrop = contentBackdrop,
                                    enabled = chromeState.barsVisible,
                                    onToggleSelectAll = {
                                        selectedWpFiles = if (allSelected) emptySet() else settings.wallpapers.toSet()
                                    },
                                    onDelete = { selectedWpConfirmRemove = true },
                                    onClose = {
                                        selectedWpSelectionMode = false
                                        selectedWpFiles = emptySet()
                                    },
                                    modifier = Modifier
                                        .widthIn(max = 460.dp)
                                        .padding(horizontal = 16.dp),
                                )
                            }
                        }
                    } else if (rooted && showOnlineWallpapers && onlineCategories.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .graphicsLayer {
                                    translationY = bottomBarHeightPx * hideProgress
                                    alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                                }
                                .navigationBarsPadding()
                                .padding(vertical = 12.dp),
                        ) {
                            if (rightPaneBottomActive) Spacer(Modifier.weight(0.38f))
                            Box(
                                modifier = Modifier.weight(if (rightPaneBottomActive) 0.62f else 1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                OnlineCategoryBottomBar(
                                    categories = onlineCategories,
                                    selectedIndex = onlineSelectedIdx,
                                    onSelect = { loadOnlineCategory(it) },
                                    enabled = chromeState.barsVisible,
                                    backdrop = contentBackdrop,
                                    modifier = Modifier
                                        .widthIn(max = 520.dp)
                                        .padding(horizontal = 16.dp),
                                )
                            }
                        }
                    } else if (rooted && !showSettings && !showTheme && !showOnlineWallpapers && !showSelectedWallpapers && !showGlassSettings) {
                        LiquidBottomTabs(
                            selectedTabIndex = { selectedTab },
                            onTabSelected = { selectedTab = it },
                            backdrop = contentBackdrop,
                            tabsCount = tabs.size,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 420.dp)
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .graphicsLayer {
                                    translationY = bottomBarHeightPx * hideProgress
                                    alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                                }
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
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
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
                    }
                } else {
                    // Floating Miuix pill top bar (solid opaque or live blurred frosted glass)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .onSizeChanged { topBarHeightPx = it.height }
                            .graphicsLayer {
                                translationY = -topBarHeightPx * hideProgress
                                alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                            }
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { applyLiquidStretch(topBarHighlight) }
                                .then(
                                    if (frosted) {
                                        Modifier
                                            .drawBackdrop(
                                                backdrop = contentBackdrop,
                                                shape = { CircleShape },
                                                effects = {
                                                    vibrancy()
                                                    if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                                                        colorControls(
                                                            brightness = settings.frostedBrightness,
                                                            saturation = settings.frostedSaturation,
                                                        )
                                                    }
                                                    if (settings.frostedBlurDp > 0.1f) {
                                                        blur(settings.frostedBlurDp.dp.toPx())
                                                    }
                                                },
                                                shadow = {
                                                    Shadow(
                                                        radius = 12.dp,
                                                        color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f),
                                                    )
                                                },
                                                onDrawSurface = { drawRect(colors.chromeSurface) },
                                            )
                                            .border(0.75.dp, colors.cardBorder, CircleShape)
                                    } else {
                                        Modifier
                                            .shadow(
                                                elevation = 6.dp,
                                                shape = CircleShape,
                                                ambientColor = Color.Black.copy(alpha = pillShadowAlpha),
                                                spotColor = Color.Black.copy(alpha = pillShadowAlpha),
                                            )
                                            .clip(CircleShape)
                                            .background(pillBg, CircleShape)
                                            .border(0.75.dp, colors.cardBorder, CircleShape)
                                    }
                                )
                                .clip(CircleShape)
                                .then(topBarHighlight.modifier.then(topBarHighlight.gestureModifier))
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                if (showSettings || showTheme || showOnlineWallpapers || showSelectedWallpapers || showGlassSettings) {
                                    MiuixIconButton(
                                        onClick = {
                                            performClickHaptic(view, settings.hapticsEnabled)
                                            playClickSound(view, settings.touchSoundsEnabled)
                                            backSwipeEdge = 0
                                            when {
                                                showOnlineWallpapers -> showOnlineWallpapers = false
                                                showSelectedWallpapers -> showSelectedWallpapers = false
                                                showGlassSettings -> showGlassSettings = false
                                                showTheme -> showTheme = false
                                                else -> showSettings = false
                                            }
                                        },
                                        enabled = chromeState.barsVisible,
                                        backgroundColor = iconBtnBg,
                                        cornerRadius = 17.dp,
                                        minWidth = 34.dp,
                                        minHeight = 34.dp,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = s.back,
                                            tint = colors.content,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column {
                                    BasicText(
                                        text = when {
                                            showOnlineWallpapers -> s.onlineWallpaper
                                            showSelectedWallpapers -> "Selected Wallpapers"
                                            showGlassSettings -> s.glassSettings
                                            showTheme -> s.themeSection
                                            showSettings -> s.settings
                                            else -> s.appName
                                        },
                                        style = TextStyle(
                                            color = colors.content,
                                            fontSize = 18.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    BasicText(
                                        text = when {
                                            showOnlineWallpapers -> s.themeSection
                                            showSelectedWallpapers -> s.themeSection
                                            showGlassSettings -> s.settings
                                            showTheme -> s.settings
                                            showSettings -> s.appName
                                            else -> s.appSubtitle
                                        },
                                        style = TextStyle(
                                            color = colors.contentSecondary,
                                            fontSize = 11.sp,
                                        ),
                                    )
                                }
                            }
                            if (!showSettings && !showTheme && !showOnlineWallpapers && !showSelectedWallpapers && !showGlassSettings) {
                                MiuixIconButton(
                                    onClick = {
                                        if (!showSettings && !showTheme && !showOnlineWallpapers && !showSelectedWallpapers && !showGlassSettings) {
                                            performClickHaptic(view, settings.hapticsEnabled)
                                            playClickSound(view, settings.touchSoundsEnabled)
                                            settingsPaneSection = 0
                                            if (isDualPane) {
                                                setHyperionCardExpanded("settings_appearance", true)
                                                setHyperionCardExpanded("settings_language_behavior", false)
                                                setHyperionCardExpanded("settings_tools_updates", false)
                                            }
                                            showSettings = true
                                        }
                                    },
                                    enabled = chromeState.barsVisible,
                                    backgroundColor = iconBtnBg,
                                    cornerRadius = 18.dp,
                                    minWidth = 36.dp,
                                    minHeight = 36.dp,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = s.settings,
                                        tint = colors.content,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Floating Miuix bottom bar (Home tabs, Online Wallpaper categories, OR Selected Wallpapers actions)
                    val rightPaneBottomActive = isDualPane && showSettings
                    if (rooted && showSelectedWallpapers && selectedWpSelectionMode) {
                        val allSelected = settings.wallpapers.isNotEmpty() && selectedWpFiles.size == settings.wallpapers.size
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .graphicsLayer {
                                    translationY = bottomBarHeightPx * hideProgress
                                    alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                                }
                                .navigationBarsPadding()
                                .padding(vertical = 12.dp),
                        ) {
                            if (rightPaneBottomActive) Spacer(Modifier.weight(0.38f))
                            Box(
                                modifier = Modifier.weight(if (rightPaneBottomActive) 0.62f else 1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                SelectedWallpapersActionPill(
                                    selectedCount = selectedWpFiles.size,
                                    allSelected = allSelected,
                                    glassEnabled = false,
                                    frosted = frosted,
                                    pillBg = pillBg,
                                    backdrop = contentBackdrop,
                                    enabled = chromeState.barsVisible,
                                    onToggleSelectAll = {
                                        selectedWpFiles = if (allSelected) emptySet() else settings.wallpapers.toSet()
                                    },
                                    onDelete = { selectedWpConfirmRemove = true },
                                    onClose = {
                                        selectedWpSelectionMode = false
                                        selectedWpFiles = emptySet()
                                    },
                                    modifier = Modifier
                                        .widthIn(max = 460.dp)
                                        .padding(horizontal = 16.dp),
                                )
                            }
                        }
                    } else if (rooted && showOnlineWallpapers && onlineCategories.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .graphicsLayer {
                                    translationY = bottomBarHeightPx * hideProgress
                                    alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                                }
                                .navigationBarsPadding()
                                .padding(vertical = 12.dp),
                        ) {
                            if (rightPaneBottomActive) Spacer(Modifier.weight(0.38f))
                            Box(
                                modifier = Modifier.weight(if (rightPaneBottomActive) 0.62f else 1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                OnlineCategoryBottomBar(
                                    categories = onlineCategories,
                                    selectedIndex = onlineSelectedIdx,
                                    onSelect = { loadOnlineCategory(it) },
                                    enabled = chromeState.barsVisible,
                                    backdrop = contentBackdrop,
                                    modifier = Modifier
                                        .widthIn(max = 520.dp)
                                        .padding(horizontal = 16.dp),
                                )
                            }
                        }
                    } else if (rooted && !showSettings && !showTheme && !showOnlineWallpapers && !showSelectedWallpapers && !showGlassSettings) {
                        MiuixPillBottomBar(
                            tabs = tabs,
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it },
                            enabled = chromeState.barsVisible,
                            pillBg = pillBg,
                            shadowAlpha = pillShadowAlpha,
                            backdrop = contentBackdrop,
                            frosted = frosted,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 420.dp)
                                .onSizeChanged { bottomBarHeightPx = it.height }
                                .graphicsLayer {
                                    translationY = bottomBarHeightPx * hideProgress
                                    alpha = (1f - hideProgress * 0.55f).coerceIn(0f, 1f)
                                }
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
                }
            }

            // Same-window modal overlay host (used by both Liquid Glass & crash-free Miuix dialogs)
            LiquidOverlayHost(controller = overlayController)
        }
    }

    if (!showSetup) {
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
}

@Composable
private fun MiuixPillBottomBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    pillBg: Color,
    shadowAlpha: Float,
    backdrop: Backdrop,
    frosted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val scope = rememberCoroutineScope()

    val count = tabs.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val pos = remember(count) { Animatable(safeIndex.toFloat()) }
    var dragging by remember { mutableStateOf(false) }

    val curEnabled by rememberUpdatedState(enabled)
    val curSafeIndex by rememberUpdatedState(safeIndex)
    val curOnSelect by rememberUpdatedState(onSelect)

    LaunchedEffect(safeIndex, dragging) {
        if (!dragging) {
            pos.animateTo(
                targetValue = safeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (dragging) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "miuix_nav_pill_scale",
    )
    val activeVisualIndex = if (dragging) pos.value.roundToInt().coerceIn(0, count - 1) else safeIndex

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (frosted) {
                    Modifier
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                                    colorControls(
                                        brightness = settings.frostedBrightness,
                                        saturation = settings.frostedSaturation,
                                    )
                                }
                                if (settings.frostedBlurDp > 0.1f) {
                                    blur(settings.frostedBlurDp.dp.toPx())
                                }
                            },
                            shadow = {
                                Shadow(
                                    radius = 12.dp,
                                    color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f),
                                )
                            },
                            onDrawSurface = { drawRect(colors.chromeSurface) },
                        )
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                } else {
                    Modifier
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = shadowAlpha),
                            spotColor = Color.Black.copy(alpha = shadowAlpha),
                        )
                        .clip(CircleShape)
                        .background(pillBg, CircleShape)
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                }
            )
            .height(54.dp)
            .padding(4.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val slotWidth = maxWidth / count
            val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val slotWidthPx = (totalWidthPx / count).coerceAtLeast(1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, slotWidthPx, isLtr) {
                        var lastTickIdx = curSafeIndex
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                if (!curEnabled) return@detectHorizontalDragGestures
                                val xEff = if (isLtr) startOffset.x else (totalWidthPx - startOffset.x)
                                val pillStart = pos.value * slotWidthPx
                                val pillEnd = pillStart + slotWidthPx
                                // Only start dragging when the user touches directly ON the active pill
                                if (xEff < pillStart || xEff > pillEnd) return@detectHorizontalDragGestures
                                dragging = true
                                lastTickIdx = pos.value.roundToInt().coerceIn(0, count - 1)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!curEnabled || !dragging) return@detectHorizontalDragGestures
                                change.consume()
                                val delta = (dragAmount / slotWidthPx) * if (isLtr) 1f else -1f
                                val next = (pos.value + delta).coerceIn(0f, (count - 1).toFloat())
                                val hovered = next.roundToInt().coerceIn(0, count - 1)
                                if (hovered != lastTickIdx) {
                                    lastTickIdx = hovered
                                    performLightToggleHaptic(view, true, hapticsEnabled)
                                }
                                scope.launch { pos.snapTo(next) }
                            },
                            onDragEnd = {
                                if (!dragging) return@detectHorizontalDragGestures
                                dragging = false
                                val targetIdx = pos.value.roundToInt().coerceIn(0, count - 1)
                                scope.launch {
                                    pos.animateTo(
                                        targetValue = targetIdx.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                                if (targetIdx != curSafeIndex) {
                                    playClickSound(view, soundEnabled)
                                    curOnSelect(targetIdx)
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                scope.launch {
                                    pos.animateTo(
                                        targetValue = curSafeIndex.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            },
                        )
                    },
            ) {
                // Draggable sliding active pill matching Theme Mode style (GPU translationX)
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = pos.value * slotWidthPx * if (isLtr) 1f else -1f
                        }
                        .clip(CircleShape)
                        .background(colors.activeTab, CircleShape),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val selectedInk = contrastOn(colors.activeTab)
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == activeVisualIndex
                        val tint by animateColorAsState(
                            targetValue = if (selected) selectedInk else colors.contentSecondary,
                            label = "miuix_nav_item_tint",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    enabled = enabled,
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Tab,
                                ) {
                                    if (index != safeIndex) {
                                        performLightToggleHaptic(view, true, hapticsEnabled)
                                        playClickSound(view, soundEnabled)
                                        onSelect(index)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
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
            }
        }
    }
}

@Composable
internal fun StatusBarScrim(
    statusBarTop: Dp,
    color: Color,
    hideProgress: Float,
    progressiveBlur: Boolean,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    if (progressiveBlur) {
        // Multi-band feathered progressive blur: subtle at the lower edge, completely blurred at top of status bar
        val bands = listOf(
            (statusBarTop + 34.dp) to 6.dp,
            (statusBarTop + 24.dp) to 12.dp,
            (statusBarTop + 14.dp) to 20.dp,
            (statusBarTop + 6.dp) to 30.dp,
        )
        Box(modifier = modifier.fillMaxWidth()) {
            bands.forEach { (height, blurRadius) ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black,
                                    0.45f to Color.Black.copy(alpha = 0.85f),
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { RectangleShape },
                            effects = {
                                blur(blurRadius.toPx())
                            },
                            onDrawSurface = {},
                        ),
                )
            }
        }
        return
    }
    // No white/black tint scrim when progressive status blur is off — keep status bar completely clean
}

@Composable
private fun SelectedWallpapersActionPill(
    selectedCount: Int,
    allSelected: Boolean,
    glassEnabled: Boolean,
    frosted: Boolean,
    pillBg: Color,
    backdrop: Backdrop,
    enabled: Boolean,
    onToggleSelectAll: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val hapticsEnabled = settings.hapticsEnabled
    val soundEnabled = settings.touchSoundsEnabled

    // Frosted Glass mode renders BOTH the outer bar and inner buttons frosted.
    // Pure Liquid Glass renders the outer bar liquid glass and inner buttons frosted.
    // Plain Miuix renders solid surfaces with no button borders.
    val barIsLiquid = glassEnabled && !frosted

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                when {
                    barIsLiquid -> Modifier
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                vibrancy()
                                if (settings.glassBrightness != 0f || settings.glassSaturation != 1f) {
                                    colorControls(
                                        brightness = settings.glassBrightness,
                                        saturation = settings.glassSaturation,
                                    )
                                }
                                if (settings.glassBlurDp > 0.1f) blur(settings.glassBlurDp.dp.toPx())
                                if (settings.glassLensHeightDp > 0.1f && settings.glassLensAmountDp > 0.1f) {
                                    lens(
                                        settings.glassLensHeightDp.dp.toPx(),
                                        (settings.glassLensAmountDp * 0.75f).dp.toPx(),
                                        depthEffect = settings.glassDepthEffect,
                                        chromaticAberration = settings.glassChromaticAberration,
                                    )
                                }
                            },
                            highlight = { Highlight.Default },
                            shadow = {
                                Shadow(
                                    radius = 16.dp,
                                    color = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.40f),
                                )
                            },
                            onDrawSurface = { drawRect(colors.chromeSurface) },
                        )
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                    frosted -> Modifier
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                                    colorControls(
                                        brightness = settings.frostedBrightness,
                                        saturation = settings.frostedSaturation,
                                    )
                                }
                                if (settings.frostedBlurDp > 0.1f) blur(settings.frostedBlurDp.dp.toPx())
                            },
                            shadow = {
                                Shadow(
                                    radius = 12.dp,
                                    color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f),
                                )
                            },
                            onDrawSurface = { drawRect(colors.chromeSurface) },
                        )
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                    else -> Modifier
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.45f),
                            spotColor = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.45f),
                        )
                        .clip(CircleShape)
                        .background(pillBg, CircleShape)
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                }
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Match homepage resting bar pill fill & frosted glass optics
        val pillBtnFill = if (glassEnabled) {
            if (colors.isLight) Color.Black.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.30f)
        } else if (frosted) {
            if (colors.isLight) Color.Black.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.30f)
        } else {
            colors.fieldSurface
        }
        val frostedPillBlurDp = settings.frostedBlurDp.coerceAtLeast(2f)
        val pillBtnBorder = if (colors.isLight) {
            Color.Black.copy(alpha = 0.10f)
        } else {
            Color.White.copy(alpha = 0.22f)
        }
        val deleteAlpha = if (enabled && selectedCount > 0) 1f else 0.45f
        val deleteFill = if (glassEnabled || frosted) {
            colors.red.copy(alpha = (if (colors.isLight) 0.16f else 0.24f) * deleteAlpha + 0.04f)
        } else {
            colors.red.copy(alpha = 0.14f)
        }

        val selectAllMod = if (glassEnabled || frosted) {
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                            colorControls(
                                brightness = settings.frostedBrightness,
                                saturation = settings.frostedSaturation,
                            )
                        }
                        if (frostedPillBlurDp > 0.1f) blur(frostedPillBlurDp.dp.toPx())
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.45f) },
                    onDrawSurface = { drawRect(pillBtnFill) },
                )
                .border(0.75.dp, pillBtnBorder, Capsule())
        } else {
            Modifier
                .clip(Capsule())
                .background(pillBtnFill, Capsule())
        }

        val deleteMod = if (glassEnabled || frosted) {
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                            colorControls(
                                brightness = settings.frostedBrightness,
                                saturation = settings.frostedSaturation,
                            )
                        }
                        if (frostedPillBlurDp > 0.1f) blur(frostedPillBlurDp.dp.toPx())
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.45f) },
                    onDrawSurface = { drawRect(deleteFill) },
                )
                .border(0.75.dp, colors.red.copy(alpha = 0.42f * deleteAlpha), Capsule())
        } else {
            Modifier
                .clip(Capsule())
                .background(deleteFill, Capsule())
        }

        // Static pill buttons (no drag, no X button)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .then(selectAllMod)
                .clickable(enabled = enabled) {
                    performLightToggleHaptic(view, !allSelected, hapticsEnabled)
                    playClickSound(view, soundEnabled)
                    onToggleSelectAll()
                },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = if (allSelected) "Clear All" else "Select All",
                maxLines = 1,
                style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .then(deleteMod)
                .clickable(enabled = enabled && selectedCount > 0) {
                    performClickHaptic(view, hapticsEnabled)
                    playClickSound(view, soundEnabled)
                    onDelete()
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = null,
                tint = colors.red.copy(alpha = deleteAlpha),
                modifier = Modifier.size(16.dp),
            )
            BasicText(
                text = "Remove ($selectedCount)",
                maxLines = 1,
                style = TextStyle(colors.red.copy(alpha = deleteAlpha), 12.5.sp, FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.HyperionBodyContent(
    isDualPane: Boolean,
    checking: Boolean,
    rooted: Boolean,
    showSettings: Boolean,
    showTheme: Boolean,
    showOnlineWallpapers: Boolean,
    showSelectedWallpapers: Boolean,
    showGlassSettings: Boolean,
    selectedTab: Int,
    topClearance: Dp,
    backDragProgress: Float,
    backSwipeEdge: Int,
    skipNextSlide: Boolean,
    onConsumedSkipSlide: () -> Unit,
    onlineCategories: List<OnlineWallpaperCategory>,
    onlineSelectedIdx: Int,
    onlineItems: List<OnlineWallpaperItem>,
    onlineLoadingCats: Boolean,
    onlineLoadingItems: Boolean,
    onlineError: String?,
    onRefreshOnline: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenGlassSettings: () -> Unit,
    onOpenOnlineWallpapers: () -> Unit,
    onOpenSelectedWallpapers: () -> Unit,
    onOpenOnlineCategory: (String) -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onClearSettingsSubRoutes: () -> Unit,
    settingsPaneSection: Int,
    onSelectSettingsPaneSection: (Int) -> Unit,
    selectedWpSelectionMode: Boolean,
    selectedWpFiles: Set<String>,
    selectedWpConfirmRemove: Boolean,
    onSelectedWpSelectionModeChange: (Boolean) -> Unit,
    onSelectedWpFilesChange: (Set<String>) -> Unit,
    onSelectedWpConfirmRemoveChange: (Boolean) -> Unit,
    onRetryRoot: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val bgBackdrop = LocalAppBackdrop.current

    val navKey = when {
        checking -> -2
        !rooted -> -1
        isDualPane && showSettings -> 100
        showOnlineWallpapers -> 102
        showSelectedWallpapers -> 104
        showGlassSettings -> 103
        showTheme -> 101
        showSettings -> 100
        else -> selectedTab
    }
    val prevNavKey = when {
        isDualPane && showSettings && (showOnlineWallpapers || showSelectedWallpapers || showGlassSettings || showTheme) -> null
        navKey == 104 -> 101
        navKey == 103 -> 100
        navKey == 102 -> 101
        navKey == 101 -> 100
        navKey == 100 -> selectedTab
        navKey in 1..3 -> 0
        else -> null
    }

    LaunchedEffect(navKey, skipNextSlide) {
        if (skipNextSlide) onConsumedSkipSlide()
    }

    @Composable
    fun RenderRoute(state: Int) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state) {
                -2 -> {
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
                -1 -> {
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
                                imageVector = Icons.Rounded.Security,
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
                                onClick = onRetryRoot,
                                backdrop = bgBackdrop,
                                tint = colors.button,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                BasicText(
                                    text = s.retryRoot,
                                    style = TextStyle(contrastOn(colors.button), 14.5.sp, FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }
                104 -> SelectedWallpapersScreen(
                    topClearance = topClearance,
                    selectionMode = selectedWpSelectionMode,
                    selectedFiles = selectedWpFiles,
                    confirmRemove = selectedWpConfirmRemove,
                    onSelectionModeChange = onSelectedWpSelectionModeChange,
                    onSelectedFilesChange = onSelectedWpFilesChange,
                    onConfirmRemoveChange = onSelectedWpConfirmRemoveChange,
                )
                103 -> GlassSettingsScreen(
                    topClearance = topClearance,
                )
                102 -> OnlineWallpapersScreen(
                    categories = onlineCategories,
                    selectedCategoryIndex = onlineSelectedIdx,
                    items = onlineItems,
                    loadingCategories = onlineLoadingCats,
                    loadingItems = onlineLoadingItems,
                    error = onlineError,
                    topClearance = topClearance,
                    onRefresh = onRefreshOnline,
                )
                101 -> ThemeScreen(
                    topClearance = topClearance,
                    onOpenOnlineWallpapers = onOpenOnlineWallpapers,
                    onOpenSelectedWallpapers = onOpenSelectedWallpapers,
                )
                100 -> SettingsScreen(
                    topClearance = topClearance,
                    isDualPane = isDualPane,
                    showTheme = showTheme,
                    showGlassSettings = showGlassSettings,
                    showOnlineWallpapers = showOnlineWallpapers,
                    showSelectedWallpapers = showSelectedWallpapers,
                    onlineCategories = onlineCategories,
                    onlineSelectedIdx = onlineSelectedIdx,
                    onlineItems = onlineItems,
                    onlineLoadingCats = onlineLoadingCats,
                    onlineLoadingItems = onlineLoadingItems,
                    onlineError = onlineError,
                    onRefreshOnline = onRefreshOnline,
                    onOpenTheme = onOpenTheme,
                    onOpenGlassSettings = onOpenGlassSettings,
                    onOpenOnlineWallpapers = onOpenOnlineWallpapers,
                    onOpenSelectedWallpapers = onOpenSelectedWallpapers,
                    onOpenOnlineCategory = onOpenOnlineCategory,
                    onNavigateToTab = onNavigateToTab,
                    onClearSubRoutes = onClearSettingsSubRoutes,
                    activeSectionIndex = settingsPaneSection,
                    onSelectSection = onSelectSettingsPaneSection,
                    selectedWpSelectionMode = selectedWpSelectionMode,
                    selectedWpFiles = selectedWpFiles,
                    selectedWpConfirmRemove = selectedWpConfirmRemove,
                    onSelectedWpSelectionModeChange = onSelectedWpSelectionModeChange,
                    onSelectedWpFilesChange = onSelectedWpFilesChange,
                    onSelectedWpConfirmRemoveChange = onSelectedWpConfirmRemoveChange,
                )
                0 -> HomeScreen(topClearance = topClearance)
                1 -> DrivesScreen(topClearance = topClearance)
                2 -> HidGadgetScreen(topClearance = topClearance)
                3 -> DiagnosticsScreen(topClearance = topClearance)
            }
        }
    }

    val isPeekingBack = backDragProgress > 0.001f && prevNavKey != null
    val swipeDir = if (backSwipeEdge == 1) -1f else 1f
    val cornerDp = (28f * backDragProgress).dp

    Box(modifier = Modifier.fillMaxSize()) {
        // Real peeking previous destination underneath during Predictive Back gesture
        if (isPeekingBack && prevNavKey != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val sc = 0.93f + 0.07f * backDragProgress
                        scaleX = sc
                        scaleY = sc
                        // Slide in directionally: left-edge back moves previous page right; right-edge moves it left
                        translationX = -size.width * 0.18f * (1f - backDragProgress) * swipeDir
                        alpha = 0.72f + 0.28f * backDragProgress
                    },
            ) {
                RenderRoute(prevNavKey)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.40f * (1f - backDragProgress))),
            )
        }

        // Foreground active destination (shrinks + rounds corners + follows finger cleanly without black box)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isPeekingBack) {
                        Modifier.graphicsLayer {
                            val sc = 1f - 0.14f * backDragProgress
                            scaleX = sc
                            scaleY = sc
                            translationX = size.width * 0.26f * backDragProgress * swipeDir
                            shape = RoundedCornerShape(cornerDp)
                            clip = true
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            AnimatedContent(
                targetState = navKey,
                transitionSpec = {
                    if (skipNextSlide) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val forward = targetState > initialState
                        val backDir = if (backSwipeEdge == 1) -1 else 1
                        val enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { w ->
                            if (forward) w else -backDir * w / 3
                        } + fadeIn(tween(220))
                        val exit = slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { w ->
                            if (forward) -w / 3 else backDir * w
                        } + fadeOut(tween(180))
                        enter togetherWith exit
                    }
                },
                label = "hyperion_nav_slide",
            ) { state ->
                RenderRoute(state)
            }
        }
    }
}
