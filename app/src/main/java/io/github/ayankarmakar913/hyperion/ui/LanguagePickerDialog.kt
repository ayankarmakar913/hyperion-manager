package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.vibrancy
import io.github.ayankarmakar913.hyperion.data.AppLanguage
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionRadioRow
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun LanguagePickerDialog(
    title: String,
    closeLabel: String,
    selectedLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val appDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()

    val sortedLanguages = remember { AppLanguage.sortedAlphabetically }
    val letterIndexMap = remember(sortedLanguages) {
        val map = linkedMapOf<Char, Int>()
        sortedLanguages.forEachIndexed { idx, lang ->
            val ch = lang.englishName.first().uppercaseChar()
            if (ch !in map) map[ch] = idx
        }
        map
    }
    val letters = remember(letterIndexMap) { letterIndexMap.keys.toList() }
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var scrubbingLetter by remember { mutableStateOf<Char?>(null) }
    var scrubY by remember { mutableFloatStateOf(0f) }
    var railHeightPx by remember { mutableIntStateOf(1) }
    val smoothScrubY by animateFloatAsState(
        targetValue = scrubY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessHigh),
        label = "lang_bubble_y",
    )
    val bubbleSizeDp = 46.dp
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }.toInt()

    val activeLetter by remember(sortedLanguages) {
        derivedStateOf {
            val firstIdx = listState.firstVisibleItemIndex.coerceIn(0, sortedLanguages.lastIndex)
            scrubbingLetter ?: sortedLanguages[firstIdx].englishName.first().uppercaseChar()
        }
    }

    LaunchedEffect(selectedLanguage) {
        val idx = sortedLanguages.indexOf(selectedLanguage)
        if (idx > 3) {
            listState.scrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    fun jumpToY(y: Float, height: Int) {
        if (letters.isEmpty() || height <= 0) return
        railHeightPx = height.coerceAtLeast(1)
        scrubY = y.coerceIn(0f, railHeightPx.toFloat())
        val idx = ((y / height.toFloat()) * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val letter = letters[idx]
        if (scrubbingLetter != letter) {
            scrubbingLetter = letter
            performLightToggleHaptic(view, true, hapticsEnabled)
        }
        val target = letterIndexMap[letter] ?: 0
        scope.launch { listState.scrollToItem(target) }
    }

    HyperionDialog(
        title = title,
        onDismissRequest = onDismiss,
        scrollable = false,
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = onDismiss,
                backdrop = dlgBackdrop,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicText(closeLabel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
            }
        },
    ) {
        // Keep A-Z index bar anchored to the physical right side even when an RTL language is active
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(end = 28.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(sortedLanguages, key = { it.code }) { lang ->
                        val label = if (lang.nativeName == lang.englishName) {
                            lang.nativeName
                        } else {
                            "${lang.nativeName}  (${lang.englishName})"
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides appDirection) {
                            HyperionRadioRow(
                                selected = selectedLanguage == lang,
                                label = label,
                                onClick = { onSelect(lang) },
                            )
                        }
                    }
                }

                // Right-side A-Z alphabetical fast-scroll index rail
                Box(
                    modifier = Modifier
                        .align(AbsoluteAlignment.CenterRight)
                        .width(24.dp)
                        .fillMaxHeight()
                        .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                        .clip(CircleShape)
                        .background(
                            if (colors.isLight) Color.Black.copy(alpha = 0.04f)
                            else Color.White.copy(alpha = 0.06f),
                        )
                        .pointerInput(letters) {
                            detectTapGestures { pos ->
                                jumpToY(pos.y, size.height)
                                scrubbingLetter = null
                            }
                        }
                        .pointerInput(letters) {
                            detectVerticalDragGestures(
                                onDragStart = { pos -> jumpToY(pos.y, size.height) },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    jumpToY(change.position.y, size.height)
                                },
                                onDragEnd = { scrubbingLetter = null },
                                onDragCancel = { scrubbingLetter = null },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        letters.forEach { letter ->
                            val isActive = letter == activeLetter
                            BasicText(
                                text = letter.toString().uppercase(Locale.US),
                                style = TextStyle(
                                    color = if (isActive) colors.accent else colors.contentSecondary.copy(alpha = 0.78f),
                                    fontSize = if (isActive) 10.5.sp else 9.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }

                // Floating letter preview bubble tracks finger Y smoothly beside the A-Z rail
                androidx.compose.animation.AnimatedVisibility(
                    visible = scrubbingLetter != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopRight)
                        .padding(end = 36.dp)
                        .offset {
                            val maxOffset = (railHeightPx - bubbleSizePx).coerceAtLeast(0)
                            val yOff = (smoothScrubY - bubbleSizePx / 2f).roundToInt().coerceIn(0, maxOffset)
                            IntOffset(0, yOff)
                        },
                ) {
                    val glassEnabled = LocalLiquidGlassEnabled.current
                    val frosted = LocalFrostedGlassEnabled.current
                    val settings = LocalAppSettings.current
                    val dlgBackdrop = LocalDialogBackdrop.current
                    val useFrostedBubble = glassEnabled || frosted
                    val bubbleFill = if (colors.isLight) Color.White.copy(alpha = 0.56f) else Color(0xFF202026).copy(alpha = 0.56f)
                    val bubbleBlurDp = settings.frostedBlurDp.coerceAtLeast(10f)
                    Box(
                        modifier = Modifier
                            .size(bubbleSizeDp)
                            .then(
                                if (useFrostedBubble) {
                                    Modifier.drawBackdrop(
                                        backdrop = dlgBackdrop,
                                        shape = { CircleShape },
                                        effects = {
                                            vibrancy()
                                            if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                                                colorControls(
                                                    brightness = settings.frostedBrightness,
                                                    saturation = settings.frostedSaturation,
                                                )
                                            }
                                            if (bubbleBlurDp > 0.1f) {
                                                blur(bubbleBlurDp.dp.toPx())
                                            }
                                        },
                                        onDrawSurface = { drawRect(bubbleFill) },
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(colors.accent, CircleShape)
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = scrubbingLetter?.toString().orEmpty(),
                            style = TextStyle(
                                color = if (useFrostedBubble) colors.content else contrastOn(colors.accent, colors.background),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}
