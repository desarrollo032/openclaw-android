package com.openclaw.android.installer.model

/**
 * InstallGroup — Grupos de instalación organizados jerárquicamente.
 *
 * Cada grupo representa una etapa independiente del proceso. Los grupos 1 y 2
 * son obligatorios; el grupo 3 es opcional y soporta plugins.
 */
enum class InstallGroup(
    val id: String,
    val title: String,
    val description: String,
    val summary: String,
    val isOptional: Boolean,
    val phaseKeys: List<String>
) {
    GROUP1(
        id = "base",
        title = "Entorno base",
        description = "Proot + Alpine Linux + configuración del sistema",
        summary = "Alpine Linux ARM64 con dependencias mínimas de runtime",
        isOptional = false,
        phaseKeys = listOf("arch", "apk_repos", "apk_update", "sys_deps")
    ),
    GROUP2(
        id = "frameworks",
        title = "Frameworks y librerías",
        description = "Node.js + npm + pnpm",
        summary = "Node.js v22 manual + npm + pnpm para desarrollo",
        isOptional = false,
        phaseKeys = listOf("nodejs", "npm", "pnpm", "pnpm_env", "versions")
    ),
    GROUP3(
        id = "platforms",
        title = "Plataformas opcionales",
        description = "OpenClaw y otras herramientas",
        summary = "Plataformas instalables sobre el entorno base",
        isOptional = true,
        phaseKeys = listOf("openclaw", "verify")
    );

    companion object {
        private val byId = entries.associateBy { it.id }
        fun fromId(id: String): InstallGroup? = byId[id]
    }
}
