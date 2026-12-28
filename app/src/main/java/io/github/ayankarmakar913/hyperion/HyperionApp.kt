package io.github.ayankarmakar913.hyperion

import android.app.Application
import com.topjohnwu.superuser.Shell
import io.github.ayankarmakar913.hyperion.data.AppPreferences

class HyperionApp : Application() {
    init {
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER or Shell.FLAG_REDIRECT_STDERR)
                .setTimeout(30)
        )
    }

    override fun onCreate() {
        super.onCreate()
        AppPreferences.init(this)
    }
}
