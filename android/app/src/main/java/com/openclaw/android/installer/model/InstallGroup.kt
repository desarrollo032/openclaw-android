package com.openclaw.android.installer.model

/**
 * InstallGroup — Grupos de instalación.
 *
 * Grupo 1: Entorno completo (Alpine + Node.js + npm + pnpm via APK nativo).
 *   - Fusionado de los antiguos G1 (base) + G2 (frameworks).
 * Grupo 2: Plataformas opcionales (OpenClaw, etc.).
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
        title = "Entorno Alpine + Node.js",
        description = "Alpine Linux · Node.js 24 · npm · pnpm",
        summary = "Alpine ARM64 con Node.js, npm y pnpm nativos via APK",
        isOptional = false,
        phaseKeys = listOf("arch", "apk_repos", "apk_update", "sys_deps", "nodejs", "npm", "pnpm", "pnpm_env", "versions")
    ),
    GROUP2(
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
