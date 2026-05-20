package com.openclaw.android.proot

import android.content.Context
import android.net.ConnectivityManager
import android.util.Log as AndroidLog
import com.openclaw.android.OpenClawLogger
import com.openclaw.android.deleteRecursivelySafe
import java.io.File
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit

/**
 * OpenClawProot — Fachada principal de la integración proot + Alpine Linux.
 *
 * Orquesta la ejecución de un rootfs Alpine ARM64 usando el binario `proot`
 * estático. Delega responsabilidades a módulos especializados:
 *
 *   - [AlpineDownloader] — descarga y extracción del rootfs
 *   - [TarExtractor]     — extracción segura de archivos tar.gz
 *   - [InstallScript]    — shell script embebido de 12 fases
 *   - [InstallPhaseTracker] — gestión de markers de fases completadas
 *
 * Layout en disco (host Android):
 *
 *   filesDir/
 *     ├── alpine-rootfs/        Rootfs Alpine completo (~50 MB descomprimido)
 *     │   ├── bin/ etc/ usr/    ← sistema Alpine
 *     │   └── etc/resolv.conf   ← DNS escrito por nosotros
 *     └── cacheDir/proot-tmp/   PROOT_TMP_DIR
 *
 *   NOTA: OPENCLAW_HOME (home/.openclaw/) NO se pre-crea aquí.
 *   OpenClaw mismo (el paquete npm) lo materializa al ejecutarse
 *   (mkdir -p atraviesa el bind /data → filesDir).
 *
 *   nativeLibraryDir/libproot.so        ← binario proot estático (~213 KB)
 *   nativeLibraryDir/libproot_loader.so ← loader desacoplado (~5.5 KB)
 */
class OpenClawProot(
    val context: Context,
    private val dnsProvider: (() -> List<String>)? = null
) {

    companion object {
        const val TAG = "OpenClawProot"

        /** Tiempo máximo de ejecución para procesos dentro de proot (10 minutos). */
        const val PROOT_TIMEOUT_MS = 10 * 60 * 1000L

        /** Rutas del openclaw.mjs dentro del rootfs Alpine (npm global). */
        val OPENCLAW_PATHS_INSIDE_ALPINE = listOf(
            "usr/local/lib/node_modules/openclaw/openclaw.mjs",
            "usr/lib/node_modules/openclaw/openclaw.mjs"
        )

        private const val RESOLV_OPTIONS = "options timeout:2 attempts:3 rotate"
        private val DNS_SERVER_PATTERN = Regex("^[0-9A-Fa-f:.%]+$")
    }

    // ── Rutas en el host Android ─────────────────────────────────────────────

    val filesDir: File        get() = context.filesDir
    val nativeDir: String     get() = context.applicationInfo.nativeLibraryDir ?: ""
    val rootfs: File          get() = File(filesDir, "alpine-rootfs").apply { mkdirs() }
    val prootTmpDir: File     get() = File(context.cacheDir, "proot-tmp").apply { mkdirs() }
    val homeDir: File         get() = File(filesDir, "home").apply { mkdirs() }

    /** Path absoluto del binario proot. */
    val proot: String         get() = "$nativeDir/libproot.so"

    // ── Módulos delegados ────────────────────────────────────────────────────

    private val downloader by lazy { AlpineDownloader(rootfs, prootTmpDir) }
    val phaseTracker by lazy { InstallPhaseTracker(rootfs) }

    /**
     * Precarga los APKINDEX.tar.gz de los repositorios Alpine desde el HOST Android
     * donde HTTPS funciona correctamente. Esto permite que `apk update --no-network`
     * dentro de proot use los índices cacheados sin necesidad de conexión HTTPS
     * desde el entorno proot (donde SSL puede fallar).
     *
     * Debe llamarse antes de ejecutar cualquier script de instalación dentro de proot.
     */
    fun preLoadApkIndices() {
        val cacheApk = File(rootfs, "var/cache/apk")
        cacheApk.mkdirs()
        cacheApk.setWritable(true, false)
        cacheApk.setReadable(true, false)
        cacheApk.setExecutable(true, false)
        downloadApkIndexFromHost(cacheApk, AlpineDownloader.ALPINE_BRANCH)
    }

    // ── Estado ───────────────────────────────────────────────────────────────

    /** El rootfs Alpine está extraído y tiene un `bin/sh` ejecutable. */
    fun isAlpineInstalled(): Boolean =
        File(rootfs, "bin/sh").exists() &&
        File(rootfs, "etc").exists() &&
        File(rootfs, "root").exists()

    /** OpenClaw está instalado como módulo global de npm dentro del rootfs. */
    fun isOpenClawInstalled(): Boolean =
        OPENCLAW_PATHS_INSIDE_ALPINE.any { File(rootfs, it).exists() }

    /** El binario proot está presente. Si falta, la APK fue construida mal. */
    fun isProotPresent(): Boolean = File(proot).exists() && File(proot).canExecute()

    /** Hay que correr el flujo completo (descargar Alpine + instalar openclaw). */
    fun needsSetup(): Boolean = !isAlpineInstalled() || !isOpenClawInstalled()

    // ── Descarga de Alpine (delega a AlpineDownloader) ───────────────────────

    fun downloadAndExtractAlpine(
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = downloader.downloadAndExtract(onProgress, onError)

    // ── Fases completadas (delega a InstallPhaseTracker) ─────────────────────

    fun getCompletedPhases(): Set<String> = phaseTracker.getCompletedPhases()

    fun markPhaseSkipped(phaseKey: String) = phaseTracker.markPhaseSkipped(phaseKey)

    // ── Instalación de OpenClaw (12 fases) ───────────────────────────────────

    /**
     * Ejecuta la instalación completa de OpenClaw en 12 fases dentro del proot.
     * Cada fase es resumible gracias a los marker files.
     */
    suspend fun installOpenClaw(
        channel: String = "estable",
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        // Pre-verificaciones
        if (!verifyProotReadiness(onError)) return false
        configureAlpineForInstall()

        // Sanity check
        onProgress("Verificando proot...")
        if (!runSanityCheck(onProgress, onError)) return false

        // Generar y ejecutar script
        val template = context.assets.open("install/full-install.sh").bufferedReader().readText()
        val script = InstallScript.generate(
            template = template,
            openclawChannel = channel,
            dnsServers = getSystemDnsServers()
        )
        var lastErrorLine = "Error sin diagnóstico de paso"

        val code = runInProot(
            command = listOf("/bin/sh", "-c", script),
            onOutput = { line ->
                onProgress(line)
                log(line)
                when {
                    line.startsWith("PHASE:") && line.contains(":error:") -> {
                        val parts = line.removePrefix("PHASE:").split(":", limit = 3)
                        if (parts.size == 3) {
                            lastErrorLine = "${parts[0].uppercase()}: ${parts[2]}"
                        } else {
                            lastErrorLine = line
                        }
                    }
                    line.startsWith("FALLO:") -> {
                        lastErrorLine = line
                    }
                }
            }
        )

        return if (code == 0) {
            true
        } else {
            onError("$lastErrorLine [exit=$code]")
            false
        }
    }

    /** `npm install -g openclaw@beta` dentro del proot. */
    suspend fun updateOpenClaw(onProgress: (String) -> Unit): Boolean {
        val code = runInProot(
            command = listOf(
                "/bin/sh",
                "-c",
                ". /etc/profile.d/openclaw-node.sh 2>/dev/null || true; npm install -g openclaw@beta --no-audit --no-fund && openclaw --version"
            ),
            onOutput = onProgress
        )
        return code == 0
    }

    /** Ejecuta `openclaw onboard` en el proot. */
    suspend fun runOnboard(onProgress: (String) -> Unit): Boolean {
        val code = runInProot(
            command = listOf("/bin/sh", "-c", "openclaw onboard"),
            onOutput = onProgress
        )
        return code == 0
    }

    /** Arranca el gateway como `Process` síncrono. */
    fun startGatewayProcess(extraEnv: Map<String, String> = emptyMap()): Process {
        val pb = buildProotProcess(listOf("/bin/sh", "-lc", "openclaw gateway"))
        if (extraEnv.isNotEmpty()) {
            pb.environment().putAll(extraEnv)
        }
        return pb.start()
    }

    // ── Núcleo: runInProot ───────────────────────────────────────────────────

    /**
     * Ejecuta un comando dentro del Alpine de forma bloqueante (suspend)
     * y retorna el código de salida.
     *
     * Timeout: [PROOT_TIMEOUT_MS] (10 min). Si el proceso excede el límite,
     * se mata forzosamente y se retorna -1.
     *
     * Cleanup: Siempre destruye el proceso en `finally` para evitar zombies.
     */
    suspend fun runInProot(
        command: List<String>,
        onOutput: (String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        var proc: Process? = null
        try {
            proc = buildProotProcess(command).start()
            val activeProc = proc

            withTimeout(PROOT_TIMEOUT_MS) {
                activeProc.inputStream.bufferedReader().forEachLine { line ->
                    AndroidLog.d(TAG, line)
                    onOutput(line)
                }
                activeProc.waitFor()
            }

            try { proc.exitValue() } catch (_: Exception) { -1 }
        } catch (e: TimeoutCancellationException) {
            val msg = "El comando excedió el límite de ${PROOT_TIMEOUT_MS / 60_000} minutos"
            log(msg)
            AndroidLog.e(TAG, msg)
            onOutput("[timeout] $msg")
            -1
        } catch (e: Exception) {
            log("proot error: ${e.message}")
            AndroidLog.e(TAG, "proot error: ${e.message}", e)
            onOutput("[error] ${e.message}")
            -1
        } finally {
            if (proc?.isAlive == true) {
                AndroidLog.w(TAG, "Process still alive after timeout/error — destroying forcible")
                proc.destroyForcibly()
                proc.waitFor(5, TimeUnit.SECONDS)
            }
        }
    }

    /**
     * Construye el ProcessBuilder de proot listo para `.start()`.
     */
    fun buildProotProcess(command: List<String>): ProcessBuilder {
        require(command.isNotEmpty()) { "command must not be empty" }

        File(rootfs, "root").mkdirs()
        File(rootfs, ".l2s").mkdirs()
        updateResolvConf()

        val args = mutableListOf<String>().apply {
            add(proot)
            add("--link2symlink")
            add("--change-id=0:0")
            add("--rootfs=${rootfs.canonicalPath}")
            add("--bind=/proc")
            add("--bind=/dev")
            add("--bind=/sys")
            add("--bind=/dev/urandom")
            add("--bind=${filesDir.canonicalPath}:/data")
            add("--bind=${prootTmpDir.canonicalPath}:/tmp")
            add("--cwd=/")
            addAll(command)
        }

        return ProcessBuilder(args).apply {
            redirectErrorStream(true)
            environment().apply {
                remove("LD_PRELOAD")
                remove("LD_LIBRARY_PATH")
                put("PROOT_TMP_DIR",    prootTmpDir.canonicalPath)
                put("PROOT_NO_SECCOMP", "1")
                put("PROOT_LOADER",     "$nativeDir/libproot_loader.so")
                put("HOME",             "/root")
                put("PWD",              "/root")
                put("TMPDIR",           "/root/tmp")
                put("PATH",             "/usr/local/bin:/usr/local/node/bin:/usr/local/sbin:/usr/sbin:/usr/bin:/sbin:/bin")
                put("ENV",              "/root/.profile")
                put("TERM",             "xterm-256color")
                put("COLORTERM",        "truecolor")
                put("LANG",             "en_US.UTF-8")
                put("LC_ALL",           "en_US.UTF-8")
                put("OPENCLAW_HOME",    "/data/home/.openclaw")
                put("SSL_CERT_FILE",             "/etc/ssl/certs/ca-certificates.crt")
                put("NODE_TLS_REJECT_UNAUTHORIZED", "0")
                put("NPM_CONFIG_PREFIX",          "/usr/local")
                put("npm_config_prefix", "/usr/local")
                put("npm_config_cache", "/root/tmp/npm-cache")
            }
        }
    }

    // ── Terminal PTY ─────────────────────────────────────────────────────────

    /** Argumentos para construir un `TerminalSession`. */
    fun buildShellCommand(): Array<String> {
        updateResolvConf()
        return arrayOf(
            proot,
            "--link2symlink",
            "--change-id=0:0",
            "--rootfs=${rootfs.canonicalPath}",
            "--bind=/proc",
            "--bind=/dev",
            "--bind=/sys",
            "--bind=/dev/urandom",
            "--bind=${filesDir.canonicalPath}:/data",
            "--bind=${prootTmpDir.canonicalPath}:/tmp",
            "--cwd=/root",
            "/bin/sh",
            "-i"
        )
    }

    /** Environment array (formato KEY=VALUE) para el terminal interactivo. */
    fun buildShellEnv(): Array<String> = arrayOf(
        "PROOT_TMP_DIR=${prootTmpDir.canonicalPath}",
        "PROOT_NO_SECCOMP=1",
        "PROOT_LOADER=$nativeDir/libproot_loader.so",
        "HOME=/root",
        "PWD=/root",
        "TMPDIR=/root/tmp",
        "PATH=/usr/local/bin:/usr/local/node/bin:/usr/local/sbin:/usr/sbin:/usr/bin:/sbin:/bin",
        "ENV=/root/.profile",
        "TERM=xterm-256color",
        "COLORTERM=truecolor",
        "LANG=en_US.UTF-8",
        "LC_ALL=en_US.UTF-8",
        "OPENCLAW_HOME=/data/home/.openclaw",
        "SSL_CERT_FILE=/etc/ssl/certs/ca-certificates.crt",
        "NODE_TLS_REJECT_UNAUTHORIZED=0",
        "NPM_CONFIG_PREFIX=/usr/local",
        "npm_config_prefix=/usr/local",
        "npm_config_cache=/root/tmp/npm-cache"
    )

    // ── Limpieza ─────────────────────────────────────────────────────────────

    /** Borra todo el rootfs Alpine y los temporales de proot. */
    fun wipeAlpine() {
        rootfs.deleteRecursivelySafe()
        prootTmpDir.deleteRecursivelySafe()
        prootTmpDir.mkdirs()
    }

    /**
     * Crea solo los directorios estrictamente necesarios para que proot
     * arranque: rootfs Alpine, tmp de proot y el bind point `/data/home`.
     * No se crea `.openclaw` — openclaw (el paquete npm) lo materializa
     * por sí mismo cuando corre por primera vez.
     */
    fun ensureDirectories() {
        prootTmpDir
        homeDir
        rootfs
        File(rootfs, "root").mkdirs()
        File(rootfs, ".l2s").mkdirs()
    }

    fun getSystemDnsServers(): List<String> {
        dnsProvider?.let { provider ->
            return normalizeDnsServers(provider())
        }

        return try {
            val connectivityManager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = connectivityManager?.activeNetwork
            val linkProperties = activeNetwork?.let { connectivityManager.getLinkProperties(it) }
            normalizeDnsServers(
                linkProperties
                    ?.dnsServers
                    .orEmpty()
                    .mapNotNull { it.hostAddress }
            )
        } catch (e: Exception) {
            AndroidLog.w(TAG, "No se pudieron leer DNS del sistema Android: ${e.message}")
            emptyList()
        }
    }

    fun updateResolvConf(dnsServers: List<String> = getSystemDnsServers()) {
        val normalizedDns = normalizeDnsServers(dnsServers)
        val resolv = File(rootfs, "etc/resolv.conf")
        resolv.parentFile?.mkdirs()

        if (normalizedDns.isEmpty()) {
            if (!resolv.exists()) {
                resolv.writeText("# Android no entrego DNS para la red activa\n$RESOLV_OPTIONS\n")
            }
            AndroidLog.w(TAG, "Sin DNS dinamicos del sistema; se conserva /etc/resolv.conf")
            return
        }

        val content = buildResolvConf(normalizedDns)
        if (!resolv.exists() || resolv.readText() != content) {
            resolv.writeText(content)
            AndroidLog.i(TAG, "/etc/resolv.conf actualizado con DNS del sistema Android")
        }
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private fun verifyProotReadiness(onError: (String) -> Unit): Boolean {
        val prootFile = File(proot)
        if (!prootFile.exists()) {
            onError("libproot.so no encontrado en $proot")
            return false
        }
        if (!prootFile.canExecute()) {
            AndroidLog.w(TAG, "libproot.so no es ejecutable — corrigiendo...")
            prootFile.setExecutable(true, false)
        }

        val hasApk = File(rootfs, "sbin/apk").exists() ||
                     File(rootfs, "usr/bin/apk").exists() ||
                     File(rootfs, "bin/apk").exists()
        if (!hasApk) {
            onError("Alpine incompleto — falta binario apk. Reinstalar Alpine.")
            return false
        }
        return true
    }

    private fun configureAlpineForInstall() {
        updateResolvConf()

        // Repositorios APK
        val apkVersionBranch = AlpineDownloader.ALPINE_BRANCH
        val repos = File(rootfs, "etc/apk/repositories")
        repos.parentFile?.mkdirs()
        repos.writeText(
            "https://dl-cdn.alpinelinux.org/alpine/$apkVersionBranch/main\n" +
            "https://dl-cdn.alpinelinux.org/alpine/$apkVersionBranch/community\n"
        )
        AndroidLog.i(TAG, "/etc/apk/repositories escrito (branch=$apkVersionBranch)")

        // Directorios de apk
        val cacheApk = File(rootfs, "var/cache/apk")
        cacheApk.mkdirs()
        cacheApk.setWritable(true, false)
        cacheApk.setReadable(true, false)
        cacheApk.setExecutable(true, false)

        val tmpDir = File(rootfs, "tmp")
        tmpDir.mkdirs()
        tmpDir.setWritable(true, false)
        tmpDir.setReadable(true, false)
        tmpDir.setExecutable(true, false)

        // Pre-descargar APKINDEX desde Android host (HTTPS funciona aqui)
        // para que apk update dentro de PRoot no necesite hacer HTTPS
        downloadApkIndexFromHost(cacheApk, apkVersionBranch)
    }

    /**
     * Descarga los APKINDEX.tar.gz desde el HOST Android usando Java URLConnection.
     * HTTPS funciona correctamente desde el host, a diferencia de dentro de PRoot.
     * Los archivos se colocan en /var/cache/apk/ con el nombre hasheado que apk espera
     * (APKINDEX.<sha1_repo_url>.tar.gz).
     */
    private fun downloadApkIndexFromHost(cacheDir: File, apkBranch: String) {
        val arch = "aarch64"
        val repos = listOf(
            "https://dl-cdn.alpinelinux.org/alpine/$apkBranch/main" to "main",
            "https://dl-cdn.alpinelinux.org/alpine/$apkBranch/community" to "community"
        )

        for ((repoUrl, label) in repos) {
            val indexUrl = "$repoUrl/$arch/APKINDEX.tar.gz"
            val sha1 = repoUrl.sha1Hex()
            val targetFile = File(cacheDir, "APKINDEX.$sha1.tar.gz")

            if (targetFile.exists()) {
                AndroidLog.i(TAG, "APKINDEX $label ya en cache: ${targetFile.name}")
                continue
            }

            try {
                AndroidLog.i(TAG, "Descargando APKINDEX $label desde host: $indexUrl")
                val connection = URL(indexUrl).openConnection()
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                connection.setRequestProperty("User-Agent", "OpenClaw/1.0")
                connection.getInputStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                AndroidLog.i(TAG, "APKINDEX $label descargado (${targetFile.length()} bytes)")
            } catch (e: Exception) {
                AndroidLog.w(TAG, "No se pudo descargar APKINDEX $label desde host: ${e.message}")
            }
        }
    }

    private suspend fun runSanityCheck(
        onProgress: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        val sanityOutput = StringBuilder()
        val sanityCode = runInProot(
            command = listOf("/bin/sh", "-c", "echo proot_sanity_ok"),
            onOutput = { line ->
                sanityOutput.appendLine(line)
                AndroidLog.v(TAG, "[sanity] $line")
            }
        )

        if (sanityCode != 0) {
            val prootError = sanityOutput.toString().trim()
                .ifBlank { "(sin output — proot no produjo mensaje de error)" }
            onError("proot falló (exit=$sanityCode): $prootError")
            return false
        }
        AndroidLog.i(TAG, "Sanity check OK — proot puede ejecutar /bin/sh")
        onProgress("Verificación de proot OK ✓")
        return true
    }

    private fun log(msg: String) {
        OpenClawLogger.init(context)
        OpenClawLogger.log(TAG, msg)
    }

    private fun String.sha1Hex(): String =
        MessageDigest.getInstance("SHA-1").digest(toByteArray()).joinToString("") { "%02x".format(it) }

    private fun normalizeDnsServers(dnsServers: List<String>): List<String> =
        dnsServers
            .map { it.trim() }
            .filter { it.isNotEmpty() && DNS_SERVER_PATTERN.matches(it) }
            .distinct()

    private fun buildResolvConf(dnsServers: List<String>): String = buildString {
        dnsServers.forEach { append("nameserver ").append(it).append('\n') }
        append(RESOLV_OPTIONS).append('\n')
    }
}
