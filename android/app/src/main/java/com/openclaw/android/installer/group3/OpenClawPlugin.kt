package com.openclaw.android.installer.group3

import com.openclaw.android.OpenClawLogger
import com.openclaw.android.proot.OpenClawProot

/**
 * OpenClawPlugin — Implementación de [PlatformPlugin] para OpenClaw.
 *
 * Instala el paquete npm "openclaw" (o "openclaw@beta") dentro del rootfs
 * Alpine usando pnpm, directamente desde https://openclaw.ai (npm registry).
 *
 * La lógica es inline — no depende de plantillas .sh externas porque la
 * instalación es simple: `pnpm install -g openclaw` y el propio paquete
 * de OpenClaw maneja el resto (binarios, wrappers, setup inicial).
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
        val ocPackage = if (channel == "beta") "openclaw@beta" else "openclaw"
        val channelLabel = if (channel == "beta") "beta" else "estable"
        val script = """
set +e
export PWD=/root/.openclaw-install
cd /root/.openclaw-install 2>/dev/null || true
. /etc/profile.d/openclaw-node.sh 2>/dev/null || true
. /etc/profile.d/openclaw-pnpm.sh 2>/dev/null || true
echo "PHASE:openclaw:start:Instalando OpenClaw ($channelLabel) desde openclaw.ai"
pnpm install -g $ocPackage --config.fund=false --config.audit=false || {
    pnpm store prune >/dev/null 2>&1 || true
    echo "PHASE:openclaw:step:Reintentando con --prefer-offline"
    pnpm install -g $ocPackage --config.fund=false --config.audit=false --prefer-offline || {
        echo "PHASE:openclaw:error:Fallo al instalar OpenClaw desde openclaw.ai"
        exit 1
    }
}
echo "PHASE:openclaw:ok:OpenClaw $channelLabel instalado"
openclaw --version 2>/dev/null || echo "not_found"
""".trimIndent()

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
            command = listOf("/bin/sh", "-c", "pnpm uninstall -g openclaw 2>/dev/null; echo 'uninstalled'"),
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
