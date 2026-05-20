package com.openclaw.android.installer.model

/**
 * GroupProgress — Progreso agregado de un grupo de instalación.
 *
 * La UI consume esta clase para mostrar la barra de progreso, el estado
 * general y el detalle de cada fase del grupo.
 */
data class GroupProgress(
    val group: InstallGroup,
    val phases: Map<String, PhaseState> = emptyMap(),
    val overallState: GroupState = GroupState.PENDING
) {
    val doneCount: Int get() = phases.count { (_, s) -> s is PhaseState.Done || s is PhaseState.Skipped }
    val runningCount: Int get() = phases.count { (_, s) -> s is PhaseState.Running }
    val errorCount: Int get() = phases.count { (_, s) -> s is PhaseState.Error }
    val skippedCount: Int get() = phases.count { (_, s) -> s is PhaseState.Skipped }
    val totalCount: Int get() = group.phaseKeys.size.coerceAtLeast(phases.size)

    val percent: Int get() = if (totalCount == 0) 0 else (doneCount * 100) / totalCount

    val isCompletable: Boolean get() = errorCount == 0 || group.isOptional

    fun withPhase(key: String, state: PhaseState): GroupProgress =
        copy(phases = phases + (key to state), overallState = computeOverallState())

    fun withPhases(newPhases: Map<String, PhaseState>): GroupProgress =
        copy(phases = phases + newPhases, overallState = computeOverallState())

    private fun computeOverallState(): GroupState = when {
        phases.any { (_, s) -> s is PhaseState.Error } -> GroupState.ERROR
        phases.all { (_, s) -> s is PhaseState.Done || s is PhaseState.Skipped } -> GroupState.COMPLETED
        phases.any { (_, s) -> s is PhaseState.Running } -> GroupState.RUNNING
        phases.any { (_, s) -> s is PhaseState.Skipped } && errorCount == 0 -> GroupState.PARTIAL
        phases.isEmpty() -> GroupState.PENDING
        else -> GroupState.PENDING
    }

    enum class GroupState {
        PENDING,
        RUNNING,
        PARTIAL,
        COMPLETED,
        ERROR
    }

    companion object {
        fun initial(group: InstallGroup): GroupProgress =
            GroupProgress(
                group = group,
                phases = group.phaseKeys.associateWith { PhaseState.Pending as PhaseState },
                overallState = GroupState.PENDING
            )
    }
}
