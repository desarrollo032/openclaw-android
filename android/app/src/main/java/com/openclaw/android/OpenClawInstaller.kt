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
 * OpenClawInstaller — Fachada para la instalación basada en 3 grupos.
 *
 * Delega toda la lógica al [InstallationOrchestrator].
 * Mantiene los métodos públicos para compatibilidad con el bridge existente.
 *
 * Flujo completo:
 *   1. Grupo 1 — Entorno base (Proot + Alpine + dependencias)
 *   2. Grupo 2 — Frameworks (Node.js + npm + pnpm)
 *   3. Grupo 3 — Plataformas opcionales (OpenClaw, etc.)
 */
object OpenClawInstaller {

    // ── Delegated: Grupo 1 + 2 completos (Alpine + OpenClaw) ──────────────

    /** El setup completo (Alpine + OpenClaw) está instalado. */
    fun isAlpineSetupComplete(context: Context): Boolean {
        val proot = OpenClawProot(context)
        return proot.isAlpineInstalled() && proot.isOpenClawInstalled()
    }

    /** Sólo Alpine instalado (sin OpenClaw aún). */
    fun isAlpineInstalledOnly(context: Context): Boolean {
        val proot = OpenClawProot(context)
        return proot.isAlpineInstalled() && !proot.isOpenClawInstalled()
    }

    /** El binario proot está presente en nativeLibraryDir. */
    fun isProotPresent(context: Context): Boolean {
        return OpenClawProot(context).isProotPresent()
    }

    // ── Group progress ─────────────────────────────────────────────────────

    /**
     * Obtiene el progreso del Grupo 1.
     */
    fun getGroup1Progress(context: Context): Map<String, String> {
        val orch = InstallationOrchestrator(context)
        val progress = orch.getGroupProgress(InstallGroup.GROUP1)
        return progress.phases.mapValues { (_, state) -> state.label }
    }

    /**
     * Obtiene el progreso del Grupo 2.
     */
    fun getGroup2Progress(context: Context): Map<String, String> {
        val orch = InstallationOrchestrator(context)
        val progress = orch.getGroupProgress(InstallGroup.GROUP2)
        return progress.phases.mapValues { (_, state) -> state.label }
    }

    /**
     * Obtiene el progreso del Grupo 3.
     */
    fun getGroup3Progress(context: Context): Map<String, String> {
        val orch = InstallationOrchestrator(context)
        val progress = orch.getGroupProgress(InstallGroup.GROUP3)
        return progress.phases.mapValues { (_, state) -> state.label }
    }

    // ── Setup orchestration ────────────────────────────────────────────────

    /**
     * Flujo completo de instalación delegado al [InstallationOrchestrator].
     *
     * @param context Contexto de la app
     * @param channel Canal de OpenClaw ("estable" | "beta")
     * @param onProgress Callback de progreso (formato PHASE:key:status:msg)
     * @param onComplete Se llama cuando todo termina exitosamente
     * @param onError Se llama cuando algo falla
     */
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

        // ── Grupo 1: Entorno base ─────────────────────────────────────────
        if (!orchestrator.isGroupComplete(InstallGroup.GROUP1)) {
            val ok = orchestrator.runGroup1(
                isNetworkAvailable = isNetwork,
                freeSpace = freeSpace,
                onProgress = onProgress,
                onError = onError
            )
            if (!ok) return@withContext
        } else {
            onProgress("PHASE:group1:skip:Grupo 1 ya completado")
        }

        // ── Grupo 2: Frameworks ───────────────────────────────────────────
        if (!orchestrator.canProceedTo(InstallGroup.GROUP2)) {
            onError("Grupo 1 no completado — no se puede continuar")
            return@withContext
        }
        if (!orchestrator.isGroupComplete(InstallGroup.GROUP2)) {
            val ok = orchestrator.runGroup2(
                onProgress = onProgress,
                onError = onError
            )
            if (!ok) return@withContext
        } else {
            onProgress("PHASE:group2:skip:Grupo 2 ya completado")
        }

        // ── Grupo 3: Plataformas ──────────────────────────────────────────
        if (!orchestrator.canProceedTo(InstallGroup.GROUP3)) {
            onError("Grupo 2 no completado — no se puede continuar")
            return@withContext
        }
        if (!orchestrator.isGroupComplete(InstallGroup.GROUP3)) {
            val ok = orchestrator.runGroup3(
                selectedPlatformIds = setOf("openclaw"),
                onProgress = onProgress,
                onError = onError
            )
            if (!ok) return@withContext
        } else {
            onProgress("PHASE:group3:skip:Grupo 3 ya completado")
        }

        onProgress("Instalación completada ✓")
        onComplete()
    }

    /**
     * Ejecuta solo el Grupo 3 (plataformas). Usado desde el dashboard
     * cuando el usuario quiere instalar plataformas adicionales.
     */
    suspend fun runPlatformInstall(
        context: Context,
        platformIds: Set<String> = setOf("openclaw"),
        onProgress: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val orchestrator = InstallationOrchestrator(context)
        val ok = orchestrator.runGroup3(
            selectedPlatformIds = platformIds,
            onProgress = onProgress,
            onError = onError
        )
        if (ok) onComplete() else onError("Instalación de plataformas falló")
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

    /**
     * Elimina Alpine rootfs, OpenClaw home y resetea preferencias.
     */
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

    /** ¿El onboard (OpenClaw onboard) ya se completó? */
    fun isOnboardComplete(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return prefs.getBoolean(OpenClawConstants.KEY_ONBOARD_COMPLETE, false) ||
               prefs.getBoolean(OpenClawConstants.KEY_CONFIG_RESTORED, false) ||
               File(File(context.filesDir, "home"), ".openclaw").let { File(it, "openclaw.json").exists() }
    }

    /** Marcar onboard como completado. */
    fun markOnboardComplete(context: Context) {
        context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean(OpenClawConstants.KEY_ONBOARD_COMPLETE, true)
            .apply()
    }

    /** ¿Hay configuración previa restaurada? */
    fun isConfigRestored(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            OpenClawConstants.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return prefs.getBoolean(OpenClawConstants.KEY_CONFIG_RESTORED, false)
    }

    // ── Connectivity ───────────────────────────────────────────────────────

    /** ¿El dispositivo tiene conexión a Internet? */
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
