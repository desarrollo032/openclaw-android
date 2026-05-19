package com.openclaw.android.proot

import android.util.Log as AndroidLog
import com.openclaw.android.installer.model.InstallGroup
import java.io.File

/**
 * InstallPhaseTracker — Gestión de fases de instalación completadas.
 *
 * Cada fase de instalación escribe un marker file en
 * `rootfs/root/.openclaw-install/<key>.done`. Este tracker lee y escribe
 * esos markers para soportar instalación resumible.
 *
 * Soporta tres grupos de fases:
 *   Grupo 1: arch, apk_repos, apk_update, sys_deps
 *   Grupo 2: nodejs, npm, pnpm, pnpm_env, versions
 *   Grupo 3: openclaw, verify
 */
class InstallPhaseTracker(private val rootfs: File) {

    companion object {
        const val TAG = "PhaseTracker"
        private const val MARKER_DIR_PATH = "root/.openclaw-install"

        /**
         * Fases que se pueden saltar de forma segura desde la UI sin romper
         * el resto del flujo de instalación.
         */
        val SKIPPABLE_PHASES = setOf("pnpm", "pnpm_env", "versions", "sys_deps")

        /**
         * Fases criticas que el usuario PUEDE saltar de forma manual cuando
         * todo falla, pero hacerlo implica que OpenClaw quedara incompleto y
         * habra que instalar manualmente desde el dashboard o el terminal.
         */
        val CRITICAL_SKIPPABLE_PHASES = setOf("nodejs", "npm", "openclaw", "verify")

        /** Mapa de fase → grupo para consultas rápidas. */
        private val phaseToGroup: Map<String, InstallGroup> =
            InstallGroup.entries.flatMap { group ->
                group.phaseKeys.map { key -> key to group }
            }.toMap()

        /** Obtiene el grupo al que pertenece una fase. */
        fun getGroupForPhase(phaseKey: String): InstallGroup? = phaseToGroup[phaseKey]
    }

    private val markerDir: File get() = File(rootfs, MARKER_DIR_PATH)

    /**
     * Detecta qué fases de la instalación están completadas inspeccionando
     * el rootfs y los marker files. Se usa al cargar la UI para reanudar
     * sin tener que re-ejecutar el script entero.
     */
    fun getCompletedPhases(): Set<String> {
        val phases = mutableSetOf<String>()

        if (!isRootfsPresent()) return phases

        // Leer marker files
        if (markerDir.isDirectory) {
            markerDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".done") }
                ?.forEach { phases += it.name.removeSuffix(".done") }
        }

        // Detección de fallback por presencia de binarios
        // Los symlinks (/usr/local/bin/node -> /usr/local/node/bin/node) usan
        // rutas absolutas que se rompen al acceder desde el host Android. Por
        // eso también buscamos en directorios versionados (node-v*).
        if (File(rootfs, "usr/local/bin/node").exists() ||
            File(rootfs, "usr/local/node/bin/node").exists() ||
            File(rootfs, "usr/bin/node").exists() ||
            // Buscar en directorios node-v* (ruta real, evita symlinks rotos)
            hasNodeBinary()) {
            phases += "nodejs"
        }
        if (File(rootfs, "usr/local/bin/npm").exists() ||
            File(rootfs, "usr/bin/npm").exists() ||
            File(rootfs, "usr/bin/npm.cmd").exists() ||
            // Buscar npm dentro de node-v*/lib/node_modules/
            hasNpmModule()) {
            phases += "npm"
        }
        if (File(rootfs, "usr/lib/node_modules/pnpm").exists() ||
            File(rootfs, "root/.local/share/pnpm/pnpm").exists()) {
            phases += "pnpm"
        }

        val openclawPaths = listOf(
            "usr/local/lib/node_modules/openclaw/openclaw.mjs",
            "usr/lib/node_modules/openclaw/openclaw.mjs"
        )
        if (openclawPaths.any { File(rootfs, it).exists() }) {
            phases += "openclaw"
        }

        return phases
    }

    /**
     * Obtiene las fases completadas filtradas por grupo.
     */
    fun getCompletedPhasesForGroup(group: InstallGroup): Set<String> {
        val allCompleted = getCompletedPhases()
        return allCompleted.filter { it in group.phaseKeys }.toSet()
    }

    /**
     * Marca una fase como completada manualmente (skip). Crea el marker file
     * en el rootfs para que el script de instalación la salte al reintentar.
     */
    fun markPhaseSkipped(phaseKey: String) {
        markerDir.mkdirs()
        val marker = File(markerDir, "$phaseKey.done")
        if (!marker.exists()) {
            marker.writeText("skipped_by_user\n")
            AndroidLog.i(TAG, "Phase '$phaseKey' marked as skipped by user")
        }
    }

    /**
     * Marca todas las fases de un grupo como skipped.
     */
    fun markGroupSkipped(group: InstallGroup) {
        for (key in group.phaseKeys) {
            markPhaseSkipped(key)
        }
        AndroidLog.i(TAG, "Group '${group.id}' marked as skipped")
    }

    /**
     * Verifica si una fase se puede saltar de forma segura.
     */
    fun isSkippable(phaseKey: String): Boolean = phaseKey in SKIPPABLE_PHASES

    fun isCriticalSkippable(phaseKey: String): Boolean = phaseKey in CRITICAL_SKIPPABLE_PHASES

    /**
     * Verifica si todas las fases de un grupo están completadas.
     */
    fun isGroupComplete(group: InstallGroup): Boolean {
        val completed = getCompletedPhases()
        return group.phaseKeys.all { it in completed }
    }

    /**
     * Busca el binario node en directorios versionados (node-v*) dentro de /usr/local/.
     * Los symlinks (/usr/local/node -> /usr/local/node-v22.22.2-...) se rompen al
     * acceder desde el host Android porque usan rutas absolutas. Esta función busca
     * los directorios reales con el binario.
     */
    private fun hasNodeBinary(): Boolean {
        val localDir = File(rootfs, "usr/local")
        if (!localDir.isDirectory) return false
        return localDir.listFiles()
            ?.any { file ->
                file.isDirectory &&
                file.name.startsWith("node-v") &&
                File(file, "bin/node").exists()
            } == true
    }

    /**
     * Busca npm dentro de directorios versionados (node-v*) en /usr/local/lib/node_modules/npm.
     */
    private fun hasNpmModule(): Boolean {
        val localDir = File(rootfs, "usr/local")
        if (!localDir.isDirectory) return false
        return localDir.listFiles()
            ?.any { file ->
                file.isDirectory &&
                file.name.startsWith("node-v") &&
                File(file, "lib/node_modules/npm").exists()
            } == true
    }

    private fun isRootfsPresent(): Boolean =
        File(rootfs, "bin/sh").exists() &&
        File(rootfs, "etc").exists()
}
