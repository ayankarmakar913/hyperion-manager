package io.github.ayankarmakar913.hyperion.luks

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.ayankarmakar913.hyperion.R

object LuksNotifications {
    private const val CHANNEL_PROMPT = "hyperion_luks_prompts"
    private const val CHANNEL_MOUNTED = "hyperion_luks_mounted"

    private const val PROMPT_BASE_ID = 41000
    private const val MOUNTED_BASE_ID = 42000

    private fun idFor(base: Int, key: String): Int =
        base + (key.hashCode() and 0x0FFF)

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PROMPT,
                "Encrypted Drive Prompts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when a LUKS2 encrypted partition is detected."
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MOUNTED,
                "Mounted Encrypted Drives",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Persistent status notification with Lock & Eject action."
            }
        )
    }

    fun showUnlockPrompt(context: Context, device: String, uuid: String) {
        ensureChannels(context)
        val key = LuksRepository.stateKey(uuid, device)
        val unlockIntent = Intent(context, UnlockLuksActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(UnlockLuksActivity.EXTRA_DEVICE, device)
            putExtra(UnlockLuksActivity.EXTRA_UUID, uuid)
        }
        val pi = PendingIntent.getActivity(
            context,
            idFor(PROMPT_BASE_ID, key),
            unlockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val shortUuid = uuid.take(8).ifBlank { device.substringAfterLast('/') }
        val notif = NotificationCompat.Builder(context, CHANNEL_PROMPT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Encrypted Drive Detected")
            .setContentText("Tap to unlock LUKS2 partition ($shortUuid)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(idFor(PROMPT_BASE_ID, key), notif)
    }

    fun cancelUnlockPrompt(context: Context, uuid: String, device: String = "") {
        val key = LuksRepository.stateKey(uuid, device)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(idFor(PROMPT_BASE_ID, key))
    }

    fun showMounted(context: Context, info: LuksVolumeInfo, errorText: String? = null) {
        ensureChannels(context)
        val key = LuksRepository.stateKey(info.uuid, info.mapper)
        val lockIntent = Intent(context, LuksActionReceiver::class.java).apply {
            action = LuksActionReceiver.ACTION_LUKS_LOCK
            putExtra(UnlockLuksActivity.EXTRA_UUID, info.uuid)
            putExtra(LuksActionReceiver.EXTRA_MAPPER, info.mapper)
            putExtra(LuksActionReceiver.EXTRA_MOUNT_POINT, info.mountPoint)
            putExtra(LuksActionReceiver.EXTRA_LABEL, info.label)
        }
        val lockPi = PendingIntent.getBroadcast(
            context,
            idFor(MOUNTED_BASE_ID, key),
            lockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val body = errorText ?: "Mounted at ${info.mountPoint} (${info.fsType})"
        val notif = NotificationCompat.Builder(context, CHANNEL_MOUNTED)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Encrypted drive mounted: ${info.label}")
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, "Lock & Eject", lockPi)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(idFor(MOUNTED_BASE_ID, key), notif)
    }

    fun cancelMounted(context: Context, uuid: String, mapper: String = "") {
        val key = LuksRepository.stateKey(uuid, mapper)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(idFor(MOUNTED_BASE_ID, key))
    }
}
