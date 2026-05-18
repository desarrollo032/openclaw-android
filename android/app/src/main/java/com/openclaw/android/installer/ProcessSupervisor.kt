package com.openclaw.android.installer

import android.util.Log
import com.openclaw.android.OpenClawLogger
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "ProcessSupv"

/**
 * ProcessSupervisor — Gestor centralizado de procesos del sistema.
 *
 * Responsabilidades:
 *   - Crear y monitorear procesos con timeout configurable
 *   - Cleanup forzoso de procesos zombie (destroyForcibly + waitFor)
 *   - Límite de reinicios por proceso (evitar loops infinitos)
 *   - Throttling de logs para evitar saturar la UI
 *   - Tracke0 de procesos activos para diagnóstico
 *
 * Uso: Singleton accesible desde cualquier componente.
 *      ProcessSupervisor.execute() reemplaza buildProotProcess().start()
 *      directo en casi todos los casos.
 */
object ProcessSupervisor {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mutex = Mutex()
    private val activeProcesses = ConcurrentHashMap<String, ManagedProcess>()
    private val restartCounters = ConcurrentHashMap<String, Int>()

    // ── Configuración por defecto ──────────────────────────────────────────

    /** Timeout por defecto: 10 minutos. */
    const val DEFAULT_TIMEOUT_MS = 10 * 60 * 1000L

    /** Timeout para comandos rápidos (health checks, sanity). */
    const val QUICK_TIMEOUT_MS = 30_000L

    /** Máximo de reinicios permitidos antes de considerar fallo permanente. */
    const val MAX_RESTARTS = 3

    /** Ventana de tiempo para contar reinicios (ms). */
    const val RESTART_WINDOW_MS = 5 * 60 * 1000L

    // ── Log throttle ───────────────────────────────────────────────────────

    private var lastLogTime = 0L
    private val logSkipCounter = AtomicInteger(0)

    /**
     * Emite un log con throttling: máximo 1 línea cada 50ms.
     * Si se supera la tasa, acumula líneas y las descarta.\
     * Retorna true si el mensaje fue emitido, false si fue throttled.
     */
    @Synchronized
    fun throttledLog(tag: String, message: String, force: Boolean = false): Boolean {
        val now = System.currentTimeMillis()
        if (force || now - lastLogTime >= 50) {
            val skipped = logSkipCounter.getAndSet(0)
            if (skipped > 0) {
                Log.w(tag, "[... $skipped líneas suprimidas por throttle]")
                OpenClawLogger.log(tag, "[throttle] ... $skipped líneas suprimidas")
            }
            lastLogTime = now
            Log.d(tag, message)
            OpenClawLogger.log(tag, message)
            return true
        }
        logSkipCounter.incrementAndGet()
        return false
    }

    /** Resetea el contador de throttle. */
    fun resetThrottle() {
        logSkipCounter.set(0)
        lastLogTime = 0L
    }

    // ── Tipos ──────────────────────────────────────────────────────────────

    data class ProcessResult(
        val exitCode: Int,
        val output: List<String> = emptyList(),
        val timedOut: Boolean = false,
        val error: String? = null
    )

    data class ManagedProcess(
        val id: String,
        val process: Process,
        val startTime: Long,
        val description: String
    )

    // ── Ejecución con timeout y cleanup ────────────────────────────────────

    /**
     * Ejecuta un [ProcessBuilder] con timeout y cleanup garantizado.
     *
     * @param id            Identificador único del proceso (para trackeo y restart counters)
     * @param pb            ProcessBuilder a ejecutar
     * @param timeoutMs     Timeout en ms (default: 10 min)
     * @param description   Descripción del proceso para logs
     * @param onOutput      Callback por cada línea de stdout/stderr (ya mergeado)
     * @param onTimeout     Callback cuando el proceso excede el timeout
     *
     * @return ProcessResult con código de salida y opcionalmente output capturado
     */
    suspend fun execute(
        id: String,
        pb: ProcessBuilder,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        description: String = id,
        onOutput: ((String) -> Unit)? = null,
        onTimeout: ((String) -> Unit)? = null
    ): ProcessResult = withContext(Dispatchers.IO) {
        var proc: Process? = null
        val outputLines = mutableListOf<String>()

        try {
            // Registrar en procesos activos
            proc = pb.start()
            val managed = ManagedProcess(
                id = id,
                process = proc,
                startTime = System.currentTimeMillis(),
                description = description
            )
            register(id, managed)

            val activeProc = proc
            val lines = mutableListOf<String>()

            try {
                withTimeout(timeoutMs) {
                    // coroutineScope asegura que cualquier hijo lanzado aquí se cancele
                    // si el timeout se dispara (TimeoutCancellationException).
                    coroutineScope {
                        val reader = launch(Dispatchers.IO) {
                            activeProc.inputStream.bufferedReader().use { bufferedReader ->
                                bufferedReader.forEachLine { line ->
                                    synchronized(lines) { lines.add(line) }
                                    onOutput?.invoke(line)
                                    throttledLog(TAG, "[$id] $line")
                                }
                            }
                        }
                        val exitCode = activeProc.waitFor()
                        reader.join()
                        exitCode
                    }
                }
            } catch (e: TimeoutCancellationException) {
                val msg = "Timeout: '$description' excedió ${timeoutMs / 60_000} minutos"
                Log.e(TAG, msg)
                onOutput?.invoke("[timeout] $msg")
                onTimeout?.invoke(msg)
                return@withContext ProcessResult(
                    exitCode = -1,
                    output = synchronized(lines) { lines.toList() },
                    timedOut = true,
                    error = msg
                )
            }

            val finalCode = try { proc.exitValue() } catch (e: Exception) { -1 }
            ProcessResult(
                exitCode = finalCode,
                output = synchronized(lines) { lines.toList() }
            )

        } catch (e: CancellationException) {
            throw e // propagar cancelación de corrutina
        } catch (e: Exception) {
            Log.e(TAG, "[$id] Error: ${e.message}", e)
            ProcessResult(
                exitCode = -1,
                error = e.message
            )
        } finally {
            // Cleanup: destruir proceso zombie si aún vive
            proc?.let { p ->
                if (p.isAlive) {
                    Log.w(TAG, "[$id] Proceso zombie después de ejecución — destruyendo...")
                    p.destroyForcibly()
                    try {
                        p.waitFor(5, TimeUnit.SECONDS)
                    } catch (e: Exception) {
                        Log.e(TAG, "[$id] Error esperando muerte del proceso: ${e.message}")
                    }
                }
            }
            unregister(id)
        }
    }

    // ── Gestión de reinicios ───────────────────────────────────────────────

    /**
     * Verifica si un proceso puede reiniciarse según el límite.
     * Resetea el contador si la ventana de tiempo expiró.
     *
     * @param id Identificador del proceso
     * @return true si puede reiniciar, false si excedió el límite
     */
    fun canRestart(id: String): Boolean {
        val now = System.currentTimeMillis()
        restartCounters.compute(id) { _, current ->
            if (current == null) {
                // Primera vez: iniciar ventana
                1
            } else if (now - current > RESTART_WINDOW_MS) {
                // Ventana expirada: resetear
                1
            } else {
                // Incrementar contador
                current + 1
            }
        }?.let { count ->
            if (count > MAX_RESTARTS) {
                Log.e(TAG, "[$id] Límite de reinicios alcanzado ($MAX_RESTARTS) — no se reintentará")
                return false
            }
            Log.w(TAG, "[$id] Reinicio $count/$MAX_RESTARTS")
            return true
        }
        return true
    }

    /** Resetea el contador de reinicios para un proceso. */
    fun resetRestartCount(id: String) {
        restartCounters.remove(id)
    }

    // ── Gestión de procesos activos ────────────────────────────────────────

    private fun register(id: String, managed: ManagedProcess) {
        activeProcesses[id] = managed
    }

    private fun unregister(id: String) {
        activeProcesses.remove(id)
    }

    /**
     * Mata un proceso activo por su ID.
     * @return true si el proceso fue encontrado y destruido
     */
    fun kill(id: String): Boolean {
        val managed = activeProcesses[id] ?: return false
        return try {
            managed.process.destroyForcibly()
            managed.process.waitFor(5, TimeUnit.SECONDS)
            Log.i(TAG, "[$id] Proceso destruido: ${managed.description}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "[$id] Error destruyendo proceso: ${e.message}")
            false
        } finally {
            unregister(id)
        }
    }

    /** Mata todos los procesos activos. */
    fun killAll() {
        val ids = activeProcesses.keys.toList()
        for (id in ids) kill(id)
    }

    /** Cantidad de procesos activos actualmente. */
    fun activeCount(): Int = activeProcesses.size

    /** IDs de procesos activos. */
    fun activeIds(): Set<String> = activeProcesses.keys.toSet()

    /** Estadísticas de procesos activos. */
    fun getStats(): String {
        val now = System.currentTimeMillis()
        return buildString {
            appendLine("=== ProcessSupervisor Stats ===")
            appendLine("Active: ${activeProcesses.size}")
            appendLine("Restart counters: ${restartCounters.size}")
            for ((id, managed) in activeProcesses) {
                val uptime = (now - managed.startTime) / 1000
                appendLine("  - $id: ${managed.description} (${uptime}s up)")
            }
        }
    }
}
