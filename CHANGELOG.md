# Historial de cambios

Todos los cambios relevantes de este proyecto se documentan en este archivo.

El formato sigue [Keep a Changelog](https://keepachangelog.com/) y el proyecto se adhiere a [Semantic Versioning](https://semver.org/).

---

## Índice

- [App v0.6.0](#app-v060---2026-05-30)
- [App v0.5.0](#app-v050---2026-05-08)
- [Script v1.0.27](#script-v1027---2026-04-13)
- [Script v1.0.26](#script-v1026---2026-04-12)
- [Script v1.0.25](#script-v1025---2026-04-11)
- [Script v1.0.24](#script-v1024---2026-04-11)
- [Script v1.0.23](#script-v1023---2026-04-11)
- [Script v1.0.22](#script-v1022---2026-04-10)
- [Script v1.0.21](#script-v1021---2026-04-07)
- [Script v1.0.20](#script-v1020---2026-04-06)
- [Script v1.0.19](#script-v1019---2026-04-06)
- [Script v1.0.18](#script-v1018---2026-04-04)
- [Script v1.0.17](#script-v1017---2026-04-03)
- [Script v1.0.16](#script-v1016---2026-04-02)
- [Script v1.0.15](#script-v1015---2026-04-01)
- [Script v1.0.14](#script-v1014---2026-04-01)
- [Script v1.0.13](#script-v1013---2026-03-31)
- [App v0.4.0 / Script v1.0.12](#app-v040--script-v1012---2026-03-30)
- [v1.0.6](#106---2026-03-10)
- [v1.0.5](#105---2026-03-06)
- [v1.0.4](#104---2025-12-15)
- [v1.0.3](#103---2025-11-20)
- [v1.0.2](#102---2025-10-15)
- [v1.0.1](#101---2025-09-01)
- [v1.0.0](#100---2025-08-15)

---

## [App v0.6.0] - 2026-05-30

### Añadido

- **Instalador modular en 3 grupos**: se refactorizó `OpenClawInstaller` en 3 grupos independientes:
  - **Grupo 1 (Base)**: `BaseInstallScript` + `BaseEnvironmentInstaller` — Alpine rootfs, directorios base, sanity check.
  - **Grupo 2 (Frameworks)**: `FrameworkInstallScript` + `FrameworkInstaller` — Node.js, npm, pnpm, OpenClaw.
  - **Grupo 3 (Plataformas)**: `PlatformInstallScript` + `PlatformPlugin` + `OpenClawPlugin` — plataformas OpenClaw opcionales.
  - `PlatformRegistry` para gestionar el catálogo de plataformas.
  - `InstallationOrchestrator` para coordinar la ejecución secuencial de los 3 grupos.
- **ProcessSupervisor (`installer/ProcessSupervisor.kt`)**: singleton que centraliza la gestión de procesos:
  - `execute(command, timeout, tag)` con timeout (10 min por defecto) y cleanup forzoso de zombies (`destroyForcibly` + `waitFor(5s)`).
  - `canRestart(tag)` con límite de 3 reinicios en ventana de 5 minutos.
  - `throttledLog(tag, msg)` con tasa de 50ms y contador thread-safe (`AtomicInteger`).
- **Terminal multi-sesión**: `OpenClawTerminalManager` soporta hasta **4 sesiones PTY simultáneas**:
  - `SessionInfo` con UUID, label, timestamp, estado.
  - `createSession()`, `switchSession()`, `closeSession()`, `closeAllSessions()`.
  - Cierre automático de la sesión más antigua al alcanzar el límite.
  - API estática en `TerminalActivity.Companion` accesible desde `TerminalBridge`.
  - Menú contextual en la UI: Nueva sesión, Cerrar, Cerrar todas.
- **GatewayService**: límite de reinicios real usando `ProcessSupervisor.canRestart()`. Si se excede (3 en 5 min), servicio se marca como `FAILED`.
- **SetupBridge**: throttling de eventos de progreso (máx 1 cada 50ms). Líneas intermedias se resumen como `"[...N líneas suprimidas]"`.
- **Frontend**: nuevos componentes para el instalador modular:
  - `GroupCard.tsx` — tarjeta de grupo con barra de progreso y fases.
  - `PhaseList.tsx` — lista de fases con iconos de estado (pendiente, activo, completado, error).
  - `GroupProgressBar.tsx` — barra de progreso animada.
  - `LogViewer.tsx` — visor de logs en vivo estilo terminal.
  - `PlatformSelector.tsx` — selector de plataformas con confirmación de skip.
- **Wizard de Setup de 3 pasos** (`Setup.tsx` refactorizado):
  - Paso 0: Instalación (GroupCard para Grupo 1 + Grupo 2 con logs en vivo).
  - Paso 1: Selección de plataformas (PlatformSelector para Grupo 3, opcional).
  - Paso 2: Pantalla de finalización con resumen.
- **Tipos compartidos**: `installer/types.ts` con `GroupStatus`, `PhaseInfo`, `PhaseStateLabel`, `InstallProgressEvent`.
- **Hook `usePlatforms.ts`**: gestión de estado de plataformas del Grupo 3.
- **Bridge TypeScript**: añadidos métodos `getGroup1Status`, `getGroup2Status`, `getGroup3Status`, `getAllGroupsStatus` en `lib/bridge.ts`.
- **OpenClawLogger**: `appContext` cambiado de `private` a `internal` para acceso desde `ProcessSupervisor`.

### Cambiado

- `InstallationCard.tsx` refactorizada para mostrar solo el Grupo 3 (Plataformas) en el dashboard.
- `OpenClawProot.runInProot()` ahora usa `withTimeout(10 min)` para evitar procesos colgados, con cleanup zombie en bloque `finally`.
- `TerminalBridge.runCommand()` ahora usa `ProcessSupervisor.execute()` para procesos asíncronos.
- Eliminada reflection en `OpenClawTerminalActivity.onSessionFinished()` — reemplazada por método público `markSessionRunning()`.
- `OpenClawTerminalActivity.getSessionList()` expuesto como API estática.
- Corregido leak de corrutina en `ProcessSupervisor.execute()` — anidado en `coroutineScope { }` para cancelación correcta de hijos.
- Eliminado código muerto (`SessionInfo` data class duplicada en `TerminalBridge`).
- Eliminada llamada redundante a `proc.exitValue()` después de `waitFor()` en `OpenClawProot.runInProot()`.

### Documentación

- Actualizados todos los README y documentación técnica para reflejar la nueva arquitectura modular:
  - `README.md`, `android/README.md` — arquitectura modular y multi-sesión.
  - `android/docs/ARQUITECTURA.md` — 3 grupos, ProcessSupervisor, multi-sesión.
  - `android/docs/INSTALACION.md` — flujo 3 grupos con wizard.
  - `android/docs/TERMINAL.md` — multi-sesión (4 sesiones).
  - `android/docs/BRIDGE.md` — nuevos métodos group1/2/3, getTerminalSessions.
  - `android/docs/GATEWAY.md` — ProcessSupervisor, restart limit, throttledLog.
  - `android/docs/REACT_FRONTEND.md` — GroupCard, PhaseList, PlatformSelector, wizard 3 pasos.
  - `android/docs/REGLAS_CRITICAS.md` — 2 nuevas reglas (ProcessSupervisor, throttledLog).
  - `docs/DOCUMENTACION_TECNICA.md` — arquitectura completa actualizada.
  - `docs/AGENTS.md` — nuevas carpetas installer/ y reglas actualizadas.
  - `CHANGELOG.md` — esta entrada.

---

## [App v0.5.0] - 2026-05-08

### Añadido
- **Terminal interactivo autocontenido**: implementación completa de terminal usando las librerías oficiales de Termux (`terminal-emulator` y `terminal-view` v0.119.0).
  - Shell funcional con `/system/bin/sh` (no requiere la app Termux instalada).
  - Soporte para comandos básicos: `ls`, `cd`, `pwd`, `echo`, `cat`, `mkdir`, etc.
  - Entrada de teclado completa (físico y virtual).
  - Scroll táctil y selección de texto.
  - Configuración de colores ANSI y tamaño de fuente.
  - Manejo completo del ciclo de vida (`TerminalSession`, `TerminalView`).
  - `TerminalActivity.kt`: actividad principal del terminal interactivo.
  - Soporte para gestos de zoom y selección de texto.
- **Documentación actualizada**: `README.md` y `DOCUMENTACION_TECNICA.md` con detalles del terminal.

### Cambiado
- Actualizar `build.gradle.kts` con dependencias de Termux desde JitPack.
- Registrar `TerminalActivity` en `AndroidManifest.xml`.
- Crear layout `activity_terminal.xml` con `TerminalView`.

---

## [Script v1.0.27] - 2026-04-13

### Corregido
- `oa --update` mostraba un error de sintaxis tras la auto-actualización — el proceso shell en ejecución seguía leyendo el archivo `oa` ya reemplazado, provocando un error de parsing en la línea 240. Se añadió `exit 0` después de la actualización para evitarlo ([#110](https://github.com/desarrollo032/openclaw-android/issues/110)).

---

## [Script v1.0.26] - 2026-04-12

### Cambiado
- Migración de Codex CLI desde `@openai/codex` (upstream) a `@mmmbuto/codex-cli-termux` (fork DioNanos/codex-termux, optimizado para Termux). El paquete upstream incluye un binario musl estático cuyo resolver DNS hardcodea `/etc/resolv.conf` (archivo que no existe en Android), provocando conexiones inestables. El fork compila como binario Bionic dinámico que usa el stack DNS nativo de Android, resolviendo el patrón `Stream disconnected` / `error sending request` reportado por usuarios detrás de proxies. El comando CLI (`codex`) no cambia ([#108](https://github.com/desarrollo032/openclaw-android/issues/108)).

### Corregido
- El launcher de Codex CLI fallaba bajo el namespace `com.openclaw.android` — el symlink `$PREFIX/bin/codex` creado por npm apunta a una cadena de launchers JS que calcula mal las rutas bajo el namespace no estándar de la app Android. Se reemplaza el symlink por un wrapper bash que setea `LD_LIBRARY_PATH` y hace `exec` directo a `codex.bin`, siguiendo el mismo patrón que el wrapper del CLI de openclaw. Aplicado a todos los flujos de entrega (App Install, Termux Install, Update) vía hook de npm wrapper y creación inline post-install ([#108](https://github.com/desarrollo032/openclaw-android/issues/108)).

---