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
 * Coordina los 3 grupos de instalación secuencialmente:
 *
 *   Grupo 1 → BaseEnvironmentInstaller (Proot + Alpine + dependencias)
 *   Grupo 2 → FrameworkInstaller      (Node.js + npm + pnpm)
 *   Grupo 3 → PlatformPlugin[]         (OpenClaw y otras plataformas)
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
    private var group3Progress = GroupProgress.initial(InstallGroup.GROUP3)

    // ── Status queries ─────────────────────────────────────────────────────

    fun getGroupProgress(group: InstallGroup): GroupProgress = when (group) {
        InstallGroup.GROUP1 -> group1Progress
        InstallGroup.GROUP2 -> group2Progress
        InstallGroup.GROUP3 -> group3Progress
    }

    fun getAllProgress(): Map<InstallGroup, GroupProgress> = mapOf(
        InstallGroup.GROUP1 to group1Progress,
        InstallGroup.GROUP2 to group2Progress,
        InstallGroup.GROUP3 to group3Progress
    )

    /** ¿El grupo está completo (todas las fases done/skipped)? */
    fun isGroupComplete(group: InstallGroup): Boolean =
        getGroupProgress(group).overallState == GroupProgress.GroupState.COMPLETED

    /** ¿Se puede proceder al grupo? (grupo anterior completo o grupo opcional) */
    fun canProceedTo(group: InstallGroup): Boolean = when (group) {
        InstallGroup.GROUP1 -> true
        InstallGroup.GROUP2 -> isGroupComplete(InstallGroup.GROUP1)
        InstallGroup.GROUP3 -> isGroupComplete(InstallGroup.GROUP2)
    }

    /** Salta todo un grupo (marca todas sus fases como skipped). */
    fun skipGroup(group: InstallGroup) {
        val tracker = proot.phaseTracker
        for (key in group.phaseKeys) {
            tracker.markPhaseSkipped(key)
        }
        val skippedPhases = group.phaseKeys.associateWith {
            PhaseState.Skipped("Saltado por el usuario") as PhaseState
        }
        when (group) {
            InstallGroup.GROUP1 -> group1Progress = group1Progress.withPhases(skippedPhases)
            InstallGroup.GROUP2 -> group2Progress = group2Progress.withPhases(skippedPhases)
            InstallGroup.GROUP3 -> group3Progress = group3Progress.withPhases(skippedPhases)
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
        group3Progress = updateProgress(InstallGroup.GROUP3, group3Progress)
    }

    // ── Installation runners ───────────────────────────────────────────────

    /**
     * Ejecuta el Grupo 1: Entorno base (Proot + Alpine + dependencias).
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

        // Verificar prerrequisitos
        val prerequisitesOk = group1Installer.verifyPrerequisites(
            isNetworkAvailable = isNetworkAvailable,
            freeSpace = freeSpace,
            onError = { err ->
                onError(err)
                false
            }
        )
        if (!prerequisitesOk) return@withContext false

        // Instalar
        val ok = group1Installer.install(
            onProgress = { line ->
                onProgress(line)
                updateProgressFromLine(line, InstallGroup.GROUP1, phaseUpdater)
            },
            onError = { err ->
                onError(err)
                // Marcar fase actual como error
                group1Progress.phases.entries.lastOrNull { (_, s) -> s.isRunning }
                    ?.let { (key, _) -> phaseUpdater(key, PhaseState.Error(err, recoverable = true)) }
                false
            }
        )

        if (ok) {
            refreshFromTracker()
            onProgress("PHASE:group1:ok:Entorno base completado")
        }
        ok
    }

    /**
     * Ejecuta el Grupo 2: Frameworks (Node.js + npm + pnpm).
     */
    suspend fun runGroup2(
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        group2Progress = GroupProgress.initial(InstallGroup.GROUP2)
        val phaseUpdater = { phaseKey: String, state: PhaseState ->
            group2Progress = group2Progress.withPhase(phaseKey, state)
        }

        val ok = group2Installer.install(
            onProgress = { line ->
                onProgress(line)
                updateProgressFromLine(line, InstallGroup.GROUP2, phaseUpdater)
            },
            onError = { err ->
                onError(err)
                group2Progress.phases.entries.lastOrNull { (_, s) -> s.isRunning }
                    ?.let { (key, _) -> phaseUpdater(key, PhaseState.Error(err, recoverable = true)) }
                false
            }
        )

        if (ok) {
            refreshFromTracker()
            onProgress("PHASE:group2:ok:Frameworks completados")
        }
        ok
    }

    /**
     * Ejecuta el Grupo 3: Plataformas opcionales.
     * Instala solo las plataformas seleccionadas.
     */
    suspend fun runGroup3(
        selectedPlatformIds: Set<String> = setOf("openclaw"),
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        group3Progress = GroupProgress.initial(InstallGroup.GROUP3)
        val phaseUpdater = { phaseKey: String, state: PhaseState ->
            group3Progress = group3Progress.withPhase(phaseKey, state)
        }

        val platforms = selectedPlatformIds.mapNotNull { PlatformRegistry.getById(it) }
        if (platforms.isEmpty()) {
            onProgress("PHASE:group3:skip:No hay plataformas seleccionadas")
            group3Progress = group3Progress.withPhases(
                InstallGroup.GROUP3.phaseKeys.associateWith { PhaseState.Skipped("Sin selección") as PhaseState }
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
                // Grupo 3 es opcional: la falla NO aborta el flujo, solo se reporta.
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
            // No es error fatal: marcamos como skipped/warning para no bloquear el wizard.
            phaseUpdater("verify", PhaseState.Skipped("Verificación no concluyente"))
            onProgress("PHASE:verify:skip:Verificación no concluyente — puedes continuar")
        }

        refreshFromTracker()
        if (installOk) {
            onProgress("PHASE:group3:ok:Plataformas instaladas")
        } else {
            onProgress("PHASE:group3:skip:Grupo 3 con fallos parciales — continuar es seguro")
        }
        // Siempre true: el grupo es opcional. El que decide la consecuencia es la UI.
        true
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun updateProgressFromLine(
        line: String,
        group: InstallGroup,
        phaseUpdater: (String, PhaseState) -> Unit
    ) {
        val regex = Regex("^PHASE:([^:]+):([a-z]+)(?::(.*))?$")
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
