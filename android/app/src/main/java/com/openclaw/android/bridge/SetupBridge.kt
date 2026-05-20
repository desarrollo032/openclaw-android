package com.openclaw.android.bridge

import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import com.openclaw.android.App
import com.openclaw.android.OpenClawConstants
import com.openclaw.android.OpenClawInstaller
import com.openclaw.android.OpenClawLogger
import com.openclaw.android.installer.InstallationOrchestrator
import com.openclaw.android.installer.ProcessSupervisor
import com.openclaw.android.installer.model.InstallGroup
import com.openclaw.android.installer.model.PhaseState
import com.openclaw.android.proot.InstallPhaseTracker
import com.openclaw.android.proot.OpenClawProot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * SetupBridge — Métodos de instalación y setup expuestos al WebView.
 *
 * Responsabilidades:
 *   - Estado de la instalación (getSetupStatus, getInstallPhases)
 *   - Estado por grupos (getGroup1Status, getGroup2Status, getGroup3Status)
 *   - Iniciar y reiniciar la instalación (startSetup, reinstallAlpine)
 *   - Saltar fases fallidas (skipPhase)
 *   - Estado de assets (getAssetStatus)
 */
class SetupBridge(
    private val activity: AppCompatActivity,
    private val scope: CoroutineScope,
    private val notifyReact: (String, String) -> Unit,
    private val logBridgeCall: (String, String?) -> Unit
) {

    @JavascriptInterface
    fun getSetupStatus(): String {
        val proot = OpenClawProot(activity)
        val alpineInstalled = proot.isAlpineInstalled()
        val openclawInstalled = proot.isOpenClawInstalled()
        val prootPresent = proot.isProotPresent()
        val onboardComplete = OpenClawInstaller.isOnboardComplete(activity)
        val freeSpace = activity.filesDir.freeSpace
        val phases = getCompletedPhaseKeys()
        val installBypassed = OpenClawInstaller.isInstallBypassed(activity)

        // Detectar Node.js y npm dentro del rootfs por fases
        val nodeInstalled = phases.contains("nodejs")
        val npmInstalled = phases.contains("npm")
        val pnpmInstalled = phases.contains("pnpm")
        val versionsOk = phases.contains("versions")

        // Grupo 1 listo: Alpine + dependencias base (apk_update + sys_deps)
        val group1Ready = alpineInstalled && phases.contains("apk_update") && phases.contains("sys_deps")
        // Grupo 2 listo: Node + npm + pnpm + versions (todo G2 done o skipped via marker)
        val group2Ready = nodeInstalled && npmInstalled && pnpmInstalled && versionsOk

        // bootstrapInstalled refleja G1+G2 (lo que el wizard "base" debe garantizar).
        // El Grupo 3 (plataformas) es opcional y NO bloquea esta bandera.
        val bootstrapInstalled = (group1Ready && group2Ready) || installBypassed

        return JSONObject().apply {
            // Legacy fields (keep backward compatibility)
            put("bootstrapInstalled", bootstrapInstalled)
            put("platformInstalled", if (openclawInstalled) "openclaw" else "")
            put("onboardComplete", onboardComplete)
            put("alpineReady", group1Ready && group2Ready)
            put("alpineAvailable", prootPresent)
            put("alpineSizeBytes", 10 * 1024 * 1024L)
            put("alpineSource", if (prootPresent) "proot" else "missing")
            put("canDownloadRemotely", OpenClawInstaller.isNetworkAvailable(activity))
            put("freeSpaceMB", freeSpace / 1024 / 1024)
            put("requiredSpaceMB", 200)
            put("hasEnoughSpace", freeSpace >= 200 * 1024 * 1024L)

            // New granular fields for InstallationCard
            put("alpineRootfsInstalled", alpineInstalled)
            put("nodeInstalled", nodeInstalled)
            put("npmInstalled", npmInstalled)
            put("openclawInstalled", openclawInstalled)
            // Banderas explícitas del nuevo flujo modular
            put("group1Ready", group1Ready)
            put("group2Ready", group2Ready)
            put("frameworksReady", group1Ready && group2Ready)
            put("installBypassed", installBypassed)
        }.toString()
    }

    /**
     * Obtiene las claves de fases completadas desde el phase tracker.
     * InstallPhaseTracker.getCompletedPhases() ya incluye detección
     * por markers y por presencia de binarios.
     */
    private fun getCompletedPhaseKeys(): Set<String> {
        return OpenClawProot(activity).getCompletedPhases()
    }

    // ── Nuevos métodos por grupo ───────────────────────────────────────────

    /**
     * Estado del Grupo 1: Entorno base.
     * Retorna el progreso de cada fase del grupo.
     */
    @JavascriptInterface
    fun getGroup1Status(): String {
        val orch = InstallationOrchestrator(activity)
        val progress = orch.getGroupProgress(InstallGroup.GROUP1)
        val completed = getCompletedPhaseKeys()

        return JSONObject().apply {
            put("groupId", "base")
            put("title", "Entorno base")
            put("description", "Proot + Alpine Linux + configuración del sistema")
            put("isOptional", false)
            put("isComplete", progress.overallState.name)
            put("percent", progress.percent)
            put("done", progress.doneCount)
            put("total", progress.totalCount)
            put("phases", JSONArray().apply {
                for (key in InstallGroup.GROUP1.phaseKeys) {
                    val state = progress.phases[key] ?: PhaseState.Pending
                    put(JSONObject().apply {
                        put("key", key)
                        put("state", state.label)
                        put("message", (state as? PhaseState.Done)?.message
                            ?: (state as? PhaseState.Error)?.message
                            ?: (state as? PhaseState.Running)?.message
                            ?: (state as? PhaseState.Skipped)?.message
                            ?: "")
                        put("completed", key in completed)
                    })
                }
            })
        }.toString()
    }

    /**
     * Estado del Grupo 2: Frameworks y librerías.
     */
    @JavascriptInterface
    fun getGroup2Status(): String {
        val orch = InstallationOrchestrator(activity)
        val progress = orch.getGroupProgress(InstallGroup.GROUP2)
        val completed = getCompletedPhaseKeys()

        return JSONObject().apply {
            put("groupId", "frameworks")
            put("title", "Frameworks y librerías")
            put("description", "Node.js + npm + pnpm")
            put("isOptional", false)
            put("isComplete", progress.overallState.name)
            put("percent", progress.percent)
            put("done", progress.doneCount)
            put("total", progress.totalCount)
            put("phases", JSONArray().apply {
                for (key in InstallGroup.GROUP2.phaseKeys) {
                    val state = progress.phases[key] ?: PhaseState.Pending
                    put(JSONObject().apply {
                        put("key", key)
                        put("state", state.label)
                        put("message", (state as? PhaseState.Done)?.message
                            ?: (state as? PhaseState.Error)?.message
                            ?: (state as? PhaseState.Running)?.message
                            ?: (state as? PhaseState.Skipped)?.message
                            ?: "")
                        put("completed", key in completed)
                    })
                }
            })
        }.toString()
    }

    /**
     * Estado del Grupo 3: Plataformas opcionales.
     */
    @JavascriptInterface
    fun getGroup3Status(): String {
        val orch = InstallationOrchestrator(activity)
        val progress = orch.getGroupProgress(InstallGroup.GROUP3)
        val completed = getCompletedPhaseKeys()

        return JSONObject().apply {
            put("groupId", "platforms")
            put("title", "Plataformas opcionales")
            put("description", "OpenClaw y otras herramientas")
            put("isOptional", true)
            put("isComplete", progress.overallState.name)
            put("percent", progress.percent)
            put("done", progress.doneCount)
            put("total", progress.totalCount)
            put("phases", JSONArray().apply {
                for (key in InstallGroup.GROUP3.phaseKeys) {
                    val state = progress.phases[key] ?: PhaseState.Pending
                    put(JSONObject().apply {
                        put("key", key)
                        put("state", state.label)
                        put("message", (state as? PhaseState.Done)?.message
                            ?: (state as? PhaseState.Error)?.message
                            ?: (state as? PhaseState.Running)?.message
                            ?: (state as? PhaseState.Skipped)?.message
                            ?: "")
                        put("completed", key in completed)
                    })
                }
            })
        }.toString()
    }

    /**
     * Estado de todos los grupos (para la UI principal).
     */
    @JavascriptInterface
    fun getAllGroupsStatus(): String {
        val orch = InstallationOrchestrator(activity)
        val allProgress = orch.getAllProgress()

        return JSONObject().apply {
            for ((group, progress) in allProgress) {
                put(group.id, JSONObject().apply {
                    put("state", progress.overallState.name)
                    put("percent", progress.percent)
                    put("done", progress.doneCount)
                    put("total", progress.totalCount)
                    put("isOptional", group.isOptional)
                })
            }
        }.toString()
    }

    /**
     * Instalar plataforma específica (Grupo 3).
     * Usado desde el dashboard cuando el usuario quiere instalar
     * plataformas adicionales.
     */
    @JavascriptInterface
    fun installPlatform(id: String) {
        logBridgeCall("installPlatform", id)
        App.applicationScope.launch(Dispatchers.IO) {
            OpenClawInstaller.runPlatformInstall(
                activity,
                platformIds = setOf(id),
                onProgress = { msg -> emitInstallProgress(msg) },
                onComplete = { notifyReact("onInstallComplete", "{\"success\":true}") },
                onError = { error -> notifyReact("onInstallError", JSONObject().apply { put("error", error) }.toString()) }
            )
        }
    }

    @JavascriptInterface
    fun startSetup(channel: String) {
        logBridgeCall("startSetup", channel)
        // El usuario pidió instalar: revertir bypass si estaba activo.
        runCatching { OpenClawInstaller.setInstallBypassed(activity, false) }
        App.applicationScope.launch(Dispatchers.IO) {
            OpenClawInstaller.runSetup(
                activity,
                channel,
                { progressMsg -> emitInstallProgress(progressMsg) },
                { notifyReact("onInstallComplete", "{\"success\":true}") },
                { error -> notifyReact("onInstallError", JSONObject().apply { put("error", error) }.toString()) }
            )
        }
    }

    @JavascriptInterface
    fun startSetup() {
        startSetup("estable")
    }

    @JavascriptInterface
    fun getInstallPhases(): String {
        val proot = OpenClawProot(activity)
        val done = mutableSetOf<String>()

        if (proot.isProotPresent()) done += "proot"
        if (proot.isAlpineInstalled()) done += "alpine"
        done += proot.getCompletedPhases()

        if (OpenClawInstaller.isOnboardComplete(activity)) done += "onboard"
        if (proot.isOpenClawInstalled() && done.contains("onboard")) done += "verify"

        return JSONObject().apply {
            put("phases", JSONArray(done.toList()))
        }.toString()
    }

    @JavascriptInterface
    fun reinstallAlpine(channel: String) {
        logBridgeCall("reinstallAlpine", channel)
        runCatching { OpenClawInstaller.setInstallBypassed(activity, false) }
        App.applicationScope.launch(Dispatchers.IO) {
            try {
                val proot = OpenClawProot(activity)
                emitInstallProgress("Eliminando Alpine anterior...")
                proot.wipeAlpine()
                Log.i("SetupBridge", "Alpine rootfs wiped — starting fresh install")
                OpenClawInstaller.runSetup(
                    activity,
                    channel,
                    { progressMsg -> emitInstallProgress(progressMsg) },
                    { notifyReact("onInstallComplete", "{\"success\":true}") },
                    { error -> notifyReact("onInstallError", JSONObject().apply { put("error", error) }.toString()) }
                )
            } catch (e: Exception) {
                Log.e("SetupBridge", "reinstallAlpine failed: ${e.message}", e)
                notifyReact("onInstallError", JSONObject().apply {
                    put("error", "Error al reinstalar Alpine: ${e.message}")
                }.toString())
            }
        }
    }

    @JavascriptInterface
    fun reinstallAlpine() {
        reinstallAlpine("estable")
    }

    @JavascriptInterface
    fun skipPhase(key: String) {
        logBridgeCall("skipPhase", key)
        if (key !in InstallPhaseTracker.SKIPPABLE_PHASES &&
            key !in InstallPhaseTracker.CRITICAL_SKIPPABLE_PHASES) {
            notifyReact("onInstallError", JSONObject().apply {
                put("error", "La fase '$key' es obligatoria y no se puede saltar")
            }.toString())
            return
        }
        val proot = OpenClawProot(activity)
        proot.markPhaseSkipped(key)
        emitInstallProgress("PHASE:$key:skip:Saltado por el usuario")
        if (key == "openclaw" || key == "onboard") {
            runCatching { OpenClawInstaller.markOnboardComplete(activity) }
        }
    }

    /**
     * Saltar la instalación completa. Marca todas las fases como skipped y
     * permite al usuario continuar al dashboard para instalar manualmente
     * desde la card de instalación o desde el terminal.
     */
    @JavascriptInterface
    fun bypassInstall() {
        logBridgeCall("bypassInstall", null)
        val proot = OpenClawProot(activity)
        val allKeys = InstallPhaseTracker.SKIPPABLE_PHASES +
            InstallPhaseTracker.CRITICAL_SKIPPABLE_PHASES
        for (key in allKeys) {
            proot.markPhaseSkipped(key)
            emitInstallProgress("PHASE:$key:skip:Saltado por el usuario")
        }
        // Persistir: en reinicio, App no debe forzar /setup otra vez.
        runCatching { OpenClawInstaller.setInstallBypassed(activity, true) }
        runCatching { OpenClawInstaller.markOnboardComplete(activity) }
        notifyReact("onInstallBypassed", JSONObject().apply {
            put("success", true)
            put("message", "Instalación omitida. Puedes instalar OpenClaw desde el dashboard o el terminal.")
        }.toString())
    }

    @JavascriptInterface
    fun getAssetStatus(): String {
        val proot = OpenClawProot(activity)
        val ready = proot.isOpenClawInstalled()
        return JSONObject().apply {
            put("bootstrap", ready)
            put("alpine", ready)
            put("platform", ready)
            put("tools", false)
        }.toString()
    }

    @JavascriptInterface
    fun pickFile(@Suppress("UNUSED_PARAMETER") callbackId: String) {
        // Migración a proot: no aplica
    }

    @JavascriptInterface
    fun installFromUri(
        @Suppress("UNUSED_PARAMETER") uri: String,
        @Suppress("UNUSED_PARAMETER") configUri: String
    ) {
        notifyReact("onInstallError", JSONObject().apply {
            put("error", "Con la migración a proot, la instalación se hace automáticamente desde Internet")
        }.toString())
    }

    // ── Throttle de progreso ───────────────────────────────────────────

    private var lastProgressEmit = 0L
    private var progressSkipCount = 0

    /**
     * Convierte una línea cruda de progreso en un evento estructurado.
     * Aplica throttling: máximo 1 evento cada 50ms para no saturar el WebView.
     * Las líneas intermedias se descartan silenciosamente (se acumula contador).
     * Los eventos PHASE con start/ok/error/skip SIEMPRE se emiten (force = true).
     */
    fun emitInstallProgress(rawLine: String) {
        val phaseRegex = Regex("^PHASE:([^:]+):([a-z]+)(?::(.*))?$")
        val match = phaseRegex.find(rawLine)
        val now = System.currentTimeMillis()

        // Determinar si este evento debe emitirse forzosamente
        val isPhaseEvent = match != null
        val phaseStatus = match?.groupValues?.getOrNull(2) ?: ""
        val force = isPhaseEvent && (phaseStatus in setOf("start", "ok", "error", "skip"))

        val json = JSONObject()
        if (isPhaseEvent) {
            val (key, status, detail) = match!!.destructured
            json.put("phase", key)
            json.put("phaseStatus", status)
            json.put("message", detail)
            json.put("logLine", rawLine)
        } else {
            json.put("phase", "")
            json.put("phaseStatus", "log")
            json.put("message", rawLine)
            json.put("logLine", rawLine)
        }

        // Throttle: emitir si es forzoso o pasaron 50ms desde el último
        if (force || now - lastProgressEmit >= 50) {
            if (progressSkipCount > 0) {
                // Enviar línea de resumen antes del evento actual
                val summaryJson = JSONObject().apply {
                    put("phase", "")
                    put("phaseStatus", "throttle")
                    put("message", "[... $progressSkipCount líneas suprimidas]")
                    put("logLine", "[... $progressSkipCount líneas suprimidas]")
                }
                notifyReact("onInstallProgress", summaryJson.toString())
                progressSkipCount = 0
            }
            lastProgressEmit = now
            notifyReact("onInstallProgress", json.toString())
        } else {
            progressSkipCount++
        }
    }
}
