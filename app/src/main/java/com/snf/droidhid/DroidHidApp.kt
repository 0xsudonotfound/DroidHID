package com.snf.droidhid

import android.app.Application
import com.snf.droidhid.util.HapticHelper
import com.topjohnwu.superuser.Shell

class DroidHidApp : Application() {

    override fun onCreate() {
        super.onCreate()

        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_REDIRECT_STDERR)
                .setTimeout(10)
        )

        HapticHelper.init(this)
    }
}
