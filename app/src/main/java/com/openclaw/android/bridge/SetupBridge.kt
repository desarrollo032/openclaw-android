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
 * Ahora simplificado a 2 grupos:
 *   Grupo 1: Entorno completo (Alpine + Node.js + npm + pnpm vía APK nativo)
 *   Grupo 2: Plataformas opcionales (OpenClaw, etc.)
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

        // Detectar herramientas dentro del rootfs
        val nodeInstalled = phases.contains("nodejs")
        val npmInstalled = phases.contains("npm")
        val pnpmInstalled = phases.contains("pnpm")

        // Grupo 1 completo: Alpine + Node.js + npm + pnpm (todo de APK nativos)
        val envReady = alpineInstalled &&
            phases.contains("apk_update") &&
            phases.contains("sys_deps") &&
            nodeInstalled && npmInstalled && pnpmInstalled

        val bootstrapInstalled = envReady || installBypassed

        return JSONObject().apply {
            put("bootstrapInstalled", bootstrapInstalled)
            put("platformInstalled", if (openclawInstalled) "openclaw" else "")
            put("onboardComplete", onboardComplete)
            put("envReady", envReady)
            put("alpineAvailable", prootPresent)
            put("alpineSizeBytes", 10 * 1024 * 1024L)
            put("alpineSource", if (prootPresent) "proot" else "missing")
            put("canDownloadRemotely", OpenClawInstaller.isNetworkAvailable(activity))
            put("freeSpaceMB", freeSpace / 1024 / 1024)
            put("requiredSpaceMB", 200)
            put("hasEnoughSpace", freeSpace >= 200 * 1024 * 1024L)

            // Campos granulares
            put("alpineRootfsInstalled", alpineInstalled)
            put("nodeInstalled", nodeInstalled)
            put("npmInstalled", npmInstalled)
            put("openclawInstalled", openclawInstalled)
            put("installBypassed", installBypassed)

            // Backward compat: mapear envReady a los campos antiguos
            put("alpineReady", envReady)
            put("group1Ready", envReady)
            put("group2Ready", envReady)
            put("frameworksReady", envReady)
        }.toString()
    }

    /**
     * Obtiene las claves de fases completadas desde el phase tracker.
     */
    private fun getCompletedPhaseKeys(): Set<String> {
        return OpenClawProot(activity).getCompletedPhases()
    }

    /**
     * Estado del Grupo 1: Entorno completo (Alpine + Node.js + npm + pnpm).
     */
    @JavascriptInterface
    fun getGroup1Status(): String {
        val orch = InstallationOrchestrator(activity)
        val progress = orch.getGroupProgress(InstallGroup.GROUP1)
        val completed = getCompletedPhaseKeys()

        return JSONObject().apply {
            put("groupId", "base")
            put("title", "Entorno Alpine + Node.js")
            put("description", "Alpine Linux · Node.js 24 · npm · pnpm vía APK")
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
     * Estado del Grupo 2: Plataformas opcionales.
     */
    @JavascriptInterface
    fun getGroup2Status(): String {
        val orch = InstallationOrchestrator(activity)
        val progress = orch.getGroupProgress(InstallGroup.GROUP2)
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
     * Instalar plataforma específica (Grupo 2).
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
        // No aplica con proot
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

    fun emitInstallProgress(rawLine: String) {
        val phaseRegex = Regex("^PHASE:([^:]+):([a-z]+)(?::(.*))?\$")
        val match = phaseRegex.find(rawLine)
        val now = System.currentTimeMillis()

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

        if (force || now - lastProgressEmit >= 50) {
            if (progressSkipCount > 0) {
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
