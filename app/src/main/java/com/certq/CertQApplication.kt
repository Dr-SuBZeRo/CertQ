package com.certq

import android.app.Application
import com.certq.core.data.repository.StartupMaintenanceRunner
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CertQApplication : Application() {
    @Inject
    lateinit var startupMaintenanceRunner: StartupMaintenanceRunner

    override fun onCreate() {
        super.onCreate()
        startupMaintenanceRunner.scheduleStartupMaintenance()
    }
}
