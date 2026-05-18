# Gestión del Gateway

El **Gateway** es el proceso OpenClaw que corre **dentro del contenedor proot + Alpine Linux** y expone la API en `http://127.0.0.1:18789`.

---

## Índice

- [Foreground Service](#foreground-service)
- [ProcessSupervisor](#processsupervisor)
- [Variables de entorno](#variables-de-entorno)
- [Health-check y límite de reinicios](#health-check-y-límite-de-reinicios)
- [Throttling de logs](#throttling-de-logs)
- [Logs del gateway](#logs-del-gateway)
- [Uptime](#uptime)
- [Token de autenticación](#token-de-autenticación)

---

## Foreground Service

Para evitar que Android mate el proceso cuando el usuario sale de la app, el Gateway corre dentro de un **`ForegroundService`**. Esto garantiza:

1. **Prioridad alta** en la gestión de memoria.
2. **Notificación persistente** indicando que está activo.
3. **Supervisión vía ProcessSupervisor** en lugar de reinicio automático simple.
4. **Acciones directas** desde la notificación: *Restart* y *Ver logs*.

### Ejecución dentro de proot

El gateway se lanza con `OpenClawProot.buildProotProcess()` usando:

```
proot --link2symlink -0 --rootfs=<rootfs> --bind=/proc --bind=/dev \
      --bind=/sys --bind=/dev/urandom --bind=<data>:/data \
      --bind=<tmp>:/tmp --cwd=/root /bin/sh -lc 'openclaw gateway'
```

- `--link2symlink` — necesario para que Alpine funcione en filesystems Android restrictivos (Samsung Knox).
- `-0` — fake root sin activar restricciones SELinux extra (en lugar de `--change-id=0:0`).
- `PROOT_NO_SECCOMP=1` — desactiva seccomp para compatibilidad con el kernel de Android.

---

## ProcessSupervisor

`ProcessSupervisor` es el singleton que centraliza la gestión de todos los procesos del sistema, incluyendo el gateway:

```kotlin
object ProcessSupervisor {
    // Timeouts
    const val DEFAULT_TIMEOUT_MS = 10 * 60 * 1000L  // 10 min
    const val QUICK_TIMEOUT_MS  = 30_000L            // 30 s
    
    suspend fun execute(
        command: List<String>,
        env: Map<String, String> = emptyMap(),
        tag: String = "unknown",
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        onLine: ((String) -> Unit)? = null
    ): Int
    
    fun canRestart(tag: String): Boolean   // Máx 3 reinicios en 5 min
    fun kill(tag: String): Boolean          // Mata proceso por tag
    fun killAll(): Int                      // Mata todos los procesos
    fun getStats(): String                  // Diagnóstico de procesos activos
}
```

**Tiempos de timeout:**

| Contexto | Timeout |
| --- | --- |
| Comandos del gateway (ej. `openclaw gateway`) | 10 minutos |
| Health-check del gateway | 5 segundos |
| Comandos rápidos (version checks) | 30 segundos |

### Cleanup forzoso

En caso de timeout, `ProcessSupervisor` garantiza:

1. `destroyForcibly()` — mata el proceso con `Process.destroyForcibly()` (SIGKILL).
2. `waitFor(5, TimeUnit.SECONDS)` — espera confirmación de muerte.
3. `destroyForcibly()` adicional si sigue vivo — fuerza la limpieza.

---

## Variables de entorno

El proceso se inicia con un entorno controlado:

| Variable | Valor / Función |
| --- | --- |
| `PATH` | Binarios del Alpine (`/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin`). |
| `HOME` | `/root` (dentro del rootfs Alpine). |
| `TMPDIR` | `/data/home/.openclaw/tmp` (bind mount de `home/.openclaw/tmp`). |
| `OPENCLAW_HOME` | `/data/home/.openclaw` (bind mount de `homeDir/.openclaw`). |
| `OPENCLAW_DASHBOARD_TOKEN` | Token dinámico para autenticar el dashboard. |
| `TERM` | `xterm-256color` |
| `COLORTERM` | `truecolor` |
| `LANG` / `LC_ALL` | `en_US.UTF-8` |
| `PROOT_TMP_DIR` | Directorio temporal de proot en `cacheDir`. |
| `PROOT_NO_SECCOMP` | `1` — desactiva seccomp para kernels Android restrictivos. |
| `SSL_CERT_FILE` | `/etc/ssl/certs/ca-certificates.crt` (certificados de Alpine). |
| `npm_config_cache` | `/tmp/npm-cache` |

**Nota:** Ya no se necesita `LD_LIBRARY_PATH`, `LD_PRELOAD`, ni `OA_GLIBC`. El gateway corre dentro del Alpine Linux que provee su propia glibc.

---

## Health-check y límite de reinicios

El servicio monitorea constantemente:

1. **Supervisión**: verifica si el proceso de Node.js sigue vivo (`ProcessSupervisor.execute()`).
2. **Health-check**: polling cada 10 s contra `/health` con timeout de 5 segundos.
3. **Límite de reinicios**: `ProcessSupervisor.canRestart("gateway")` permite máximo **3 reinicios en una ventana de 5 minutos**.
4. **Si se excede el límite**: el servicio se marca como `FAILED` y se notifica al usuario mediante una notificación persistente. No se reintenta automáticamente.
5. **Uptime tracking**: registra el tiempo de actividad en segundos.

```kotlin
// Comportamiento ante caídas
if (ProcessSupervisor.canRestart("gateway")) {
    // Reintentar con backoff de 3s
    launch(Dispatchers.IO) { launchGateway() }
} else {
    // Límite excedido — marcar como FAILED
    updateState(GatewayState.FAILED)
    showNotification("Gateway detenido: demasiados reinicios")
}
```

---

## Throttling de logs

Para evitar saturar el WebView con eventos de log, se implementa **throttling** en todos los puntos de emisión:

```kotlin
fun throttledLog(tag: String, message: String, force: Boolean = false): Boolean {
    val now = System.currentTimeMillis()
    if (force || now - lastLogTime >= 50) {
        if (logSkipCount.get() > 0) {
            emitLog("[$tag] [...${logSkipCount.get()} líneas suprimidas]")
            logSkipCount.set(0)
        }
        emitLog("[$tag] $message")
        lastLogTime = now
        return true
    }
    logSkipCount.incrementAndGet()
    return false
}
```

- **50ms mínimo** entre emisiones de log.
- Las líneas en exceso se acumulan y resumen como `"[...N líneas suprimidas]"`.
- Eventos de fase (start/ok/error/skip) se emiten **forzosamente** (`force = true`).
- El contador `logSkipCount` usa `AtomicInteger` para ser **thread-safe**.

---

## Logs del gateway

El servicio captura y gestiona los logs del gateway:

- **Redacción de tokens**: los tokens sensibles se eliminan automáticamente.
- **Persistencia**: se guardan en almacenamiento interno.
- **Throttling**: las líneas de log se emiten respetando la tasa de 50ms.
- **Acceso vía bridge**:
  - `getGatewayLogs()` — últimas 200 líneas con nivel (`info`, `warn`, `error`, `debug`) y timestamp.
  - `clearGatewayLogs()` — limpia todos los logs.
- **Niveles**: se infieren del contenido del mensaje.

---

## Uptime

- `getGatewayUptime()` devuelve el tiempo en segundos desde el arranque.
- Si el gateway no está activo, devuelve `0`.
- La notificación muestra el uptime formateado (`1h 30m`, `25m 10s`).

---

## Token de autenticación

En cada inicio, el servicio genera un `dashboardToken` único (**UUID + timestamp**):

- Se inyecta al proceso Node.js vía variable de entorno.
- Se expone al frontend React vía bridge.
- **Nunca** se persiste a disco — evita robos de sesión.
- Los logs lo **redactan automáticamente** para que no aparezca en capturas.
