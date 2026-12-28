package io.github.ayankarmakar913.hyperion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.ui.DiagnosticsScreen
import io.github.ayankarmakar913.hyperion.ui.DrivesScreen
import io.github.ayankarmakar913.hyperion.ui.HidGadgetScreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional notification permission for LUKS2 alerts */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    var checking by remember { mutableStateOf(true) }
    var rooted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    fun checkRoot() {
        scope.launch {
            checking = true
            rooted = RootShell.hasRoot()
            checking = false
        }
    }

    LaunchedEffect(Unit) { checkRoot() }

    val tabs = remember {
        listOf(
            NavTab("Drives", Icons.Filled.Storage),
            NavTab("USB HID", Icons.Filled.Usb),
            NavTab("Diagnostics", Icons.Filled.Analytics),
        )
    }

    val bgColor = MiuixTheme.colorScheme.surface
    val onSurface = MiuixTheme.colorScheme.onSurface
    val onSurfaceVariant = MiuixTheme.colorScheme.onSurfaceVariantSummary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Clean Miuix-style top header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Hyperion Manager",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurface,
                )
                Text(
                    text = "onclite • root-only companion",
                    fontSize = 12.sp,
                    color = onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    checking -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = MiuixTheme.colorScheme.primary)
                            Spacer(Modifier.height(12.dp))
                            Text("Requesting root shell…", color = onSurfaceVariant)
                        }
                    }
                    !rooted -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Filled.Security,
                                contentDescription = null,
                                tint = HyperionRed,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Root Access Required",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurface,
                            )
                            Text(
                                text = "Hyperion Manager requires root access via Magisk, KernelSU, or BakaSU to manage drives, configfs USB HID gadgets, SAF roots, and kernel diagnostics.",
                                fontSize = 14.sp,
                                color = onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(onClick = { checkRoot() }) {
                                Text("Retry Root Check")
                            }
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 86.dp),
                        ) {
                            when (selectedTab) {
                                0 -> DrivesScreen()
                                1 -> HidGadgetScreen()
                                2 -> DiagnosticsScreen()
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Pill Bottom Bar
        if (rooted) {
            LiquidGlassFloatingBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun LiquidGlassFloatingBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val pillShape = CircleShape

    // Liquid glass translucent fill (simulates light refraction + depth)
    val glassFill = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xB82A2A30),
                Color(0x9E18181C),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xDCF7F8FC),
                Color(0xC2E6EBF5),
            )
        )
    }

    // Specular rim border mimicking light bending across curved glass edges
    val rimBorder = if (isDark) {
        Brush.linearGradient(
            listOf(
                Color(0x66FFFFFF),
                Color(0x18FFFFFF),
                Color(0x4480D8FF),
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xEEFFFFFF),
                Color(0x55B8C4D9),
                Color(0x883498FF),
            )
        )
    }

    val activePillBg = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x55FFFFFF),
                Color(0x283498FF),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFFFFFFF),
                Color(0xDCE8F1FF),
            )
        )
    }

    val activeColor = if (isDark) Color(0xFFFFFFFF) else MiuixTheme.colorScheme.primary
    val inactiveColor = if (isDark) Color(0xB3EBEBF5) else Color(0xFF5C6470)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .shadow(
                elevation = if (isDark) 18.dp else 14.dp,
                shape = pillShape,
                ambientColor = if (isDark) Color.Black else Color(0x401D3557),
                spotColor = if (isDark) Color.Black else Color(0x331D3557),
            )
            .clip(pillShape)
            .background(glassFill, pillShape)
            .border(width = 1.dp, brush = rimBorder, shape = pillShape)
            .padding(5.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / tabs.size
            val density = LocalDensity.current
            val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)
            var isDragging by remember { mutableStateOf(false) }
            var dragOffsetPx by remember { mutableStateOf(0f) }
            val maxDragPx = tabWidthPx * (tabs.size - 1)

            val indicatorOffset by animateDpAsState(
                targetValue = if (isDragging) {
                    with(density) { dragOffsetPx.toDp() }
                } else {
                    tabWidth * selectedIndex
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow,
                ),
                label = "liquid_pill_offset",
            )

            var lastHovered by remember { mutableIntStateOf(selectedIndex) }
            val dragModifier = Modifier.pointerInput(tabs.size, tabWidthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        dragOffsetPx = (startOffset.x - tabWidthPx / 2f).coerceIn(0f, maxDragPx)
                        lastHovered = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                    },
                    onDragEnd = {
                        val target = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                        isDragging = false
                        onSelect(target)
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxDragPx)
                        val hovered = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                        if (hovered != lastHovered) {
                            lastHovered = hovered
                            onSelect(hovered)
                        }
                    },
                )
            }

            // Sliding refractive active pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(activePillBg, RoundedCornerShape(50))
                    .border(
                        width = 0.75.dp,
                        color = if (isDark) Color(0x44FFFFFF) else Color(0xCCFFFFFF),
                        shape = RoundedCornerShape(50),
                    ),
            )

            Row(modifier = Modifier.fillMaxSize().then(dragModifier)) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (selected) activeColor else inactiveColor,
                        label = "liquid_pill_tint",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(index) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
