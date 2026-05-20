package com.openclaw.android.installer.group2

import com.openclaw.android.proot.OpenClawProot

/**
 * PlatformPlugin — Interfaz para plataformas instalables en el Grupo 2.
 *
 * Cada plataforma (OpenClaw, Code Server, etc.) implementa esta interfaz
 * como un módulo independiente. El orquestador las descubre vía
 * [PlatformRegistry] y las expone al usuario.
 *
 * Para agregar una nueva plataforma:
 *   1. Crear una clase que implemente [PlatformPlugin]
 *   2. Registrar la instancia en [PlatformRegistry]
 *   3. La UI la mostrará automáticamente en el selector del Grupo 2
 *
 * Ahora forma parte del Grupo 2 (plataformas opcionales), no del antiguo Grupo 3.
 */
interface PlatformPlugin {
    /** Identificador único (ej: "openclaw", "code-server"). */
    val id: String

    /** Nombre mostrable (ej: "OpenClaw Core"). */
    val name: String

    /** Descripción corta para la UI. */
    val description: String

    /** Si debe aparecer como recomendación principal. */
    val isRecommended: Boolean

    /** Instala la plataforma dentro del proot. */
    suspend fun install(
        proot: OpenClawProot,
        onProgress: (String) -> Unit
    ): Boolean

    /** Desinstala la plataforma del proot. */
    suspend fun uninstall(proot: OpenClawProot): Boolean

    /** Verifica que la plataforma esté funcionando. */
    suspend fun verify(proot: OpenClawProot): Boolean

    /** ¿La plataforma ya está instalada? */
    fun isInstalled(proot: OpenClawProot): Boolean
}
