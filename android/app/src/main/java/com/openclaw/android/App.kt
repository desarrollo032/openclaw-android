package com.openclaw.android

import android.app.Application
import com.openclaw.android.installer.group3.OpenClawPlugin
import com.openclaw.android.installer.group3.PlatformRegistry

class App : Application() {
    companion object {
        lateinit var context: Application
            private set
    }

    override fun onCreate() {
        super.onCreate()
        context = this

        // Registrar plataformas disponibles para el Grupo 3
        PlatformRegistry.register(OpenClawPlugin())
    }
}
