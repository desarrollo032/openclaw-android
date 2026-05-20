package com.openclaw.android.installer.group2

/**
 * PlatformRegistry — Registro central de plataformas instalables.
 *
 * Las plataformas se registran aquí y el orquestador las expone
 * al frontend. Para agregar una nueva plataforma:
 *
 *   PlatformRegistry.register(MyCustomPlugin())
 *
 * La UI las mostrará automáticamente en el selector del Grupo 2.
 *
 * Ahora forma parte del Grupo 2 (plataformas opcionales), no del antiguo Grupo 3.
 */
object PlatformRegistry {

    private val platforms = mutableListOf<PlatformPlugin>()

    /** Registra una plataforma. Se llama al inicio (App.onCreate). */
    fun register(plugin: PlatformPlugin) {
        if (platforms.none { it.id == plugin.id }) {
            platforms.add(plugin)
        }
    }

    /** Todas las plataformas registradas. */
    fun getAll(): List<PlatformPlugin> = platforms.toList()

    /** Plataformas recomendadas (aparecen primero en la UI). */
    fun getRecommended(): List<PlatformPlugin> = platforms.filter { it.isRecommended }

    /** Plataformas opcionales no recomendadas. */
    fun getOptional(): List<PlatformPlugin> = platforms.filter { !it.isRecommended }

    /** Busca una plataforma por ID. */
    fun getById(id: String): PlatformPlugin? = platforms.find { it.id == id }

    /** Limpia el registro (útil en tests). */
    fun clear() = platforms.clear()
}
