package com.openclaw.android.installer.group1

/**
 * FrameworkInstallScript — Procesa la plantilla de instalación de frameworks.
 *
 * El script shell se mantiene como archivo .sh independiente en
 * assets/install/framework-install.sh. Esta clase solo aplica las
 * sustituciones {{PLACEHOLDER}}.
 *
 * Fases: nodejs, npm, pnpm
 *
 * Instala Node.js y npm desde los repos Alpine (apk add nodejs npm),
 * instala pnpm via corepack y verifica las versiones.
 * Asume que el Grupo 1 (BaseInstallScript) ya ejecutó write_cwd_fix
 * y write_node_env (/etc/profile.d/openclaw-node.sh).
 *
 * Se ejecuta DENTRO del rootfs Alpine vía proot, DESPUÉS del Grupo 1.
 *
 * Ahora forma parte del Grupo 1 (entorno completo), no del antiguo Grupo 2.
 */
object FrameworkInstallScript {

    /**
     * Procesa la plantilla [template] reemplazando los placeholders.
     * Actualmente no hay placeholders variables para los frameworks,
     * pero se deja el método generate(template) para consistencia.
     */
    fun generate(template: String = ""): String {
        // El template no tiene placeholders por ahora; pero se pasa
        // para consistencia con BaseInstallScript e InstallScript.
        return template
    }
}
