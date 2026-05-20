package com.openclaw.android.installer.model

/**
 * PhaseState — Estados posibles de una fase de instalación.
 *
 * Cada fase puede estar en uno de estos estados. El orquestador y la UI
 * consumen estos estados para mostrar progreso visual.
 */
sealed class PhaseState(val label: String) {

    /** Fase no iniciada todavía. */
    data object Pending : PhaseState("pending")

    /** Fase en ejecución. */
    data class Running(val message: String = "") : PhaseState("running")

    /** Fase completada exitosamente. */
    data class Done(val message: String = "Completado") : PhaseState("done")

    /** Fase saltada por el usuario o por detección previa. */
    data class Skipped(val message: String = "Saltado") : PhaseState("skipped")

    /** Fase con error. */
    data class Error(val message: String, val recoverable: Boolean = false) : PhaseState("error")

    val isTerminal: Boolean get() = this is Done || this is Skipped || this is Error
    val isRunning: Boolean get() = this is Running

    companion object {
        fun fromStatus(status: String, message: String = ""): PhaseState = when (status) {
            "pending" -> Pending
            "running" -> Running(message)
            "done" -> Done(message)
            "ok" -> Done(message)
            "skipped" -> Skipped(message)
            "skip" -> Skipped(message)
            "error" -> Error(message)
            else -> Running(message)
        }
    }
}
