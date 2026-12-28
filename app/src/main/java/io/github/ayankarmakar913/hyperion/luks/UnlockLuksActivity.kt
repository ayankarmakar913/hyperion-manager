package io.github.ayankarmakar913.hyperion.luks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionAmber
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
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
                val scope = rememberCoroutineScope()
                var passphrase by remember { mutableStateOf("") }
                var showPassword by remember { mutableStateOf(false) }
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

                AlertDialog(
                    onDismissRequest = { if (!busy) clearAndFinish() },
                    icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    title = {
                        Text(
                            text = "Unlock Encrypted Drive",
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Device: $device",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            if (uuid.isNotBlank()) {
                                Text(
                                    text = "UUID: $uuid",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            when {
                                checkingTool -> {
                                    Text(
                                        text = "Checking cryptsetup availability…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                !toolReady -> {
                                    Text(
                                        text = csStatus?.detail
                                            ?: "cryptsetup is unavailable. Install it in Termux (pkg install cryptsetup).",
                                        color = HyperionAmber,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    TextButton(onClick = { checkTool() }) {
                                        Text("Re-check cryptsetup")
                                    }
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = passphrase,
                                        onValueChange = {
                                            passphrase = it
                                            error = null
                                        },
                                        label = { Text("LUKS2 Passphrase") },
                                        singleLine = true,
                                        enabled = !busy,
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = "Toggle passphrase visibility",
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (error != null) {
                                        Text(
                                            text = error!!,
                                            color = HyperionRed,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { clearAndFinish() },
                            enabled = !busy,
                        ) {
                            Text("Cancel")
                        }
                    },
                    confirmButton = {
                        Button(
                            enabled = !checkingTool && toolReady && !busy && passphrase.isNotEmpty(),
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
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text("Unlock & Mount")
                            }
                        }
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_DEVICE = "device"
        const val EXTRA_UUID = "uuid"
    }
}
