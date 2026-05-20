package com.openclaw.android.installer.group1

import com.openclaw.android.OpenClawLogger
import com.openclaw.android.proot.OpenClawProot

/**
 * FrameworkInstaller — Instalador de Node.js, npm y pnpm via APK nativo de Alpine.
 *
 * Responsabilidades:
 *   - Ejecutar FrameworkInstallScript (nodejs, npm, pnpm, versions)
 *   - Verificar que Node.js, npm y pnpm respondan correctamente
 *   - Instalar Node.js y npm desde los repositorios Alpine fijados
 *
 * Asume que el Grupo 1 (BaseEnvironmentInstaller) ya ejecutó correctamente
 * y que Alpine + proot están operativos.
 *
 * Ahora forma parte del Grupo 1 (entorno completo), no del antiguo Grupo 2.
 */
class FrameworkInstaller(
    private val proot: OpenClawProot
) {

    fun isComplete(): Boolean {
        return proot.getCompletedPhases().let { phases ->
            phases.containsAll(listOf("nodejs", "npm", "pnpm", "versions"))
        }
    }

    /**
     * Ejecuta la instalación de frameworks dentro del proot.
     * Retorna true si todo salió bien.
     */
    suspend fun install(
        onProgress: (String) -> Unit,
        onError: (String) -> Boolean
    ): Boolean {
        return try {
            val template = proot.context.assets.open("install/framework-install.sh").bufferedReader().readText()
            val script = FrameworkInstallScript.generate(template = template)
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

            if (code == 0) {
                true
            } else {
                onError("$lastError [exit=$code]")
            }
        } catch (e: Exception) {
            onError("Error en frameworks: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun log(msg: String) {
        OpenClawLogger.log(OpenClawProot.TAG, msg)
    }
}
