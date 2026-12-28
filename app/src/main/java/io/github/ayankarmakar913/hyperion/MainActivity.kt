package io.github.ayankarmakar913.hyperion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.ui.DiagnosticsScreen
import io.github.ayankarmakar913.hyperion.ui.DrivesScreen
import io.github.ayankarmakar913.hyperion.ui.HidGadgetScreen
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBottomTab
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBottomTabs
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidButton
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidGlassBackground
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidGlassCard
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidOverlayController
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidOverlayHost
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalLiquidOverlay
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
import kotlinx.coroutines.launch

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
    val colors = LocalHyperionColors.current
    var checking by remember { mutableStateOf(true) }
    var rooted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val ambientBackdrop = rememberLayerBackdrop()
    val screenBackdrop = rememberLayerBackdrop()
    val overlayController = remember { LiquidOverlayController() }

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

    CompositionLocalProvider(
        LocalAppBackdrop provides ambientBackdrop,
        LocalDialogBackdrop provides screenBackdrop,
        LocalLiquidOverlay provides overlayController,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Everything inside this layer is captured for live dialog refraction
            LiquidGlassBackground(
                backdrop = ambientBackdrop,
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(screenBackdrop),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    // Floating refractive glass header pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBackdrop(
                                    backdrop = ambientBackdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        vibrancy()
                                        blur(10.dp.toPx())
                                        lens(10.dp.toPx(), 18.dp.toPx())
                                    },
                                    highlight = { Highlight.Default },
                                    shadow = {
                                        Shadow(
                                            radius = 12.dp,
                                            color = Color.Black.copy(alpha = if (colors.isLight) 0.08f else 0.28f),
                                        )
                                    },
                                    onDrawSurface = { drawRect(colors.cardSurface) },
                                )
                                .padding(horizontal = 20.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                BasicText(
                                    text = "Hyperion Manager",
                                    style = TextStyle(
                                        color = colors.content,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                BasicText(
                                    text = "onclite • root-only companion",
                                    style = TextStyle(
                                        color = colors.contentSecondary,
                                        fontSize = 11.5.sp,
                                    ),
                                )
                            }
                            if (rooted) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .drawBackdrop(
                                            backdrop = ambientBackdrop,
                                            shape = { Capsule() },
                                            effects = { vibrancy() },
                                            onDrawSurface = { drawRect(colors.green) },
                                        ),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        when {
                            checking -> {
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 32.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        LiquidSpinner(size = 28.dp, strokeWidth = 3.dp)
                                        BasicText(
                                            text = "Requesting root shell…",
                                            style = TextStyle(
                                                color = colors.contentSecondary,
                                                fontSize = 13.5.sp,
                                            ),
                                        )
                                    }
                                }
                            }
                            !rooted -> {
                                LiquidGlassCard(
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
                                            text = "Root Access Required",
                                            style = TextStyle(
                                                color = colors.content,
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                        BasicText(
                                            text = "Hyperion Manager requires root access via Magisk, KernelSU, or BakaSU to manage drives, configfs USB HID gadgets, SAF roots, and kernel diagnostics.",
                                            style = TextStyle(
                                                color = colors.contentSecondary,
                                                fontSize = 13.5.sp,
                                                textAlign = TextAlign.Center,
                                                lineHeight = 19.sp,
                                            ),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        LiquidButton(
                                            onClick = { checkRoot() },
                                            backdrop = ambientBackdrop,
                                            tint = colors.accent,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            BasicText(
                                                text = "Retry Root Check",
                                                style = TextStyle(Color.White, 14.5.sp, FontWeight.SemiBold),
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                when (selectedTab) {
                                    0 -> DrivesScreen()
                                    1 -> HidGadgetScreen()
                                    2 -> DiagnosticsScreen()
                                }
                            }
                        }
                    }
                }

                // Authentic AndroidLiquidGlass floating draggable bottom tabs pill
                if (rooted) {
                    LiquidBottomTabs(
                        selectedTabIndex = { selectedTab },
                        onTabSelected = { selectedTab = it },
                        backdrop = ambientBackdrop,
                        tabsCount = tabs.size,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = index == selectedTab
                            val tint by animateColorAsState(
                                targetValue = if (selected) colors.accent else colors.contentSecondary,
                                label = "glass_tab_tint",
                            )
                            LiquidBottomTab(onClick = { selectedTab = index }) {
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
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Same-window refractive modal overlay layer rendered above the captured screen
            LiquidOverlayHost(controller = overlayController)
        }
    }
}
