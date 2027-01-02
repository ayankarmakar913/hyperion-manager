package io.github.ayankarmakar913.hyperion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.BuildConfig
import io.github.ayankarmakar913.hyperion.data.ReleaseInfo
import io.github.ayankarmakar913.hyperion.data.UpdateRepository
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDialog
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.launch

@Composable
fun UpdateAvailableDialog(
    release: ReleaseInfo,
    onLater: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current

    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    HyperionDialog(
        title = "${s.updateAvailableTitle}: ${release.tagName}",
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = colors.accent,
            )
        },
        dismissOnBackdropClick = !downloading,
        onDismissRequest = { if (!downloading) onDismiss() },
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = { if (!downloading) onLater() },
                backdrop = dlgBackdrop,
                enabled = !downloading,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(
                    text = s.later,
                    style = TextStyle(colors.content, 14.sp, FontWeight.Medium),
                )
            }
            HyperionButton(
                onClick = {
                    if (release.apkUrl.isNullOrBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        onDismiss()
                        return@HyperionButton
                    }
                    downloading = true
                    errorText = null
                    statusText = s.updateDownloading
                    scope.launch {
                        val dlRes = UpdateRepository.downloadAndVerifyApk(
                            context = context,
                            release = release,
                            onProgress = { frac, txt ->
                                progress = if (frac >= 0f) frac else 0f
                                statusText = if (txt == "SHA-256…") s.updateVerifying else "${s.updateDownloading} ($txt)"
                            },
                        )
                        dlRes.onSuccess { file ->
                            statusText = "Installing update…"
                            val rootInstallRes = UpdateRepository.installApkWithRoot(file)
                            if (rootInstallRes.isSuccess) {
                                statusText = "Installing… app will restart shortly."
                                downloading = true
                            } else {
                                downloading = false
                                val installRes = UpdateRepository.launchApkInstaller(context, file)
                                installRes.onSuccess {
                                    statusText = s.updateInstallerOpened
                                    onDismiss()
                                }.onFailure { exc ->
                                    errorText = exc.message ?: "Failed to launch installer."
                                }
                            }
                        }.onFailure { exc ->
                            downloading = false
                            errorText = exc.message ?: "Download failed."
                        }
                    }
                },
                backdrop = dlgBackdrop,
                enabled = !downloading,
                tint = colors.button,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(
                    text = if (downloading) "Updating…" else "Update",
                    style = TextStyle(contrastOn(colors.button), 14.sp, FontWeight.SemiBold),
                )
            }
        },
    ) {
        BasicText(
            text = "v${BuildConfig.VERSION_NAME} → ${release.tagName}",
            style = TextStyle(
                color = colors.accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
            ),
        )
        BasicText(
            text = release.changelog.take(1200),
            style = TextStyle(
                color = colors.contentSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            ),
        )
        if (release.apkUrl.isNullOrBlank()) {
            BasicText(
                text = s.updateNoApkAsset,
                style = TextStyle(color = colors.amber, fontSize = 11.5.sp),
            )
        }
        if (downloading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.fieldSurface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent),
                )
            }
        }
        if (statusText.isNotBlank()) {
            BasicText(
                text = statusText,
                style = TextStyle(
                    color = colors.content,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            )
        }
        if (errorText != null) {
            BasicText(
                text = errorText!!,
                style = TextStyle(color = colors.red, fontSize = 12.sp),
            )
        }
    }
}
