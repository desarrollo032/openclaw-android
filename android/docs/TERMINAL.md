# Terminal PTY

OpenClaw Android incluye una terminal interactiva que ejecuta comandos **dentro del contenedor proot + Alpine Linux**, con soporte para **hasta 4 sesiones PTY simultáneas**.

---

## Índice

- [Componentes](#componentes)
- [Multi-sesión (hasta 4)](#multi-sesión-hasta-4)
- [Selección del shell](#selección-del-shell)
- [Teclas especiales](#teclas-especiales)
- [Copiar y pegar](#copiar-y-pegar)
- [Limitaciones conocidas](#limitaciones-conocidas)

---

## Componentes

| Componente | Función |
| --- | --- |
| **`TerminalView`** | Widget Android que renderiza la rejilla de caracteres. |
| **`TerminalSession`** | Gestiona el proceso shell y el buffer de texto. |
| **`OpenClawTerminalManager`** | Gestor de sesiones: crea, cambia, cierra sesiones PTY (máx 4). |
| **`OpenClawProot`** | Construye los argumentos de `proot` para ejecutar el shell dentro del Alpine. |

Las librerías provienen de los AAR oficiales de **Termux** (`terminal-emulator` y `terminal-view`) ubicados en `android/app/libs/`.

---

## Multi-sesión (hasta 4)

`OpenClawTerminalManager` soporta hasta **4 sesiones PTY simultáneas** dentro del contenedor proot:

```kotlin
data class SessionInfo(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
    var isRunning: Boolean = true
)

object OpenClawTerminalManager {
    const val MAX_SESSIONS = 4
    private val sessions = ConcurrentHashMap<String, SessionData>()
    private var activeSessionId: String? = null

    fun createSession(label: String = "", command: List<String>? = null): String
    fun getSession(id: String): SessionData?
    fun switchSession(id: String): SessionData?
    fun closeSession(id: String)
    fun closeAllSessions()
    fun writeToSession(id: String, input: String)
}
```

### Comportamiento

- **Crear sesión**: `createSession("Shell #1")` — si se alcanza el límite de 4, se cierra automáticamente la sesión más antigua.
- **Cambiar sesión**: `switchSession(id)` — activa una sesión existente, desactivando la anterior.
- **Cerrar sesión**: `closeSession(id)` — detiene el proceso con `destroyForcibly()` y limpia recursos.
- **Cerrar todas**: `closeAllSessions()` — se llama en `onDestroy()` de la Activity.

### API estática (accesible desde TerminalBridge)

```kotlin
companion object {
    fun getSessionList(): List<Map<String, Any?>>
    fun getActiveSessionId(): String?
    fun switchActiveSession(id: String): Boolean
    fun closeTerminalSession(id: String)
    fun writeToSession(id: String, input: String)
}
```

### UI — Menú contextual

La `TerminalActivity` incluye un menú (popup o toolbar) con opciones:

- **Nueva sesión** — abre una shell nueva en el contenedor proot.
- **Cerrar sesión** — cierra la sesión activa.
- **Cerrar todas** — limpia todas las sesiones y vuelve al estado inicial.

---

## Selección del shell

El terminal usa **Alpine Linux shell** (`/bin/sh`) dentro de proot.

1. `OpenClawTerminalManager.createSession()` construye el comando proot:
   ```
   proot --link2symlink -0 --rootfs=<alpine_dir> --bind=/proc --bind=/dev \
         --bind=/sys --bind=/dev/urandom --bind=<data>:/data \
         --bind=<tmp>:/tmp --cwd=/root /bin/sh -i
   ```
   Los flags clave:
   - `--link2symlink` — maneja symlinks de Alpine sin depender de `symlink()` del kernel (requerido en Samsung Knox/Android 12+).
   - `-0` — fake root compatible con Samsung Knox (en lugar de `--change-id=0:0`, que activa restricciones SELinux en Android 12+).
2. Se inyectan las variables de entorno de Alpine (`PATH`, `TERM`, `OPENCLAW_HOME`, `PROOT_TMP_DIR`, `PROOT_NO_SECCOMP`).
3. Node.js, npm y openclaw están disponibles directamente desde el shell.

---

## Teclas especiales

La terminal en Android es difícil de usar con el teclado virtual estándar. Por eso se incluye una **barra de teclas rápidas**:

- **ESC** — código de escape.
- **TAB** — autocompletado de comandos.
- **CTRL / ALT** — modificadores persistentes (quedan "pulsados" para la siguiente tecla).
- **Flechas** — navegación por el historial y edición de línea.

---

## Copiar y pegar

- **Copiar:** selecciona texto y el sistema lo copia automáticamente al portapapeles (con Toast de confirmación).
- **Pegar:** el texto del portapapeles se inserta directamente en la terminal.
- **Callbacks:** implementa `onCopyTextToClipboard` y `onPasteTextFromClipboard` de la librería Termux.

---

## Limitaciones conocidas

- **Fuentes** — la terminal requiere una fuente monoespaciada para alinear las celdas correctamente.
- **Encoding** — se asume `UTF-8`; caracteres en otras codificaciones podrían no renderizarse bien.
- **Permisos** — pese a ser una terminal, sigues bajo los permisos de la app. No hay `su` salvo dispositivos rooteados.
- **Proot overhead** — proot añade latencia en llamadas al sistema, pero es negligible para uso interactivo.
- **Sesiones compartidas** — todas las sesiones comparten el mismo rootfs Alpine; cambios en una sesión afectan a las demás.
