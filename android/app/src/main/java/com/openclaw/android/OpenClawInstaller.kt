package com.openclaw.android

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.openclaw.android.installer.InstallationOrchestrator
import com.openclaw.android.installer.model.InstallGroup
import com.openclaw.android.proot.OpenClawProot
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "OpenClawInstaller"

/**
 * OpenClawInstaller — Fachada para la instalación simplificada a 2 grupos.
 *
 * Grupo 1: Entorno completo (Alpine + Node.js + npm + pnpm vía APK nativo)
 * Grupo 2: Plataformas opcionales (OpenClaw, etc.)
 *
 * Delega toda la lógica al [InstallationOrchestrator].
 */
object OpenClawInstaller {

    // ── State queries ──────────────────────────────────────────────────────

    /** Entorno completo (Alpine + herramientas) instalado. */
    fun isAlpineSetupComplete(context: Context): Boolean {
        val proot = OpenClawProot(context)
        return proot.isAlpineInstalled() && proot.isOpenClawInstalled()
    }

    /** Alpine instalado sin OpenClaw aún. */
    fun isAlpineInstalledOnly(context: Context): Boolean {
        val proot = OpenClawProot(context)
        return proot.isAlpineInstalled() && !proot.isOpenClawInstalled()
    }

    /** El binario proot está presente. */
    fun isProotPresent(context: Context): Boolean {
        return OpenClawProot(context).isProotPresent()
    }

    // ── Group progress ─────────────────────────────────────────────────────

    /**
     * Obtiene el progreso del Grupo 1 (entorno completo).
     */
    fun getGroup1Progress(context: Context): Map<String, String> {
        val orch = InstallationOrchestrator(context)
        val progress = orch.getGroupProgress(InstallGroup.GROUP1)
        return progress.phases.mapValues { (_, state) -> state.label }
    }

    /**
     * Obtiene el progreso del Grupo 2 (plataformas opcionales).
     */
    fun getGroup2Progress(context: Context): Map<String, String> {
        val orch = InstallationOrchestrator(context)
        val progress = orch.getGroupProgress(InstallGroup.GROUP2)
        return progress.phases.mapValues { (_, state) -> state.label }
    }

    // ── Setup orchestration ────────────────────────────────────────────────

    /**
     * Flujo del setup: Grupo 1 (entorno completo) + Grupo 2 (opcional).
     *
     * @param context Contexto de la app
     * @param channel Canal de OpenClaw (estable/beta) para [runPlatformInstall]
     * @param onProgress Callback de progreso
     * @param onComplete Se llama cuando G1 termina correctamente
     * @param onError Se llama cuando algo falla
     */
    @Suppress("UNUSED_PARAMETER")
    suspend fun runSetup(
        context: Context,
        channel: String = "estable",
        onProgress: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val orchestrator = InstallationOrchestrator(context)
        val isNetwork = isNetworkAvailable(context)
        val freeSpace = context.filesDir.freeSpace

        // ── Grupo 1: Entorno completo (Alpine + Node.js + npm + pnpm) ─────
        if (!orchestrator.isGroupComplete(InstallGroup.GROUP1)) {
            val ok = orchestrator.runGroup1(
                isNetworkAvailable = isNetwork,
                freeSpace = freeSpace,
                onProgress = onProgress,
                onError = onError
            )
            if (!ok) return@withContext
        } else {
            onProgress("PHASE:group1:skip:Entorno ya completado")
        }

        // Grupo 2 (plataformas) es OPCIONAL — el usuario lo dispara desde PlatformSelector
        onProgress("Entorno Alpine + Node.js listo. Selecciona plataformas opcionales.")
        onComplete()
    }

    /**
     * Ejecuta solo el Grupo 2 (plataformas opcionales).
     */
    suspend fun runPlatformInstall(
        context: Context,
        platformIds: Set<String> = setOf("openclaw"),
        onProgress: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        // Prerequisitos: Grupo 1 debe estar listo
        val proot = OpenClawProot(context)
        val phases = proot.getCompletedPhases()
        val baseReady = proot.isAlpineInstalled() &&
            phases.contains("sys_deps") &&
            phases.contains("nodejs") &&
            phases.contains("npm") &&
            phases.contains("pnpm")
        if (!baseReady) {
            onError("Entorno base no preparado. Ejecuta primero el setup (Grupo 1).")
            return@withContext
        }

        val orchestrator = InstallationOrchestrator(context)
        orchestrator.runGroup2(
            selectedPlatformIds = platformIds,
            onProgress = onProgress,
            onError = onError
        )
        val anyInstalled = platformIds.any { id ->
            com.openclaw.android.installer.group2.PlatformRegistry.getById(id)
                ?.isInstalled(proot) == true
        }
        if (anyInstalled) onComplete() else onError("Ninguna plataforma quedó instalada")
    }

    // ── Update ─────────────────────────────────────────────────────────────

    /** Actualizar OpenClaw dentro del proot. */
    suspend fun updateOpenClaw(
        context: Context,
        onProgress: (String) -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val proot = OpenClawProot(context)
        if (!proot.isAlpineInstalled() || !proot.isOpenClawInstalled()) {
            onError("OpenClaw no está instalado. Ejecuta setup primero.")
            return@withContext
        }
        val ok = proot.updateOpenClaw(onProgress = onProgress)
        if (ok) onDone() else onError("Update falló")
    }

    // ── Uninstall ──────────────────────────────────────────────────────────

    fun uninstall(context: Context) {
        val proot = OpenClawProot(context)
        proot.wipeAlpine()
        File(File(context.filesDir, "home"), ".openclaw").deleteRecursivelySafe()
        context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit().clear().apply()
        Log.i(TAG, "Alpine + OpenClaw eliminados correctamente")
    }

    // ── Preference helpers ─────────────────────────────────────────────────

    fun isOnboardComplete(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return prefs.getBoolean(OpenClawConstants.KEY_ONBOARD_COMPLETE, false) ||
               prefs.getBoolean(OpenClawConstants.KEY_CONFIG_RESTORED, false) ||
               File(File(context.filesDir, "home"), ".openclaw").let { File(it, "openclaw.json").exists() }
    }

    fun markOnboardComplete(context: Context) {
        context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean(OpenClawConstants.KEY_ONBOARD_COMPLETE, true)
            .apply()
    }

    fun isInstallBypassed(context: Context): Boolean {
        return context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        ).getBoolean(OpenClawConstants.KEY_INSTALL_BYPASSED, false)
    }

    fun setInstallBypassed(context: Context, bypassed: Boolean) {
        context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean(OpenClawConstants.KEY_INSTALL_BYPASSED, bypassed)
            .apply()
    }

    fun isConfigRestored(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return prefs.getBoolean(OpenClawConstants.KEY_CONFIG_RESTORED, false)
    }

    // ── Connectivity ───────────────────────────────────────────────────────

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            Log.w(TAG, "isNetworkAvailable falló", e)
            false
        }
    }
}
