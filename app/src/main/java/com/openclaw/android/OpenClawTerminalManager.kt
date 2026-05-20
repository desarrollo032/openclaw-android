package com.openclaw.android

import android.content.Context
import android.util.Log
import com.openclaw.android.proot.OpenClawProot
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "OpenClawTermMgr"

/**
 * OpenClawTerminalManager — Gestor de sesiones terminal PTY basadas en proot + Alpine.
 *
 * Soporta hasta [MAX_SESSIONS] sesiones simultáneas (por defecto 4).
 * Cada sesión tiene un UUID único y un estado trackeable.
 *
 * La sesión terminal corre dentro del entorno Alpine completo, con
 * Node.js, npm y openclaw disponibles directamente.
 *
 * Reemplaza la sesión única anterior por un pool de sesiones
 * identificables para soportar múltiples procesos simultáneos.
 */
class OpenClawTerminalManager(private val context: Context) {

    companion object {
        /** Número máximo de sesiones terminal simultáneas. */
        const val MAX_SESSIONS = 4
    }

    private val prootHelper: OpenClawProot by lazy { OpenClawProot(context) }

    // ── Pool de sesiones ──────────────────────────────────────────────────

    /** Mapa de sesiones activas (id → sesión). */
    private val sessions = ConcurrentHashMap<String, SessionInfo>()

    /** Sesión activa actual (la que está visible en la UI). */
    @Volatile
    private var activeSessionId: String? = null

    data class SessionInfo(
        val id: String,
        val session: TerminalSession,
        val createdAt: Long,
        var label: String,
        var isRunning: Boolean = true
    )

    // ── Creación de sesión PTY ────────────────────────────────────────────

    /**
     * Crea una nueva sesión terminal dentro del entorno proot + Alpine.
     *
     * @param client    TerminalSessionClient para recibir callbacks
     * @param label     Etiqueta opcional para identificar la sesión (e.g. "Shell", "Instalación")
     * @param command   Comando opcional a ejecutar al iniciar (null = shell interactivo)
     *
     * @return SessionInfo con la sesión creada, o null si falló o se alcanzó el límite
     */
    fun createSession(
        client: TerminalSessionClient,
        label: String = "Shell",
        command: String? = null
    ): SessionInfo? {
        // Verificar límite de sesiones
        if (sessions.size >= MAX_SESSIONS) {
            Log.w(TAG, "Límite de $MAX_SESSIONS sesiones alcanzado — cerrando sesión más antigua")
            val oldest = sessions.entries.minByOrNull { it.value.createdAt }
            oldest?.let { closeSession(it.key) }
        }

        return try {
            val proot = prootHelper

            if (!proot.isProotPresent()) {
                Log.e(TAG, "libproot.so no encontrado en ${proot.nativeDir}")
                return null
            }

            val shellCmd = if (command != null) {
                // Sesión con comando específico (sh -c comando)
                arrayOf("/bin/sh", "-c", command)
            } else {
                // Shell interactivo normal
                proot.buildShellCommand()
            }

            val shellEnv = proot.buildShellEnv()

            // CWD defensivo: si /root no existe en el rootfs, usar /
            val rootDir = File(proot.rootfs, "root")
            if (!rootDir.exists()) {
                rootDir.mkdirs()
                Log.d(TAG, "Creado /root en rootfs: ${rootDir.absolutePath}")
            }
            val cwd = if (rootDir.isDirectory) "/root" else "/"
            val id = UUID.randomUUID().toString().take(8)

            Log.d(TAG, "Creando sesión $id ($label)")
            Log.d(TAG, "Sesiones activas: ${sessions.size + 1}/$MAX_SESSIONS")

            val terminalSession = TerminalSession(
                proot.proot,
                cwd,
                shellCmd,
                shellEnv,
                4000,
                client
            )

            val info = SessionInfo(
                id = id,
                session = terminalSession,
                createdAt = System.currentTimeMillis(),
                label = label,
                isRunning = true
            )
            sessions[id] = info
            activeSessionId = id

            Log.d(TAG, "Sesión $id creada exitosamente")
            info

        } catch (e: Exception) {
            Log.e(TAG, "Error creando sesión terminal: ${e.message}", e)
            null
        }
    }

    // ── Gestión de sesiones ───────────────────────────────────────────────

    /**
     * Obtiene una sesión por su ID.
     */
    fun getSession(id: String): SessionInfo? = sessions[id]

    /**
     * Obtiene la sesión activa actual.
     */
    fun getActiveSession(): SessionInfo? = activeSessionId?.let { sessions[it] }

    /**
     * Cambia la sesión activa por su ID.
     * @return true si la sesión existe y fue seleccionada
     */
    fun switchSession(id: String): Boolean {
        return if (sessions.containsKey(id)) {
            activeSessionId = id
            Log.d(TAG, "Sesión activa cambiada a $id")
            true
        } else {
            Log.w(TAG, "No se encontró sesión $id para activar")
            false
        }
    }

    /**
     * Cierra una sesión específica.
     */
    fun closeSession(id: String): Boolean {
        val info = sessions.remove(id) ?: return false
        return try {
            info.session.finishIfRunning()
            if (activeSessionId == id) {
                // Seleccionar otra sesión si existe
                activeSessionId = sessions.keys.firstOrNull()
            }
            Log.d(TAG, "Sesión $id cerrada. Activas: ${sessions.size}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error cerrando sesión $id: ${e.message}")
            // Remover del mapa igualmente
            if (activeSessionId == id) activeSessionId = sessions.keys.firstOrNull()
            false
        }
    }

    /**
     * Cierra todas las sesiones activas.
     */
    fun closeAllSessions() {
        val ids = sessions.keys.toList()
        for (id in ids) closeSession(id)
        activeSessionId = null
        Log.d(TAG, "Todas las sesiones cerradas")
    }

    /**
     * Escribe un comando en la sesión activa.
     */
    fun writeToActiveSession(data: String): Boolean {
        val session = getActiveSession()?.session ?: return false
        session.write(data)
        return true
    }

    /**
     * Lista de sesiones activas con metadata.
     */
    fun getSessionList(): List<SessionInfo> =
        sessions.entries.sortedBy { it.value.createdAt }.map { it.value }

    /**
     * Marca una sesión como running/no running.
     */
    fun markSessionRunning(id: String, isRunning: Boolean) {
        sessions.computeIfPresent(id) { _, info -> info.copy(isRunning = isRunning) }
    }

    /**
     * Cantidad de sesiones activas.
     */
    fun sessionCount(): Int = sessions.size

    /**
     * IDs de sesiones activas.
     */
    fun sessionIds(): Set<String> = sessions.keys.toSet()

    /**
     * Verifica si se puede crear una nueva sesión.
     */
    fun canCreateSession(): Boolean = sessions.size < MAX_SESSIONS

    // ── Diagnósticos ──────────────────────────────────────────────────────

    /**
     * Log completo del entorno disponible.
     */
    fun logDiagnostics() {
        val proot = prootHelper
        Log.d(TAG, "=== DIAGNÓSTICO TERMINAL (proot + Alpine) ===")
        Log.d(TAG, "proot:   ${proot.proot} — exists:${File(proot.proot).exists()}")
        Log.d(TAG, "rootfs:  ${proot.rootfs.absolutePath} — installed:${proot.isAlpineInstalled()}")
        Log.d(TAG, "openclaw installed: ${proot.isOpenClawInstalled()}")
        Log.d(TAG, "prootTmpDir: ${proot.prootTmpDir.absolutePath}")
        Log.d(TAG, "Sesiones: ${sessions.size}/$MAX_SESSIONS")
        Log.d(TAG, "Activa: ${activeSessionId ?: "ninguna"}")
        for ((id, info) in sessions) {
            val uptime = (System.currentTimeMillis() - info.createdAt) / 1000
            Log.d(TAG, "  - $id: ${info.label} (${uptime}s, activa=${id == activeSessionId})")
        }
        Log.d(TAG, "=== FIN DIAGNÓSTICO DEL DIAGNÓSTICO DE TERMINAL ===")
    }

    // ── Propiedades de compatibilidad ─────────────────────────────────────

    /** ¿Está instalado Alpine? */
    fun isAlpineReady(): Boolean = prootHelper.isAlpineInstalled()

    /** ¿Está instalado openclaw? */
    fun isOpenClawReady(): Boolean = prootHelper.isOpenClawInstalled()
}
