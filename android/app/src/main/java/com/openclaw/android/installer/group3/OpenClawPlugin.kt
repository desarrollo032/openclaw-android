package com.openclaw.android.installer.group3

import com.openclaw.android.OpenClawLogger
import com.openclaw.android.proot.OpenClawProot

/**
 * OpenClawPlugin — Implementación de [PlatformPlugin] para OpenClaw.
 *
 * Instala el paquete npm "openclaw" (o "openclaw@beta") dentro del rootfs
 * Alpine usando pnpm. Soporta dos canales: "estable" (default) y "beta".
 *
 * Se ejecuta DENTRO del proot, asumiendo que Alpine + Node.js + pnpm
 * ya están instalados (Grupos 1 y 2 completados).
 */
class OpenClawPlugin(
    private val channel: String = "estable"
) : PlatformPlugin {

    override val id: String = "openclaw"
    override val name: String = "OpenClaw Core"
    override val description: String = "Runtime local de OpenClaw para Android (proot + Alpine)"
    override val isRecommended: Boolean = true

    override suspend fun install(
        proot: OpenClawProot,
        onProgress: (String) -> Unit
    ): Boolean {
        val script = PlatformInstallScript.generate(openclawChannel = channel)
        var lastError = "Error sin diagnóstico"

        val code = proot.runInProot(
            command = listOf("/bin/sh", "-c", script),
            onOutput = { line ->
                onProgress(line)
                log(line)
                when {
                    line.startsWith("PHASE:") && line.contains(":error:") -> {
                        val parts = line.removePrefix("PHASE:").split(":", limit = 3)
                        lastError = if (parts.size == 3) "${parts[0].uppercase()}: ${parts[2]}" else line
                    }
                    line.startsWith("FALLO:") -> lastError = line
                }
            }
        )

        return if (code == 0) {
            true
        } else {
            onProgress("PHASE:openclaw:error:$lastError [exit=$code]")
            false
        }
    }

    override suspend fun uninstall(proot: OpenClawProot): Boolean {
        val code = proot.runInProot(
            command = listOf("/bin/sh", "-c", "pnpm uninstall -g openclaw 2>/dev/null; " +
                "rm -rf /usr/local/lib/node_modules/openclaw /usr/local/bin/openclaw; " +
                "echo 'uninstalled'"),
            onOutput = { log(it) }
        )
        return code == 0
    }

    override suspend fun verify(proot: OpenClawProot): Boolean {
        val versionOutput = StringBuilder()
        val code = proot.runInProot(
            command = listOf("/bin/sh", "-c", "openclaw --version 2>/dev/null || echo 'not_found'"),
            onOutput = { versionOutput.appendLine(it) }
        )
        return code == 0 && !versionOutput.toString().contains("not_found")
    }

    override fun isInstalled(proot: OpenClawProot): Boolean =
        proot.isOpenClawInstalled()

    private fun log(msg: String) {
        OpenClawLogger.log(OpenClawProot.TAG, msg)
    }
}
