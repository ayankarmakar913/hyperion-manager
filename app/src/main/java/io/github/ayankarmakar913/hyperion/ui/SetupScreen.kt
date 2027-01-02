package io.github.ayankarmakar913.hyperion.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import io.github.ayankarmakar913.hyperion.R
import io.github.ayankarmakar913.hyperion.StatusBarScrim
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_BUTTON_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperCategory
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperItem
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperRepository
import io.github.ayankarmakar913.hyperion.data.ThemeMode
import io.github.ayankarmakar913.hyperion.data.WallpaperImportController
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import io.github.ayankarmakar913.hyperion.data.friendlyNetworkError
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionElasticColumn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionResultDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSegmentedControl
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSlider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAmoledEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalProgressiveStatusBlurEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import kotlin.math.roundToInt

private const val SETUP_STEP_COUNT = 4

@Composable
fun SetupScreen(
    statusBarTop: Dp,
    rootChecking: Boolean,
    rootChecked: Boolean,
    rooted: Boolean,
    onCheckRoot: () -> Unit,
    onComplete: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val glassEnabled = LocalLiquidGlassEnabled.current
    val frosted = LocalFrostedGlassEnabled.current
    val amoled = LocalAmoledEnabled.current
    val progressiveStatusBlur = LocalProgressiveStatusBlurEnabled.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val bgBackdrop = LocalAppBackdrop.current

    var step by remember { mutableIntStateOf(0) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var editingColorKey by remember { mutableStateOf<String?>(null) }
    var showOnlineOverlay by remember { mutableStateOf(false) }
    var showGlassOverlay by remember { mutableStateOf(false) }
    var noticeDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var importingFiles by remember { mutableStateOf(false) }
    val importState by WallpaperImportController.state.collectAsState()

    // Online wallpapers child overlay state (scoped cleanly inside SetupScreen)
    var onlineCategories by remember { mutableStateOf<List<OnlineWallpaperCategory>>(emptyList()) }
    var onlineSelectedIdx by remember { mutableIntStateOf(0) }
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
        if (isSwitch) onlineItems = emptyList()
        onlineLoadingItems = true
        onlineError = null
        onlineLoadJob?.cancel()
        onlineLoadJob = scope.launch {
            val result = OnlineWallpaperRepository.fetchWallpapers(cat)
            if (onlineLoadedCatId != cat.id) return@launch
            result
                .onSuccess { onlineItems = it }
                .onFailure { onlineError = friendlyNetworkError(it) }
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
                        loadOnlineCategory(onlineSelectedIdx.coerceIn(0, cats.lastIndex))
                    } else {
                        onlineItems = emptyList()
                    }
                }
                .onFailure { onlineError = friendlyNetworkError(it) }
            onlineLoadingCats = false
        }
    }

    LaunchedEffect(showOnlineOverlay) {
        if (showOnlineOverlay && onlineCategories.isEmpty()) {
            loadOnlineGallery()
        }
    }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        importingFiles = true
        scope.launch {
            val res = WallpaperRepository.importWallpapersWithDedup(
                context = context,
                uris = uris,
                origin = WallpaperRepository.ORIGIN_LOCAL,
                group = WallpaperRepository.DEFAULT_LOCAL_GROUP,
            )
            if (res.added.isNotEmpty()) {
                AppPreferences.addWallpapers(res.added)
                val firstNewIdx = AppPreferences.settings.value.wallpapers.indexOf(res.added.first())
                if (firstNewIdx >= 0) AppPreferences.selectWallpaper(firstNewIdx)
            } else if (res.existingMatches.isNotEmpty()) {
                val dupIdx = AppPreferences.settings.value.wallpapers.indexOf(res.existingMatches.first())
                if (dupIdx >= 0) AppPreferences.selectWallpaper(dupIdx)
                noticeDialog = "Already Added" to "Selected wallpaper was already saved and has been applied."
            }
            importingFiles = false
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri: Uri? ->
        if (treeUri == null) return@rememberLauncherForActivityResult
        WallpaperImportController.startFolderImport(context, treeUri)
    }

    val anyOverlay = showOnlineOverlay || showGlassOverlay
    BackHandler(enabled = anyOverlay || step > 0) {
        when {
            showOnlineOverlay -> showOnlineOverlay = false
            showGlassOverlay -> showGlassOverlay = false
            step > 0 -> step -= 1
        }
    }

    val stepTitles = listOf(
        s.setupStepWelcome,
        s.setupStepStyle,
        s.setupStepWallpaper,
        s.setupStepFeelRoot,
    )
    val headerClearance = statusBarTop + 76.dp
    val bottomClearance = 122.dp

    val setupBodyBackdrop = rememberLayerBackdrop()
    val chromeBackdrop = rememberCombinedBackdrop(bgBackdrop, setupBodyBackdrop)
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrollable content captured into setupBodyBackdrop so floating chrome blurs live
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(setupBodyBackdrop),
        ) {
            val overlayRoute = when {
                showOnlineOverlay -> 1
                showGlassOverlay -> 2
                else -> 0
            }
            AnimatedContent(
                targetState = overlayRoute,
                transitionSpec = {
                    val dir = if (isRtl) -1 else 1
                    val forward = targetState > initialState
                    val enter = if (forward) {
                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * it } + fadeIn(tween(200))
                    } else {
                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -dir * it / 3 } + fadeIn(tween(200))
                    }
                    val exit = if (forward) {
                        slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -dir * it / 3 } + fadeOut(tween(160))
                    } else {
                        slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * it } + fadeOut(tween(160))
                    }
                    enter togetherWith exit
                },
                label = "setup_child_overlay",
            ) { route ->
                when (route) {
                    1 -> OnlineWallpapersScreen(
                        categories = onlineCategories,
                        selectedCategoryIndex = onlineSelectedIdx,
                        items = onlineItems,
                        loadingCategories = onlineLoadingCats,
                        loadingItems = onlineLoadingItems,
                        error = onlineError,
                        topClearance = headerClearance,
                        onRefresh = { loadOnlineGallery() },
                    )
                    2 -> GlassSettingsScreen(
                        topClearance = headerClearance,
                    )
                    else -> AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            val dir = if (isRtl) -1 else 1
                            val forward = targetState > initialState
                            val enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { w ->
                                if (forward) dir * w else -dir * w / 3
                            } + fadeIn(tween(200))
                            val exit = slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { w ->
                                if (forward) -dir * w / 3 else dir * w
                            } + fadeOut(tween(160))
                            enter togetherWith exit
                        },
                        label = "setup_step_slide",
                    ) { curStep ->
                        HyperionElasticColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = headerClearance + 4.dp,
                                bottom = bottomClearance,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (curStep) {
                                0 -> SetupWelcomeStep(
                                    onOpenLanguagePicker = { showLanguageDialog = true },
                                )
                                1 -> SetupStyleStep(
                                    onEditColor = { editingColorKey = it },
                                    onOpenGlassSettings = { showGlassOverlay = true },
                                )
                                2 -> SetupWallpaperStep(
                                    importingFiles = importingFiles,
                                    importActive = importState.active,
                                    importSummary = if (importState.active) {
                                        "Adding \"${importState.folderName}\"… ${importState.processed}/${importState.discovered}"
                                    } else {
                                        null
                                    },
                                    onPickLocal = { multiPicker.launch(arrayOf("image/*")) },
                                    onPickFolder = { folderPicker.launch(null) },
                                    onOpenOnline = { showOnlineOverlay = true },
                                )
                                else -> SetupFeelAndRootStep(
                                    rootChecking = rootChecking,
                                    rootChecked = rootChecked,
                                    rooted = rooted,
                                    onCheckRoot = onCheckRoot,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live progressive status bar blur preview during setup too
        StatusBarScrim(
            statusBarTop = statusBarTop,
            color = colors.background,
            hideProgress = 0f,
            progressiveBlur = progressiveStatusBlur,
            backdrop = chromeBackdrop,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Floating top header pill (Skip button, or Back arrow when browsing Online Wallpapers)
        val topChromeMod = when {
            glassEnabled -> Modifier
                .drawBackdrop(
                    backdrop = chromeBackdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        val b = if (frosted) settings.frostedBrightness else settings.glassBrightness
                        val sat = if (frosted) settings.frostedSaturation else settings.glassSaturation
                        if (b != 0f || sat != 1f) colorControls(brightness = b, saturation = sat)
                        val blurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
                        if (blurDp > 0.1f) blur(blurDp.dp.toPx())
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
                    shadow = { Shadow(radius = 16.dp, color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f)) },
                    onDrawSurface = { drawRect(colors.chromeSurface) },
                )
            frosted -> Modifier
                .drawBackdrop(
                    backdrop = chromeBackdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                            colorControls(brightness = settings.frostedBrightness, saturation = settings.frostedSaturation)
                        }
                        if (settings.frostedBlurDp > 0.1f) blur(settings.frostedBlurDp.dp.toPx())
                    },
                    shadow = { Shadow(radius = 12.dp, color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f)) },
                    onDrawSurface = { drawRect(colors.chromeSurface) },
                )
                .border(0.75.dp, colors.cardBorder, CircleShape)
            else -> Modifier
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

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(topChromeMod)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (anyOverlay) {
                        val closeOverlay = {
                            if (showOnlineOverlay) showOnlineOverlay = false
                            else showGlassOverlay = false
                        }
                        if (glassEnabled) {
                            HyperionIconButton(
                                onClick = closeOverlay,
                                size = 34.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = s.back,
                                    tint = colors.content,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            MiuixIconButton(
                                onClick = {
                                    performClickHaptic(view, hapticsEnabled)
                                    playClickSound(view, touchSoundsEnabled)
                                    closeOverlay()
                                },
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
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    Column {
                        BasicText(
                            text = when {
                                showOnlineOverlay -> s.onlineWallpaper
                                showGlassOverlay -> s.glassSettings
                                else -> stepTitles[step]
                            },
                            maxLines = 1,
                            style = TextStyle(colors.content, 17.5.sp, FontWeight.Bold),
                        )
                        BasicText(
                            text = when {
                                showOnlineOverlay -> s.setupStepWallpaper
                                showGlassOverlay -> s.setupStepStyle
                                else -> "${step + 1} / $SETUP_STEP_COUNT"
                            },
                            maxLines = 1,
                            style = TextStyle(colors.contentSecondary, 11.sp),
                        )
                    }
                }
                if (!anyOverlay) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.fieldSurface, CircleShape)
                            .border(0.75.dp, colors.cardBorder, CircleShape)
                            .clickable {
                                performClickHaptic(view, hapticsEnabled)
                                playClickSound(view, touchSoundsEnabled)
                                onComplete()
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        BasicText(
                            text = s.setupSkip,
                            style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                        )
                    }
                }
            }
        }

        // Bottom chrome: Online Category bar in child overlay OR Step indicator dots + Back / Next / Get Started
        if (showOnlineOverlay) {
            if (onlineCategories.isNotEmpty()) {
                OnlineCategoryBottomBar(
                    categories = onlineCategories,
                    selectedIndex = onlineSelectedIdx,
                    onSelect = { loadOnlineCategory(it) },
                    enabled = true,
                    backdrop = chromeBackdrop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 520.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        } else if (!showGlassOverlay) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(SETUP_STEP_COUNT) { idx ->
                        val active = idx == step
                        val dotW by animateDpAsState(
                            targetValue = if (active) 22.dp else 7.dp,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "setup_dot_w",
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotW)
                                .clip(CircleShape)
                                .background(
                                    if (active) colors.accent else colors.contentSecondary.copy(alpha = 0.35f),
                                    CircleShape,
                                ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        HyperionButton(
                            onClick = { step -= 1 },
                            backdrop = chromeBackdrop,
                            height = 46.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            BasicText(
                                text = s.back,
                                style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                            )
                        }
                    }
                    HyperionButton(
                        onClick = {
                            if (step < SETUP_STEP_COUNT - 1) step += 1 else onComplete()
                        },
                        backdrop = chromeBackdrop,
                        tint = colors.button,
                        height = 46.dp,
                        modifier = Modifier.weight(if (step > 0) 1.4f else 1f),
                    ) {
                        BasicText(
                            text = if (step < SETUP_STEP_COUNT - 1) s.setupNext else s.setupGetStarted,
                            style = TextStyle(contrastOn(colors.button), 14.5.sp, FontWeight.SemiBold),
                        )
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            title = s.language,
            closeLabel = s.close,
            selectedLanguage = settings.language,
            onSelect = {
                AppPreferences.setLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    when (editingColorKey) {
        "toggle" -> HyperionColorPickerDialog(
            title = s.toggleColor,
            initialHex = settings.toggleColorHex,
            defaultHex = DEFAULT_TOGGLE_COLOR_HEX,
            defaultLabel = s.defaultColor,
            cancelLabel = s.cancel,
            applyLabel = s.applyHex,
            hexPlaceholder = s.hexPlaceholder,
            onDismiss = { editingColorKey = null },
            onApply = { hex ->
                AppPreferences.setToggleColorHex(hex)
                editingColorKey = null
            },
        )
        "button" -> HyperionColorPickerDialog(
            title = s.buttonColor,
            initialHex = settings.buttonColorHex,
            defaultHex = DEFAULT_BUTTON_COLOR_HEX,
            defaultLabel = s.defaultColor,
            cancelLabel = s.cancel,
            applyLabel = s.applyHex,
            hexPlaceholder = s.hexPlaceholder,
            onDismiss = { editingColorKey = null },
            onApply = { hex ->
                AppPreferences.setButtonColorHex(hex)
                editingColorKey = null
            },
        )
        "accent" -> HyperionColorPickerDialog(
            title = s.accentColor,
            initialHex = settings.accentColorHex,
            defaultHex = DEFAULT_ACCENT_COLOR_HEX,
            defaultLabel = s.defaultColor,
            cancelLabel = s.cancel,
            applyLabel = s.applyHex,
            hexPlaceholder = s.hexPlaceholder,
            onDismiss = { editingColorKey = null },
            onApply = { hex ->
                AppPreferences.setAccentColorHex(hex)
                editingColorKey = null
            },
        )
    }

    noticeDialog?.let { (title, message) ->
        HyperionResultDialog(
            title = title,
            message = message,
            accent = colors.accent,
            onDismiss = { noticeDialog = null },
        )
    }
}

@Composable
private fun SetupWelcomeStep(onOpenLanguagePicker: () -> Unit) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current

    val curLang = settings.language
    val langDisplay = if (curLang.nativeName == curLang.englishName) {
        curLang.nativeName
    } else {
        "${curLang.nativeName} (${curLang.englishName})"
    }

    HyperionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .shadow(14.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_glass_art),
                    contentDescription = s.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = s.setupWelcomeTitle,
                style = TextStyle(colors.content, 22.sp, FontWeight.Bold, textAlign = TextAlign.Center),
            )
            BasicText(
                text = s.setupWelcomeBody,
                style = TextStyle(colors.contentSecondary, 13.5.sp, lineHeight = 20.sp, textAlign = TextAlign.Center),
            )
        }
    }

    HyperionSectionTitle(s.language)
    HyperionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    performClickHaptic(view, hapticsEnabled)
                    playClickSound(view, touchSoundsEnabled)
                    onOpenLanguagePicker()
                }
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                BasicText(
                    text = langDisplay,
                    style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = s.setupLanguageHint,
                    style = TextStyle(colors.contentSecondary, 12.sp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.contentSecondary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun SetupStyleStep(
    onEditColor: (String) -> Unit,
    onOpenGlassSettings: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current

    HyperionSectionTitle(s.sectionAppearance)
    HyperionCard {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            SetupToggleRow(
                title = s.enableLiquidGlass,
                subtitle = s.enableLiquidGlassSub,
                checked = settings.liquidGlassEnabled,
                onCheckedChange = { AppPreferences.setLiquidGlassEnabled(it) },
                backdrop = backdrop,
            )
            HyperionDivider()
            SetupToggleRow(
                title = s.frostedGlass,
                subtitle = s.frostedGlassSub,
                checked = settings.frostedGlassEnabled,
                onCheckedChange = { AppPreferences.setFrostedGlassEnabled(it) },
                backdrop = backdrop,
            )
            AnimatedVisibility(
                visible = settings.liquidGlassEnabled || settings.frostedGlassEnabled,
                enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                Column {
                    HyperionDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                performClickHaptic(view, hapticsEnabled)
                                playClickSound(view, touchSoundsEnabled)
                                onOpenGlassSettings()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            BasicText(
                                text = s.glassSettings,
                                style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                            )
                            Spacer(Modifier.height(2.dp))
                            BasicText(
                                text = s.glassSettingsSub,
                                style = TextStyle(colors.contentSecondary, 12.sp),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.contentSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
            HyperionDivider()
            SetupToggleRow(
                title = s.progressiveStatusBlur,
                subtitle = s.progressiveStatusBlurSub,
                checked = settings.progressiveStatusBlurEnabled,
                onCheckedChange = { AppPreferences.setProgressiveStatusBlurEnabled(it) },
                backdrop = backdrop,
            )
            HyperionDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(
                    text = s.themeMode,
                    style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                )
                val themeModes = listOf(
                    ThemeMode.SYSTEM to s.themeSystem,
                    ThemeMode.LIGHT to s.themeLight,
                    ThemeMode.DARK to s.themeDark,
                )
                HyperionSegmentedControl(
                    options = themeModes.map { it.second },
                    selectedIndex = themeModes.indexOfFirst { it.first == settings.themeMode }.coerceAtLeast(0),
                    onSelected = { AppPreferences.setThemeMode(themeModes[it].first) },
                    accent = colors.accent,
                )
            }
            AnimatedVisibility(
                visible = settings.themeMode != ThemeMode.LIGHT,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
            ) {
                Column {
                    HyperionDivider()
                    SetupToggleRow(
                        title = s.amoledMode,
                        subtitle = s.amoledModeSub,
                        checked = settings.amoledEnabled,
                        onCheckedChange = { AppPreferences.setAmoledEnabled(it) },
                        backdrop = backdrop,
                    )
                }
            }
        }
    }

    HyperionSectionTitle(s.sectionColors)
    HyperionCard {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
            ColorPickerEntryRow(
                title = s.toggleColor,
                subtitle = "Toggles & sliders",
                colorHex = settings.toggleColorHex,
                fallbackColor = colors.toggle,
                onClick = { onEditColor("toggle") },
            )
            HyperionDivider()
            ColorPickerEntryRow(
                title = s.buttonColor,
                subtitle = "Buttons",
                colorHex = settings.buttonColorHex,
                fallbackColor = colors.button,
                onClick = { onEditColor("button") },
            )
            HyperionDivider()
            ColorPickerEntryRow(
                title = s.accentColor,
                subtitle = "Active tabs & highlights",
                colorHex = settings.accentColorHex,
                fallbackColor = colors.accent,
                onClick = { onEditColor("accent") },
            )
        }
    }
}

@Composable
private fun SetupWallpaperStep(
    importingFiles: Boolean,
    importActive: Boolean,
    importSummary: String?,
    onPickLocal: () -> Unit,
    onPickFolder: () -> Unit,
    onOpenOnline: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current

    HyperionSectionTitle(s.sectionWallpaper)
    HyperionCard {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            SetupToggleRow(
                title = s.enableWallpaper,
                subtitle = if (settings.wallpapers.isNotEmpty()) {
                    "${settings.wallpapers.size} wallpaper(s) selected"
                } else {
                    s.enableWallpaperSub
                },
                checked = settings.wallpaperEnabled,
                onCheckedChange = { AppPreferences.setWallpaperEnabled(it) },
                backdrop = backdrop,
            )
            HyperionDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!importSummary.isNullOrBlank()) {
                    BasicText(
                        text = importSummary,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HyperionButton(
                        onClick = onPickLocal,
                        backdrop = backdrop,
                        enabled = !importingFiles,
                        height = 42.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (importingFiles) {
                            HyperionSpinner(size = 16.dp, strokeWidth = 2.dp, color = colors.content)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = colors.content,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        BasicText(
                            text = s.addWallpaper,
                            maxLines = 1,
                            style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                        )
                    }
                    HyperionButton(
                        onClick = onPickFolder,
                        backdrop = backdrop,
                        enabled = !importingFiles,
                        height = 42.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (importActive) {
                            HyperionSpinner(size = 16.dp, strokeWidth = 2.dp, color = colors.content)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = colors.content,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        BasicText(
                            text = if (importActive) "Adding…" else "Local Folder",
                            maxLines = 1,
                            style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                        )
                    }
                }
                HyperionButton(
                    onClick = onOpenOnline,
                    backdrop = backdrop,
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = colors.content,
                        modifier = Modifier.size(17.dp),
                    )
                    BasicText(
                        text = s.onlineWallpaper,
                        maxLines = 1,
                        style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                    )
                }
            }

            AnimatedVisibility(
                visible = settings.wallpaperEnabled,
                enter = expandVertically(tween(240)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HyperionDivider()
                    HyperionSlider(
                        value = settings.wallpaperDim,
                        onValueChange = { AppPreferences.setWallpaperDim(it) },
                        valueRange = 0f..0.90f,
                        label = s.wallpaperDim,
                        valueLabel = "${(settings.wallpaperDim * 100f).roundToInt()}%",
                    )
                    HyperionSlider(
                        value = settings.wallpaperBlur,
                        onValueChange = { AppPreferences.setWallpaperBlur(it) },
                        valueRange = 0f..30f,
                        label = s.wallpaperBlur,
                        valueLabel = "${settings.wallpaperBlur.roundToInt()} dp",
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupFeelAndRootStep(
    rootChecking: Boolean,
    rootChecked: Boolean,
    rooted: Boolean,
    onCheckRoot: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current

    HyperionSectionTitle(s.sectionLanguageBehavior)
    HyperionCard {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            SetupToggleRow(
                title = s.hapticFeedback,
                subtitle = s.hapticFeedbackSub,
                checked = settings.hapticsEnabled,
                onCheckedChange = { AppPreferences.setHapticsEnabled(it) },
                backdrop = backdrop,
            )
            HyperionDivider()
            SetupToggleRow(
                title = s.touchSounds,
                subtitle = s.touchSoundsSub,
                checked = settings.touchSoundsEnabled,
                onCheckedChange = { AppPreferences.setTouchSoundsEnabled(it) },
                backdrop = backdrop,
            )
            HyperionDivider()
            val cfg = LocalConfiguration.current
            val predictiveToggleEnabled = cfg.smallestScreenWidthDp < 600 && cfg.screenWidthDp <= cfg.screenHeightDp
            SetupToggleRow(
                title = s.predictiveBack,
                subtitle = if (predictiveToggleEnabled) s.predictiveBackSub else "${s.predictiveBackSub} • Disabled on tablets/landscape",
                checked = settings.predictiveBackEnabled,
                enabled = predictiveToggleEnabled,
                onCheckedChange = { AppPreferences.setPredictiveBackEnabled(it) },
                backdrop = backdrop,
            )
        }
    }

    HyperionSectionTitle(s.setupRootTitle)
    HyperionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    rootChecking -> HyperionSpinner(size = 24.dp, strokeWidth = 2.4.dp, color = colors.accent)
                    rooted -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(26.dp),
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (rootChecked) colors.amber else colors.contentSecondary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = s.setupRootTitle,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = when {
                            rootChecking -> s.setupRootChecking
                            rooted -> s.setupRootGranted
                            rootChecked -> s.setupRootMissing
                            else -> s.setupRootNotChecked
                        },
                        style = TextStyle(
                            color = when {
                                rooted -> colors.green
                                rootChecked && !rootChecking -> colors.amber
                                else -> colors.contentSecondary
                            },
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                        ),
                    )
                }
            }
            HyperionButton(
                onClick = onCheckRoot,
                backdrop = backdrop,
                enabled = !rootChecking,
                tint = if (rooted) colors.green else colors.button,
                height = 42.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicText(
                    text = if (rootChecking) s.setupRootChecking else s.setupCheckRoot,
                    style = TextStyle(
                        color = contrastOn(if (rooted) colors.green else colors.button),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SetupToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    backdrop: com.kyant.backdrop.Backdrop,
    enabled: Boolean = true,
) {
    val colors = LocalHyperionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            BasicText(
                text = title,
                style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = subtitle,
                style = TextStyle(colors.contentSecondary, 12.sp),
            )
        }
        HyperionToggle(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            backdrop = backdrop,
            accentColor = colors.toggle,
        )
    }
}
