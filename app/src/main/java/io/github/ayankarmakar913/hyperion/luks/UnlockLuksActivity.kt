package io.github.ayankarmakar913.hyperion.luks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidButton
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidDialogCard
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidTextField
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets

class UnlockLuksActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val device = intent.getStringExtra(EXTRA_DEVICE).orEmpty()
        val uuid = intent.getStringExtra(EXTRA_UUID).orEmpty()
        if (device.isBlank()) {
            finish()
            return
        }

        setContent {
            HyperionTheme {
                val colors = LocalHyperionColors.current
                val scope = rememberCoroutineScope()
                val dialogBackdrop = rememberLayerBackdrop()

                var passphrase by remember { mutableStateOf("") }
                var busy by remember { mutableStateOf(false) }
                var checkingTool by remember { mutableStateOf(true) }
                var csStatus by remember { mutableStateOf<CryptsetupStatus?>(null) }
                var error by remember { mutableStateOf<String?>(null) }

                fun checkTool() {
                    scope.launch {
                        checkingTool = true
                        csStatus = LuksRepository.checkCryptsetupStatus()
                        checkingTool = false
                    }
                }

                LaunchedEffect(Unit) { checkTool() }

                fun clearAndFinish() {
                    passphrase = ""
                    finish()
                }

                val toolReady = csStatus?.usable == true

                BackHandler(enabled = !busy) { clearAndFinish() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { if (!busy) clearAndFinish() },
                        )
                        .imePadding()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Subtle translucent ambient glass sheen for lens refraction over the translucent system window
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(dialogBackdrop),
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF339DFF).copy(alpha = if (colors.isLight) 0.22f else 0.18f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.25f, size.height * 0.35f),
                                radius = size.width * 0.7f,
                            ),
                            radius = size.width * 0.7f,
                            center = Offset(size.width * 0.25f, size.height * 0.35f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF6B3FFF).copy(alpha = if (colors.isLight) 0.16f else 0.16f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.8f, size.height * 0.65f),
                                radius = size.width * 0.65f,
                            ),
                            radius = size.width * 0.65f,
                            center = Offset(size.width * 0.8f, size.height * 0.65f),
                        )
                    }

                    LiquidDialogCard(
                        title = "Unlock Encrypted Drive",
                        backdrop = dialogBackdrop,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(21.dp),
                            )
                        },
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                        actions = { dlgBackdrop ->
                            LiquidButton(
                                onClick = { clearAndFinish() },
                                backdrop = dlgBackdrop,
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            ) {
                                BasicText(
                                    text = "Cancel",
                                    style = TextStyle(colors.content, 14.sp, FontWeight.Medium),
                                )
                            }
                            LiquidButton(
                                enabled = !checkingTool && toolReady && !busy && passphrase.isNotEmpty(),
                                backdrop = dlgBackdrop,
                                tint = colors.button,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val bytes = passphrase.toByteArray(StandardCharsets.UTF_8)
                                    passphrase = ""
                                    busy = true
                                    error = null
                                    scope.launch {
                                        val result = LuksRepository.unlockAndMount(
                                            context = applicationContext,
                                            device = device,
                                            uuid = uuid,
                                            passphraseBytes = bytes,
                                        )
                                        busy = false
                                        result.onSuccess { info ->
                                            LuksNotifications.cancelUnlockPrompt(applicationContext, uuid, device)
                                            LuksNotifications.showMounted(applicationContext, info)
                                            finish()
                                        }.onFailure { exc ->
                                            error = exc.message ?: "Failed to unlock LUKS2 partition."
                                        }
                                    }
                                },
                            ) {
                                if (busy) {
                                    LiquidSpinner(size = 16.dp, strokeWidth = 2.dp, color = contrastOn(colors.button))
                                } else {
                                    BasicText(
                                        text = "Unlock & Mount",
                                        style = TextStyle(contrastOn(colors.button), 13.5.sp, FontWeight.SemiBold),
                                    )
                                }
                            }
                        },
                    ) {
                        BasicText(
                            text = "Device: $device",
                            style = TextStyle(
                                color = colors.content,
                                fontSize = 12.5.sp,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                        if (uuid.isNotBlank()) {
                            BasicText(
                                text = "UUID: $uuid",
                                style = TextStyle(
                                    color = colors.contentSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                        when {
                            checkingTool -> {
                                BasicText(
                                    text = "Checking cryptsetup availability…",
                                    style = TextStyle(color = colors.contentSecondary, fontSize = 12.5.sp),
                                )
                            }
                            !toolReady -> {
                                BasicText(
                                    text = csStatus?.detail
                                        ?: "cryptsetup is unavailable. Install it in Termux (pkg install cryptsetup).",
                                    style = TextStyle(color = colors.amber, fontSize = 12.5.sp),
                                )
                                LiquidButton(
                                    onClick = { checkTool() },
                                    backdrop = dialogBackdrop,
                                    height = 40.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    BasicText(
                                        text = "Re-check cryptsetup",
                                        style = TextStyle(colors.content, 13.5.sp, FontWeight.Medium),
                                    )
                                }
                            }
                            else -> {
                                LiquidTextField(
                                    value = passphrase,
                                    onValueChange = {
                                        passphrase = it
                                        error = null
                                    },
                                    placeholder = "LUKS2 Passphrase",
                                    enabled = !busy,
                                    isPassword = true,
                                    monospace = true,
                                )
                                if (error != null) {
                                    BasicText(
                                        text = error!!,
                                        style = TextStyle(color = colors.red, fontSize = 12.sp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_DEVICE = "device"
        const val EXTRA_UUID = "uuid"
    }
}
