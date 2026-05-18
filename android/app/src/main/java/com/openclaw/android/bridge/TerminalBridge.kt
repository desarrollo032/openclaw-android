package com.openclaw.android.bridge

import android.content.Intent
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import com.openclaw.android.OpenClawDashboardActivity
import com.openclaw.android.OpenClawTerminalActivity
import com.openclaw.android.OpenClawTerminalManager
import com.openclaw.android.installer.ProcessSupervisor
import com.openclaw.android.proot.OpenClawProot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * TerminalBridge — Métodos de terminal expuestos al WebView.
 *
 * Responsabilidades:
 *   - Abrir/mostrar terminal nativo
 *   - Hasta 4 sesiones simultáneas (create, switch, close, write por ID)
 *   - Ejecutar comandos sincrónicos y asíncronos
 *   - Logs con throttling via ProcessSupervisor
 */
class TerminalBridge(
    private val activity: AppCompatActivity,
    private val webView: WebView,
    private val scope: CoroutineScope,
    private val logBridgeCall: (String, String?) -> Unit
) {
    // Mantenemos un manager interno para operaciones bridge que no pasan
    // por la Activity de terminal (e.g. sesiones headless para comandos)
    private val headlessManager by lazy { OpenClawTerminalManager(activity) }

    @JavascriptInterface
    fun openTerminal() {
        activity.runOnUiThread {
            activity.startActivity(Intent(activity, OpenClawTerminalActivity::class.java))
        }
    }

    @JavascriptInterface
    fun showTerminal() = openTerminal()

    @JavascriptInterface
    fun showWebView() {
        activity.runOnUiThread {
            val intent = Intent(activity, OpenClawDashboardActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            activity.startActivity(intent)
        }
    }

    // ── Multi-sesión ────────────────────────────────────────────────────

    @JavascriptInterface
    fun createSession(): String {
        // Nota: la sesión real se crea en OpenClawTerminalActivity.
        // Este método expone el estado al frontend.
        return JSONObject().apply {
            put("id", "native")
            put("maxSessions", OpenClawTerminalManager.MAX_SESSIONS)
            put("activeSessions", 1)
        }.toString()
    }

    @JavascriptInterface
    fun getTerminalSessions(): String {
        // Retorna la lista de sesiones activas desde el Activity si está visible
        return try {
            val sessions = getAllSessionInfo()
            JSONArray(sessions.map { info ->
                JSONObject().apply {
                    put("id", info["id"] as? String ?: "")
                    put("label", info["label"] as? String ?: "")
                    put("createdAt", info["createdAt"] as? Long ?: 0L)
                    put("isRunning", info["isRunning"] as? Boolean ?: false)
                    put("isActive", (info["id"] as? String) == getActiveSessionId())
                }
            }).toString()
        } catch (e: Exception) {
            JSONArray().toString()
        }
    }

    @JavascriptInterface
    fun switchSession(id: String) {
        logBridgeCall("switchSession", id)
        // Intentar switchear en el Activity si está abierto
        switchSessionInternal(id)
    }

    @JavascriptInterface
    fun closeSession(id: String) {
        logBridgeCall("closeSession", id)
        closeSessionInternal(id)
    }

    @JavascriptInterface
    fun writeToTerminal(id: String?, data: String) {
        if (data.isNotBlank()) {
            if (id != null && id != "native" && id.isNotEmpty()) {
                writeToSession(id, data)
            } else {
                launchInteractiveCommand(data)
            }
        }
    }

    // ── Comandos ─────────────────────────────────────────────────────────

    @JavascriptInterface
    fun launchInteractiveCommand(command: String) {
        logBridgeCall("launchInteractiveCommand", command)
        ProcessSupervisor.throttledLog(TAG, "Command: $command")
        activity.runOnUiThread {
            OpenClawTerminalActivity.launchWithCommand(activity, command)
        }
    }

    @JavascriptInterface
    fun runCommand(command: String): String {
        logBridgeCall("runCommand", command)
        return try {
            val proot = OpenClawProot(activity)
            val pb = proot.buildProotProcess(listOf("/bin/sh", "-c", command))
            pb.directory(activity.filesDir)

            val process = pb.start()
            val output = process.inputStream.bufferedReader().readText()
            process.waitFor()

            JSONObject().apply {
                put("stdout", output)
                put("exitCode", process.exitValue())
            }.toString()
        } catch (e: Exception) {
            JSONObject().apply {
                put("stderr", e.message)
                put("exitCode", 1)
            }.toString()
        }
    }

    @JavascriptInterface
    fun runOpenClawCommand(cmd: String): String = runCommand(cmd)

    @JavascriptInterface
    fun runCommandAsync(callbackId: String, command: String) {
        logBridgeCall("runCommandAsync", "$command → cb:$callbackId")
        scope.launch(Dispatchers.IO) {
            // Usar ProcessSupervisor para ejecución con timeout
            val proot = OpenClawProot(activity)
            val pb = proot.buildProotProcess(listOf("/bin/sh", "-c", command))

            val result = ProcessSupervisor.execute(
                id = "async-$callbackId",
                pb = pb,
                timeoutMs = ProcessSupervisor.QUICK_TIMEOUT_MS,
                description = "Async command: $command"
            )

            val jsonResult = JSONObject().apply {
                put("exitCode", result.exitCode)
                put("stdout", result.output.joinToString("\n"))
                put("error", result.error ?: "")
                put("timedOut", result.timedOut)
            }

            activity.runOnUiThread {
                webView.evaluateJavascript(
                    "window.dispatchEvent(new CustomEvent('native:command_result_$callbackId', { detail: ${jsonResult} }));",
                    null
                )
            }
        }
    }

    // ── Helpers internos ─────────────────────────────────────────────────

    private fun getAllSessionInfo(): List<Map<String, Any?>> {
        // Obtener sesiones del Activity de terminal si está activo
        return OpenClawTerminalActivity.getSessionList()
    }

    private fun getActiveSessionId(): String? {
        return OpenClawTerminalActivity.getActiveSessionId()
    }

    private fun switchSessionInternal(id: String): Boolean {
        return OpenClawTerminalActivity.switchActiveSession(id)
    }

    private fun closeSessionInternal(id: String): Boolean {
        return OpenClawTerminalActivity.closeTerminalSession(id)
    }

    private fun writeToSession(id: String, data: String): Boolean {
        return OpenClawTerminalActivity.writeToSession(id, data)
    }

    private data class SessionInfo(
        val id: String,
        val label: String,
        val createdAt: Long,
        val isRunning: Boolean
    )

    companion object {
        private const val TAG = "TerminalBridge"
    }
}
