package io.github.ayankarmakar913.hyperion.luks

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LuksActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_LUKS_DETECTED -> {
                val dev = intent.getStringExtra(UnlockLuksActivity.EXTRA_DEVICE).orEmpty()
                val uuid = intent.getStringExtra(UnlockLuksActivity.EXTRA_UUID).orEmpty()
                if (dev.isNotBlank()) {
                    LuksNotifications.showUnlockPrompt(context, dev, uuid)
                }
            }

            ACTION_LUKS_CLEANED -> {
                val uuid = intent.getStringExtra(UnlockLuksActivity.EXTRA_UUID).orEmpty()
                val mapper = intent.getStringExtra(EXTRA_MAPPER).orEmpty()
                LuksNotifications.cancelUnlockPrompt(context, uuid, mapper)
                LuksNotifications.cancelMounted(context, uuid, mapper)
            }

            ACTION_LUKS_LOCK -> {
                val uuid = intent.getStringExtra(UnlockLuksActivity.EXTRA_UUID).orEmpty()
                val mapper = intent.getStringExtra(EXTRA_MAPPER).orEmpty()
                val mnt = intent.getStringExtra(EXTRA_MOUNT_POINT).orEmpty()
                val label = intent.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { mapper }
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val res = LuksRepository.lockAndEject(context, uuid, mapper, mnt)
                        if (res.isSuccess) {
                            LuksNotifications.cancelMounted(context, uuid, mapper)
                            LuksNotifications.cancelUnlockPrompt(context, uuid, mapper)
                        } else {
                            // Keep notification alive with the error so user can close open files and retry.
                            val info = LuksVolumeInfo(
                                device = "",
                                uuid = uuid,
                                mapper = mapper,
                                mountPoint = mnt,
                                linkPath = "",
                                label = label,
                                fsType = "luks2",
                            )
                            LuksNotifications.showMounted(
                                context,
                                info,
                                errorText = "Busy / lock failed: ${res.text.ifBlank { "exit ${res.code}" }}",
                            )
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_LUKS_DETECTED = "io.github.ayankarmakar913.hyperion.ACTION_LUKS_DETECTED"
        const val ACTION_LUKS_LOCK = "io.github.ayankarmakar913.hyperion.ACTION_LUKS_LOCK"
        const val ACTION_LUKS_CLEANED = "io.github.ayankarmakar913.hyperion.ACTION_LUKS_CLEANED"
        const val EXTRA_MAPPER = "mapper"
        const val EXTRA_MOUNT_POINT = "mount_point"
        const val EXTRA_LABEL = "label"
    }
}
