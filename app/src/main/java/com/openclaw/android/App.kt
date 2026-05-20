package com.openclaw.android

import android.app.Application
import com.openclaw.android.installer.group2.OpenClawPlugin
import com.openclaw.android.installer.group2.PlatformRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    companion object {
        lateinit var context: Application
            private set
        
        val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }

    override fun onCreate() {
        super.onCreate()
        context = this

        // Registrar plataformas disponibles para el Grupo 3
        PlatformRegistry.register(OpenClawPlugin())
    }
}
