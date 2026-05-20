package com.openclaw.android.installer

import android.content.Context
import com.openclaw.android.OpenClawLogger
import com.openclaw.android.installer.group1.BaseEnvironmentInstaller
import com.openclaw.android.installer.group2.FrameworkInstaller
import com.openclaw.android.installer.group3.OpenClawPlugin
import com.openclaw.android.installer.group3.PlatformPlugin
import com.openclaw.android.installer.group3.PlatformRegistry
import com.openclaw.android.installer.model.GroupProgress
import com.openclaw.android.installer.model.InstallGroup
import com.openclaw.android.installer.model.PhaseState
import com.openclaw.android.proot.InstallPhaseTracker
import com.openclaw.android.proot.OpenClawProot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * InstallationOrchestrator — Orquestador central de la instalación.
 *
 * Coordina 2 grupos:
 *
 *   Grupo 1 → Entorno completo: Alpine + Node.js + npm + pnpm vía APK nativo
 *             (BaseEnvironmentInstaller + FrameworkInstaller fusionados)
 *   Grupo 2 → PlatformPlugin[] (OpenClaw y otras plataformas — opcional)
 *
 * Expone estado agregado por grupo para la UI via [getGroupProgress].
 */
class InstallationOrchestrator(
    private val context: Context
) {
    private val proot = OpenClawProot(context)

    private val group1Installer = BaseEnvironmentInstaller(proot)
    private val group2Installer = FrameworkInstaller(proot)

    private var group1Progress = GroupProgress.initial(InstallGroup.GROUP1)
    private var group2Progress = GroupProgress.initial(InstallGroup.GROUP2)

    // ── Status queries ─────────────────────────────────────────────────────

    fun getGroupProgress(group: InstallGroup): GroupProgress = when (group) {
        InstallGroup.GROUP1 -> group1Progress
        InstallGroup.GROUP2 -> group2Progress
    }

    fun getAllProgress(): Map<InstallGroup, GroupProgress> = mapOf(
        InstallGroup.GROUP1 to group1Progress,
        InstallGroup.GROUP2 to group2Progress
    )

    /** ¿El grupo está completo (todas las fases done/skipped)? */
    fun isGroupComplete(group: InstallGroup): Boolean =
        getGroupProgress(group).overallState == GroupProgress.GroupState.COMPLETED

    /** ¿Se puede proceder al grupo? (grupo anterior completo o grupo opcional) */
    fun canProceedTo(group: InstallGroup): Boolean = when (group) {
        InstallGroup.GROUP1 -> true
        InstallGroup.GROUP2 -> isGroupComplete(InstallGroup.GROUP1)
    }

    /** Salta todo un grupo (marca todas sus fases como skipped). */
    fun skipGroup(group: InstallGroup) {
        val tracker = proot.phaseTracker
        for (key in group.phaseKeys) {
            tracker.markPhaseSkipped(key)
        }
        val skippedPhases = group.phaseKeys.associateWith {
            PhaseState.Skipped("Saltado por el usuario")
        }
        when (group) {
            InstallGroup.GROUP1 -> group1Progress = group1Progress.withPhases(skippedPhases)
            InstallGroup.GROUP2 -> group2Progress = group2Progress.withPhases(skippedPhases)
        }
    }

    /** Salta todas las fases de todos los grupos. */
    fun skipAll() {
        InstallGroup.entries.forEach { skipGroup(it) }
    }

    // ── Detect completed phases from tracker ───────────────────────────────

    fun refreshFromTracker() {
        val completed = proot.getCompletedPhases()

        fun updateProgress(group: InstallGroup, progress: GroupProgress): GroupProgress {
            var p = progress
            for (key in group.phaseKeys) {
                if (key in completed && p.phases[key] !is PhaseState.Error) {
                    p = p.withPhase(key, PhaseState.Done("Completado"))
                }
            }
            return p
        }

        group1Progress = updateProgress(InstallGroup.GROUP1, group1Progress)
        group2Progress = updateProgress(InstallGroup.GROUP2, group2Progress)
    }

    // ── Installation runners ───────────────────────────────────────────────

    /**
     * Ejecuta el Grupo 1: Entorno completo (Alpine + Node.js + npm + pnpm).
     * Combina la instalación base (BaseEnvironmentInstaller) con frameworks
     * (FrameworkInstaller) ya que todo viene de APK nativos de Alpine.
     */
    suspend fun runGroup1(
        isNetworkAvailable: Boolean,
        freeSpace: Long,
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        group1Progress = GroupProgress.initial(InstallGroup.GROUP1)
        val phaseUpdater = { phaseKey: String, state: PhaseState ->
            group1Progress = group1Progress.withPhase(phaseKey, state)
        }

        // 1. Prerrequisitos (Alpine + base)
        val prerequisitesOk = group1Installer.verifyPrerequisites(
            isNetworkAvailable = isNetworkAvailable,
            freeSpace = freeSpace,
            onError = { err ->
                onError(err)
                false
            }
        )
        if (!prerequisitesOk) return@withContext false

        // 2. Instalar entorno base (Alpine + dependencias)
        val baseOk = group1Installer.install(
            onProgress = { line ->
                onProgress(line)
                updateProgressFromLine(line, InstallGroup.GROUP1, phaseUpdater)
            },
            onError = { err ->
                onError(err)
                group1Progress.phases.entries.lastOrNull { (_, s) -> s.isRunning }
                    ?.let { (key, _) -> phaseUpdater(key, PhaseState.Error(err, recoverable = true)) }
                false
            }
        )
        if (!baseOk) return@withContext false

        // 3. Instalar frameworks (Node.js + npm + pnpm via APK nativo)
        val fwOk = group2Installer.install(
            onProgress = { line ->
                onProgress(line)
                updateProgressFromLine(line, InstallGroup.GROUP1, phaseUpdater)
            },
            onError = { err ->
                onError(err)
                group1Progress.phases.entries.lastOrNull { (_, s) -> s.isRunning }
                    ?.let { (key, _) -> phaseUpdater(key, PhaseState.Error(err, recoverable = true)) }
                false
            }
        )
        if (!fwOk) return@withContext false

        refreshFromTracker()
        onProgress("PHASE:group1:ok:Entorno Alpine + Node.js completado")
        true
    }

    /**
     * Ejecuta el Grupo 2: Plataformas opcionales.
     * Instala solo las plataformas seleccionadas.
     */
    suspend fun runGroup2(
        selectedPlatformIds: Set<String> = setOf("openclaw"),
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        group2Progress = GroupProgress.initial(InstallGroup.GROUP2)
        val phaseUpdater = { phaseKey: String, state: PhaseState ->
            group2Progress = group2Progress.withPhase(phaseKey, state)
        }

        val platforms = selectedPlatformIds.mapNotNull { PlatformRegistry.getById(it) }
        if (platforms.isEmpty()) {
            onProgress("PHASE:group2:skip:No hay plataformas seleccionadas")
            group2Progress = group2Progress.withPhases(
                InstallGroup.GROUP2.phaseKeys.associateWith { PhaseState.Skipped("Sin selección") }
            )
            return@withContext true
        }

        var installOk = true
        for (plugin in platforms) {
            onProgress("PHASE:platform:start:Instalando ${plugin.name}")
            val ok = plugin.install(proot) { line ->
                onProgress(line)
                if (line.startsWith("PHASE:openclaw:")) {
                    val parts = line.removePrefix("PHASE:").split(":", limit = 3)
                    if (parts.size >= 2) {
                        val status = parts[1]
                        val msg = parts.getOrElse(2) { "" }
                        val state = PhaseState.fromStatus(status, msg)
                        phaseUpdater("openclaw", state)
                    }
                }
            }
            if (ok) {
                onProgress("PHASE:platform:ok:${plugin.name} instalado")
                phaseUpdater("openclaw", PhaseState.Done("${plugin.name} instalado"))
            } else {
                // Grupo 2 es opcional: la falla NO aborta el flujo, solo se reporta.
                onError("${plugin.name}: instalación falló (continuando — grupo opcional)")
                phaseUpdater("openclaw", PhaseState.Error("${plugin.name} falló", recoverable = true))
                installOk = false
            }
        }

        // Verify: solo informativo. Una falla NO retorna false; el grupo es opcional
        // y el usuario debe poder continuar al dashboard aunque verify no responda.
        onProgress("PHASE:verify:start:Verificación final")
        val verified = installOk && platforms.all { plugin ->
            runCatching { plugin.verify(proot) }.getOrDefault(false)
        }
        if (verified) {
            phaseUpdater("verify", PhaseState.Done("Verificación OK"))
            onProgress("PHASE:verify:ok:Todo verificado")
        } else {
            phaseUpdater("verify", PhaseState.Skipped("Verificación no concluyente"))
            onProgress("PHASE:verify:skip:Verificación no concluyente — puedes continuar")
        }

        refreshFromTracker()
        if (installOk) {
            onProgress("PHASE:group2:ok:Plataformas instaladas")
        } else {
            onProgress("PHASE:group2:skip:Grupo 2 con fallos parciales — continuar es seguro")
        }
        true
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun updateProgressFromLine(
        line: String,
        group: InstallGroup,
        phaseUpdater: (String, PhaseState) -> Unit
    ) {
        val regex = Regex("^PHASE:([^:]+):([a-z]+)(?::(.*))?\$")
        val match = regex.find(line) ?: return
        val (key, status, message) = match.destructured

        if (key in group.phaseKeys) {
            val state = PhaseState.fromStatus(status, message)
            phaseUpdater(key, state)
        }
    }

    companion object {
        const val TAG = "InstallOrchestrator"
    }
}
