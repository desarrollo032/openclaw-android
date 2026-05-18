# Reglas críticas de desarrollo

Reglas **innegociables** para mantener la estabilidad y compatibilidad de OpenClaw Android.

---

## Índice

- [Regla 1 — `ProcessBuilder`](#regla-1--processbuilder)
- [Regla 2 — Captura de logs (stdout/stderr)](#regla-2--captura-de-logs-stdoutstderr)
- [Regla 3 — Compresión de assets](#regla-3--compresión-de-assets)
- [Regla 4 — Tipos en el bridge](#regla-4--tipos-en-el-bridge)
- [Regla 5 — Operaciones de E/S y hilos](#regla-5--operaciones-de-es-y-hilos)
- [Regla 6 — Ejecución de proot](#regla-6--ejecución-de-proot)
- [Regla 7 — ProcessSupervisor para procesos largos](#regla-7--processsupervisor-para-procesos-largos)
- [Regla 8 — Throttling de logs](#regla-8--throttling-de-logs)

---

## Regla 1 — `ProcessBuilder`

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** usar `ProcessBuilder` en lugar de `Runtime.exec()`.
- **Por qué:** permite control total sobre variables de entorno, directorio de trabajo y redirección de errores.
- **Consecuencia de violarlo:** procesos zombi o falta de acceso a variables críticas como `PATH`.

---

## Regla 2 — Captura de logs (stdout/stderr)

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** consumir activamente los streams de salida de los procesos lanzados.
- **Por qué:** si el buffer de salida se llena y nadie lo lee, el proceso entra en **deadlock**.
- **Consecuencia:** el gateway se "congela" aleatoriamente.

---

## Regla 3 — Compresión de assets

- **Estado:** ❌ NUNCA.
- **Qué hacer:** incluir las extensiones `.xz` y `.gz` en la lista `noCompress` de Gradle.
- **Por qué:** si Android comprime estos archivos dentro del APK, la descompresión fallará o será extremadamente lenta.
- **Consecuencia:** errores de "Corrupt Archive" durante la instalación.

---

## Regla 4 — Tipos en el bridge

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** usar solo `String`, `Int` o `Boolean` como parámetros y retornos. Para datos complejos, **JSON String**.
- **Por qué:** `JavascriptInterface` tiene limitaciones severas con objetos complejos de Java/Kotlin.
- **Consecuencia:** errores silenciosos o valores `undefined` en el frontend.

---

## Regla 5 — Operaciones de E/S y hilos

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** usar `Dispatchers.IO` (corutinas) para cualquier operación de disco o red.
- **Por qué:** realizar estas tareas en el Main Thread provoca errores de `Application Not Responding` (ANR).
- **Consecuencia:** Android mata la aplicación por falta de respuesta.

---

## Regla 6 — Ejecución de proot

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** ejecutar proot desde `nativeLibraryDir` (único directorio ejecutable en Android 12+).
- **Por qué:** Android bloquea ejecución en `filesDir`, `cacheDir` — el binario `libproot.so` (o proot estático) debe estar en `nativeLibraryDir`.
- **Consecuencia:** `Permission denied` al ejecutar proot.

---

## Regla 7 — ProcessSupervisor para procesos largos

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** usar `ProcessSupervisor.execute()` para cualquier proceso que pueda durar más de 5 segundos, especialmente:
  - Instalación de Alpine y Node.js.
  - Gateway de OpenClaw.
  - Comandos asíncronos del bridge (`runCommandAsync`).
- **Por qué:** `ProcessSupervisor` maneja automáticamente:
  - **Timeout** con `withTimeout(timeoutMs)` — evita procesos colgados para siempre.
  - **Cleanup zombie** — `destroyForcibly()` + `waitFor(5s)` en bloque `finally`.
  - **Límite de reinicios** — `canRestart()` con máx 3 en 5 minutos.
  - **Thread-safe** — `AtomicInteger` para contadores, `ConcurrentHashMap` para procesos activos.
- **Consecuencia de violarlo:** procesos zombi, consumo de memoria, gateway fallido sin recuperación.

### Timeouts configurados

| Contexto | Timeout | Dónde se define |
| --- | --- | --- |
| Comandos largos (npm install, alpine install) | 10 min | `DEFAULT_TIMEOUT_MS` |
| Comandos rápidos (--version, health-check) | 30 s | `QUICK_TIMEOUT_MS` |
| Health-check del gateway | 5 s | Definido en GatewayService |

```kotlin
// ✅ CORRECTO
ProcessSupervisor.execute(
    command = listOf("proot", "--rootfs=...", "/bin/sh", "-c", "npm install"),
    tag = "npm-install",
    timeoutMs = 10 * 60 * 1000L
)

// ❌ INCORRECTO — sin timeout ni cleanup
ProcessBuilder("proot", "--rootfs=...", "/bin/sh", "-c", "npm install")
    .start()
    .waitFor()
```

---

## Regla 8 — Throttling de logs

- **Estado:** ✅ SIEMPRE.
- **Qué hacer:** usar `ProcessSupervisor.throttledLog()` o `SetupBridge` con throttling para emitir eventos de log al WebView.
- **Por qué:** si se emiten cientos de líneas de log por segundo (ej. `npm install` con salida verbosa), el WebView se satura y la UI se vuelve inusable.
- **Consecuencia:** UI congelada, pérdida de eventos, renderizado lento.

### Implementación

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

- **Tasa máxima:** 1 línea cada 50ms (~20 líneas/segundo).
- **Líneas intermedias:** se acumulan y resumen como `"[...N suprimidas]"`.
- **Eventos importantes:** los eventos de fase (start/ok/error/skip) se emiten **forzosamente** con `force = true`.
- **Thread-safety:** usa `AtomicInteger` para el contador de saltos.

**Nota:** la función `throttledLog` ya no usa métodos deprecados — los contadores son thread-safe y no hay llamadas obsoletas a `OpenClawLogger.init()`.
