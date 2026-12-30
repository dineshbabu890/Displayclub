package com.dinesh.foldcolorlab

import android.app.Application
import com.dinesh.foldcolorlab.data.ProfileRepository
import com.dinesh.foldcolorlab.root.HardwareProbe
import com.dinesh.foldcolorlab.root.RootController
import com.dinesh.foldcolorlab.root.SamsungSettingsBackend
import com.topjohnwu.superuser.Shell

class FoldColorLabApp : Application() {

    lateinit var repository: ProfileRepository
        private set
    lateinit var rootController: RootController
        private set
    lateinit var samsungBackend: SamsungSettingsBackend
        private set
    lateinit var hardwareProbe: HardwareProbe
        private set

    override fun onCreate() {
        super.onCreate()
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_REDIRECT_STDERR)
                .setTimeout(10)
        )
        repository = ProfileRepository(this)
        rootController = RootController(this)
        samsungBackend = SamsungSettingsBackend(rootController)
        hardwareProbe = HardwareProbe(rootController)
    }
}
