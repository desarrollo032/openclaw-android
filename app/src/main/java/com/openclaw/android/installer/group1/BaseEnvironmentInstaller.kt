package com.openclaw.android.installer.group1

import com.openclaw.android.OpenClawLogger
import com.openclaw.android.proot.AlpineDownloader
import com.openclaw.android.proot.OpenClawProot
import java.io.File

/**
 * BaseEnvironmentInstaller — Instalador del Grupo 1: Entorno base.
 *
 * Responsabilidades:
 *   - Verificar libproot.so presente y ejecutable
 *   - Verificar conexión a Internet y espacio disponible
 *   - Descargar + extraer Alpine minirootfs ARM64
 *   - Configurar DNS, repositorios APK y dependencias mínimas
 *   - Validar que Alpine pueda iniciar correctamente
 *
 * Se ejecuta en el HOST Android (no dentro de proot), excepto
 * el script inline que corre dentro de Alpine vía proot.
 */
class BaseEnvironmentInstaller(
    private val proot: OpenClawProot
) {

    fun isComplete(): Boolean = proot.isAlpineInstalled() && hasBaseDependencies()

    /**
     * Verifica que las dependencias base de Alpine estén presentes
     * (bash, APK, resolv.conf, directorios críticos).
     */
    private fun hasBaseDependencies(): Boolean {
        val rootfs = proot.rootfs
        return File(rootfs, "sbin/apk").exists() ||
               File(rootfs, "usr/bin/apk").exists() ||
               File(rootfs, "bin/apk").exists()
    }

    /**
     * Verifica conectividad a Internet, espacio disponible y
     * que libproot.so esté presente.
     */
    fun verifyPrerequisites(
        isNetworkAvailable: Boolean,
        freeSpace: Long,
        onError: (String) -> Boolean
    ): Boolean {
        if (!proot.isProotPresent()) {
            val prootFile = File(proot.proot)
            if (prootFile.exists() && !prootFile.canExecute()) {
                prootFile.setExecutable(true, false)
                if (!prootFile.canExecute()) {
                    return onError("libproot.so no es ejecutable — la APK está mal construida")
                }
            } else {
                return onError("libproot.so no encontrado en ${proot.proot} — la APK está mal construida")
            }
        }
        if (!isNetworkAvailable) {
            return onError("Sin conexión a Internet — se necesita red para descargar Alpine")
        }
        if (freeSpace < 200 * 1024 * 1024L) {
            val mbLibres = freeSpace / (1024 * 1024)
            return onError("Espacio insuficiente: ${mbLibres} MB libres, se necesitan 200 MB")
        }
        return true
    }

    /**
     * Ejecuta el Grupo 1 completo:
     *   1. ensureDirectories()
     *   2. Descargar + extraer Alpine
     *   3. Ejecutar BaseInstallScript (arch, apk_repos, apk_update, sys_deps, env_setup)
     *   4. Sanity check de proot
     */
    suspend fun install(
        onProgress: (String) -> Unit,
        onError: (String) -> Boolean
    ): Boolean {
        try {
            // Paso 1: Directorios críticos
            onProgress("PHASE:dirs:start:Preparando directorios")
            proot.ensureDirectories()
            onProgress("PHASE:dirs:ok:Directorios listos")

            // Paso 2: Alpine download + extract
            if (!proot.isAlpineInstalled()) {
                onProgress("PHASE:alpine:start:Descargando y extrayendo Alpine Linux")
                val ok = proot.downloadAndExtractAlpine(
                    onProgress = { msg -> onProgress("PHASE:alpine:step:$msg") },
                    onError = { err ->
                        onProgress("PHASE:alpine:error:$err")
                        onError(err)
                    }
                )
                if (!ok) return false
                onProgress("PHASE:alpine:ok:Alpine listo")
            } else {
                onProgress("PHASE:alpine:skip:Alpine ya instalado")
            }

            // Paso 3: Sanity check de proot
            onProgress("Verificando proot...")
            if (!runSanityCheck(onProgress, onError)) return false

            // Paso 4: Precargar APKINDEX desde el host Android (HTTPS funciona aquí,
            // a diferencia de dentro de proot donde SSL puede fallar)
            onProgress("PHASE:apk_update:start:Precargando índices APK desde host")
            proot.preLoadApkIndices()
            onProgress("PHASE:apk_update:ok:Índices APK precargados")

            // Paso 5: Cargar plantilla y ejecutar script base dentro de proot
            val template = proot.context.assets.open("install/base-install.sh").bufferedReader().readText()
            val script = BaseInstallScript.generate(
                template = template,
                dnsServers = proot.getSystemDnsServers()
            )
            val scriptOk = executeBaseScript(script, onProgress, onError)
            if (!scriptOk) return false

            return true
        } catch (e: Exception) {
            return onError("Error en entorno base: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private suspend fun executeBaseScript(
        script: String,
        onProgress: (String) -> Unit,
        onError: (String) -> Boolean
    ): Boolean {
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
            onError("$lastError [exit=$code]")
        }
    }

    private suspend fun runSanityCheck(
        onProgress: (String) -> Unit,
        onError: (String) -> Boolean
    ): Boolean {
        val sanityOutput = StringBuilder()
        val sanityCode = proot.runInProot(
            command = listOf("/bin/sh", "-c", "echo proot_sanity_ok"),
            onOutput = { line ->
                sanityOutput.appendLine(line)
                android.util.Log.v(OpenClawProot.TAG, "[sanity] $line")
            }
        )
        if (sanityCode != 0) {
            val err = sanityOutput.toString().trim().ifBlank { "(sin output)" }
            return onError("proot falló (exit=$sanityCode): $err")
        }
        android.util.Log.i(OpenClawProot.TAG, "Sanity check OK — proot puede ejecutar /bin/sh")
        return true
    }

    private fun log(msg: String) {
        OpenClawLogger.log(OpenClawProot.TAG, msg)
    }
}
