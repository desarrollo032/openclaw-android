# Revisión y Optimización del Proyecto Android - OpenClaw

> **Fecha:** Mayo 2026 (Arquitectura modular 3 grupos + ProcessSupervisor + multi-sesión)
> **Alcance:** Carpeta `android/` completa

---

## Índice

1. [Migración proot + Alpine](#1-migración-proot--alpine)
2. [Arquitectura modular 3 grupos](#2-arquitectura-modular-3-grupos)
3. [ProcessSupervisor](#3-processsupervisor)
4. [Terminal multi-sesión](#4-terminal-multi-sesión)
5. [Gateway Service optimizado](#5-gateway-service-optimizado)
6. [Limpieza de Código Muerto y Duplicación](#6-limpieza-de-código-muerto-y-duplicación)
7. [Refactorización de Calidad](#7-refactorización-de-calidad)
8. [Optimizaciones de Rendimiento](#8-optimizaciones-de-rendimiento)
9. [Recomendaciones Finales](#9-recomendaciones-finales)

---

## 1. Migración proot + Alpine

**Estado:** ✅ COMPLETADA

OpenClaw Android migró de un sistema basado en `payload-v2.tar.xz` + `glibc` + `libnode.so` a un contenedor **proot + Alpine Linux**.

### Cambios principales

| Antes (legacy) | Ahora (proot + Alpine) |
|---|---|
| `payload-v2.tar.xz` (Node.js + glibc empaquetados) | Alpine rootfs + `apk add nodejs` |
| `libnode.so` / `libldlinux.so` en nativeLibraryDir | Node.js nativo de Alpine (`/usr/bin/node`) |
| `LD_PRELOAD` / `LD_LIBRARY_PATH` | Sin variables especiales |
| W^X bypass con linker dinámico | Sin restricciones (proot traduce syscalls) |
| `getPayloadDir()` / `KEY_PAYLOAD_INSTALLED` | Alpine en `getDir("alpine", ...)` |
| Campos `payloadReady` / `payloadAvailable` | Campos `alpineReady` / `alpineAvailable` |

---

## 2. Arquitectura modular 3 grupos

**Estado:** ✅ COMPLETADA

`OpenClawInstaller` se refactorizó en 3 grupos independientes orquestados por `InstallationOrchestrator`:

### Grupo 1 — Base (`BaseInstallScript`, `BaseEnvironmentInstaller`)

- Verificación de espacio y red.
- Descarga y extracción de Alpine rootfs.
- Creación de directorios base.
- Sanity check con proot.

### Grupo 2 — Frameworks (`FrameworkInstallScript`, `FrameworkInstaller`)

- Instalación de Node.js + npm via `apk add`.
- Instalación de pnpm.
- Instalación de OpenClaw.
- Configuración de entorno y verificación.

### Grupo 3 — Plataformas (`PlatformInstallScript`, `PlatformPlugin`, `OpenClawPlugin`, `PlatformRegistry`)

- Catálogo de plataformas gestionado por `PlatformRegistry`.
- Instalación opcional via commandos OpenClaw.
- Integración con selector UI React.

### InstallationOrchestrator

Coordina la ejecución secuencial de los 3 grupos, emitiendo progreso y detectando fallos.

---

## 3. ProcessSupervisor

**Estado:** ✅ AÑADIDO

`ProcessSupervisor` es un singleton que centraliza la gestión de procesos:

| Función | Beneficio |
|---|---|
| `execute(command, timeout, tag)` | Timeout configurable (10 min por defecto), cleanup zombie forzoso (`destroyForcibly` + `waitFor(5s)`). |
| `canRestart(tag)` | Máx 3 reinicios en ventana de 5 min. Previene bucles infinitos de reinicio. |
| `kill(tag)` / `killAll()` | Permite matar procesos por tag o limpiar todos. |
| `throttledLog(tag, msg)` | Log thread-safe con tasa de 50ms. Líneas intermedias se resumen. |
| `getStats()` | Diagnóstico de procesos activos para debugging. |

### Ubicación

```
android/app/src/main/java/com/openclaw/android/installer/ProcessSupervisor.kt
```

---

## 4. Terminal multi-sesión

**Estado:** ✅ AÑADIDO

`OpenClawTerminalManager` soporta hasta **4 sesiones PTY simultáneas**:

- `SessionInfo` con UUID, label, createdAt, isRunning.
- `createSession(label, command?)` — crea sesión, cierra la más antigua si se alcanza el límite.
- `switchSession(id)` / `closeSession(id)` / `closeAllSessions()`.
- API estática en `TerminalActivity.Companion` accesible desde `TerminalBridge`.
- Menú contextual en UI (Nueva sesión, Cerrar, Cerrar todas).

---

## 5. Gateway Service optimizado

**Estado:** ✅ OPTIMIZADO

- **Límite de reinicios**: usa `ProcessSupervisor.canRestart("gateway")` — máximo 3 en 5 minutos.
- **Si se excede**: servicio se marca como `FAILED` y se notifica al usuario.
- **Health-check**: timeout de 5 segundos.
- **Logs con throttling**: máximo 1 línea cada 50ms.

---

## 6. Limpieza de Código Muerto y Duplicación

### 6.1 ✅ build.gradle.kts - `viewBinding` duplicado

**Estado:** ✅ Corregido. Se mantiene una sola declaración.

### 6.2 ✅ AndroidBridge.kt - Métodos legacy eliminados

**Estado:** ✅ Completado.

### 6.3 ✅ OpenClawDashboardActivity.kt - Código no usado

**Estado:** ✅ Eliminado.

### 6.4 ✅ Código duplicado en ProcessSupervisor

**Estado:** ✅ Se eliminó `SessionInfo` data class duplicada en `TerminalBridge`.

### 6.5 ✅ OpenClawProot.kt - `exitValue()` redundante

**Estado:** ✅ Eliminada llamada redundante a `proc.exitValue()` después de `waitFor()`.

### 6.6 ⚠️ AndroidManifest.xml - Permiso no utilizado

**Estado:** ❌ Pendiente. `READ_MEDIA_IMAGES` no es necesario.

### 6.7 ⚠️ settings.gradle.kts - JitPack no usado

**Estado:** ❌ Pendiente. `jitpack.io` no tiene dependencias.

### 6.8 ⚠️ styles.xml - Estilos huérfanos

**Estado:** ❌ Pendiente. `ExtraKeyButton` y `SessionTabClose` no referenciados.

### 6.9 ⚠️ strings.xml - Strings no referenciados

**Estado:** ❌ Pendiente. Varios strings no se usan.

---

## 7. Refactorización de Calidad

### 7.1 ✅ OpenClawInstaller.kt - Código duplicado

**Estado:** ✅ La migración a proot + modular simplificó el instalador. Ahora el flujo está organizado en 3 grupos con orchestrator.

### 7.2 ✅ TerminalBridge.kt - Reflection eliminada

**Estado:** ✅ Se eliminó el acceso por reflection a `sessions` en `OpenClawTerminalManager`. Reemplazado por método público `markSessionRunning()`.

### 7.3 ⚠️ OpenClawExtensions.kt - Permisos duplicados

**Estado:** ❌ Pendiente. La lógica de permisos sigue duplicada entre `extractTarXzFromStream()` y `extractTarGzFromStream()`.

### 7.4 ✅ OpenClawGatewayService.kt - Uptime unificado

**Estado:** ✅ Ahora usa `ProcessSupervisor` para gestión centralizada.

### 7.5 ⚠️ OpenClawTerminalActivity.kt - Colores hardcodeados

**Estado:** ❌ Pendiente. ~15 colores siguen como strings hex en lugar de `@color/...`.

### 7.6 ✅ OpenClawLogger.kt - appContext accesible

**Estado:** ✅ Cambiado de `private` a `internal` para acceso desde `ProcessSupervisor`.

---

## 8. Optimizaciones de Rendimiento

### A. ✅ ProcessSupervisor - Coroutine leak corregido

**Estado:** ✅ El lector de stdout en `execute()` ahora se anida en `coroutineScope { }` para cancelación correcta.

### B. ✅ Throttling de logs

**Estado:** ✅ Logs de instalación y gateway con tasa máxima de 50ms. `AtomicInteger` thread-safe.

### C. ⚠️ android:largeHeap

**Estado:** ❌ Pendiente. Agregar `android:largeHeap="true"` al manifest.

### D. ⚠️ Flags de compilación

**Estado:** ❌ Pendiente. Optimizar `gradle.properties` para compilación más rápida.---

## 9. Recomendaciones Finales

### Prioridad Alta

1. ✅ Migración proot + Alpine completada
2. ✅ Arquitectura modular 3 grupos completada
3. ✅ ProcessSupervisor añadido (timeouts, cleanup zombie, restart limits)
4. ✅ Terminal multi-sesión (hasta 4 sesiones)
5. ✅ Gateway Service con límite de reinicios
6. ✅ Throttling de logs implementado
7. ✅ Reflection eliminada de TerminalActivity
8. ⚠️ `READ_MEDIA_IMAGES` pendiente

### Prioridad Media

1. ❌ Extraer lógica de permisos duplicada
2. ❌ Migrar colores hardcodeados a recursos

### Prioridad Baja (Deuda Técnica)

1. ❌ Dividir AndroidBridge en módulos
2. ❌ Migrar TerminalActivity a XML
3. ❌ Actualizar AGP/Kotlin/Gradle
4. ❌ `android:largeHeap` en manifest

---

*Documento generado por Codebuff AI, actualizado post-migración arquitectura modular.*
