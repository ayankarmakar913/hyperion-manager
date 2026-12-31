package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.data.HidGadgetRepository
import io.github.ayankarmakar913.hyperion.data.HidStatus
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionInfoRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionPullToRefresh
import io.github.ayankarmakar913.hyperion.ui.design.HyperionResultDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.design.hyperionVerticalScrollbar
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import kotlinx.coroutines.launch

@Composable
fun HidGadgetScreen(topClearance: Dp = 84.dp) {
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val backdrop = LocalAppBackdrop.current

    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<HidStatus?>(null) }
    var dialogResult by remember { mutableStateOf<Triple<String, String, Color>?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            status = HidGadgetRepository.getStatus()
            loading = false
        }
    }

    fun applyToggle(nextKbd: Boolean, nextMouse: Boolean) {
        scope.launch {
            loading = true
            val res = HidGadgetRepository.setEnabled(nextKbd, nextMouse)
            refresh()
            if (!res.isSuccess) {
                dialogResult = Triple(s.hidErrorTitle, res.text.ifBlank { "Exit ${res.code}" }, colors.red)
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val kbdOn = status?.kbdLinked == true
    val mouseOn = status?.mouseLinked == true

    HyperionPullToRefresh(
        isRefreshing = loading,
        onRefresh = { refresh() },
        topInset = topClearance,
        modifier = Modifier.fillMaxSize(),
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hyperionVerticalScrollbar(scrollState, topPadding = topClearance + 2.dp, bottomPadding = 104.dp)
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HyperionSectionTitle(s.sectionVirtualHid)
                HyperionIconButton(onClick = { refresh() }) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = s.refresh,
                        tint = colors.content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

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
                            text = s.hidKeyboardTitle,
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = s.hidKeyboardSub,
                            style = TextStyle(
                                color = colors.contentSecondary,
                                fontSize = 12.sp,
                            ),
                        )
                    }
                    HyperionToggle(
                        checked = kbdOn,
                        onCheckedChange = { applyToggle(it, mouseOn) },
                        backdrop = backdrop,
                        accentColor = colors.toggle,
                    )
                }
                HyperionDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        BasicText(
                            text = s.hidMouseTitle,
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = s.hidMouseSub,
                            style = TextStyle(
                                color = colors.contentSecondary,
                                fontSize = 12.sp,
                            ),
                        )
                    }
                    HyperionToggle(
                        checked = mouseOn,
                        onCheckedChange = { applyToggle(kbdOn, it) },
                        backdrop = backdrop,
                        accentColor = colors.toggle,
                    )
                }
            }

            HyperionCollapsibleCard(
                title = s.statusAndDetails,
                subtitle = s.statusAndDetailsSub,
                initiallyExpanded = false,
            ) {
                val st = status
                if (st == null) {
                    BasicText(
                        text = s.loading,
                        style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp),
                    )
                } else {
                    HyperionInfoRow(
                        "configfs (/config)",
                        if (st.configfsMounted) "mounted" else "not mounted",
                        if (st.configfsMounted) colors.green else colors.red,
                    )
                    HyperionInfoRow("Available UDC", st.availableUdc.ifBlank { "(none)" })
                    HyperionInfoRow(
                        "Active gadget",
                        if (st.activeGadget.isBlank()) "(none)"
                        else "${st.activeGadget.substringAfterLast('/')} [${if (st.isStandalone) "standalone" else "Android"}]",
                    )
                    HyperionInfoRow("Bound UDC", st.boundUdc.ifBlank { "(unbound)" })
                    HyperionInfoRow(
                        "Active links",
                        if (st.functions.isEmpty()) "(none)" else st.functions.joinToString(", "),
                    )
                    HyperionInfoRow(
                        "Keyboard (hid.usb0)",
                        if (st.kbdNode.isNotBlank()) st.kbdNode else if (st.kbdLinked) s.linkedPending else s.absent,
                        if (st.kbdNode.isNotBlank()) colors.green else colors.contentSecondary,
                    )
                    HyperionInfoRow(
                        "Mouse (hid.usb1)",
                        if (st.mouseNode.isNotBlank()) st.mouseNode else if (st.mouseLinked) s.linkedPending else s.absent,
                        if (st.mouseNode.isNotBlank()) colors.green else colors.contentSecondary,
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
