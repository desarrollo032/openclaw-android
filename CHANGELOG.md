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
- [v1.0.6](#v106---2026-03-10)
- [v1.0.5](#v105---2026-03-06)
- [v1.0.4](#v104---2025-12-15)
- [v1.0.3](#v103---2025-11-20)
- [v1.0.2](#v102---2025-10-15)
- [v1.0.1](#v101---2025-09-01)
- [v1.0.0](#v100---2025-08-15)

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

## [Script v1.0.25] - 2026-04-11

### Corregido
- `bad interpreter: Permission denied` al ejecutar herramientas CLI instaladas globalmente con npm (codex, claude, clawdhub, etc.) directamente desde la shell en Android/Termux.
- Causa raíz: el shebang `#!/usr/bin/env node` en los archivos `.js` de entrada, que Android no puede resolver.
- **Solución en dos capas:**
  1. El hook wrapper de npm reescribe automáticamente los shebangs después de cada `npm install -g`.
  2. Defensa en profundidad en los scripts de instalación/actualización para capturar casos que escapen a la primera capa.

---

## [Script v1.0.24] - 2026-04-11

### Corregido
- **Contaminación del `~/.npmrc`**: `post-setup.sh` ya no sobrescribe permanentemente el registro npm del usuario. Se usa `NPM_CONFIG_REGISTRY` (alcance de sesión) y se guarda el registro en `~/.openclaw-android/.npm-registry`, re-exportándolo vía `~/.bashrc`.
- **Consistencia en detección de registro npm**: Normalizada la configuración del registro en las tres vías de instalación (App Install, Termux Install, Update).

---

## [Script v1.0.23] - 2026-04-11

### Corregido
- **Preservación de `~/.gitconfig`**: El post-setup ya no sobrescribe la configuración Git del usuario (nombre, email, alias). Ahora usa `git config --global` solo para `http.sslCAInfo` y `url.https://github.com/.insteadOf`, manteniendo intactas las configuraciones existentes ([#107](https://github.com/desarrollo032/openclaw-android/issues/107)).

---

## [Script v1.0.22] - 2026-04-10

### Añadido
- **Auto-wrapping de binarios ELF**: Detecta binarios glibc vía `PT_INTERP` y los redirige a través de `ld.so`, permitiendo ejecutar binarios nativos instalados por `npx` en Android.
- **Resolución de shebang**: Maneja scripts `#!/usr/bin/env` sin `libtermux-exec.so`, resolviendo intérpretes desde `PATH` en JavaScript.
- **Interceptación de invocaciones shell**: Detecta patrones `spawn('sh', ['-c', 'cmd'])` de npm/npx y resuelve comandos directamente.
- **Deploy de librerías glibc**: Añade `libcap.so.2` para soporte de binarios nativos de terceros.
- **Atajo DNS para localhost**: Retorna `127.0.0.1` inmediatamente para resoluciones localhost.
- **Hosts file management**: Crea `$PREFIX/glibc/etc/hosts` si falta para asegurar resolución `getaddrinfo`.

### Cambiado
- Deshabilitada la restauración de `LD_PRELOAD` en `glibc-compat.js` para prevenir crashes en procesos hijo glibc causados por reinyección de `libtermux-exec.so`.
- La shell Termux se usa consistentemente para `exec`/`execSync` en todas las versiones Android.

---

## [Script v1.0.21] - 2026-04-07

### Corregido
- `oa --backup`: Corregido error "unbound variable" (`tmpdir`) que causaba salida con código 1 por una variable local fuera de scope en un `trap`.
- **Soporte non-TTY**: `oa --backup`, `oa --restore` y `ask_yn` ahora fallbackean a `stdin` cuando `/dev/tty` no está disponible (ej. pipes SSH no interactivos).

---

## [Script v1.0.20] - 2026-04-06

### Corregido
- **Restauración de dependencias**: Bloqueo por el build nativo de `sharp` (falla en Termux). El script `postinstall-bundled-plugins.mjs` ahora se ejecuta con `npm_config_ignore_scripts=true` para saltar el build de `sharp` durante la instalación de dependencias del channel ([#92](https://github.com/desarrollo032/openclaw-android/issues/92)).
- **Lógica de restauración**: Cambiada la condición para saltar restauración cuando OpenClaw ya está en la última versión. Ahora verifica la presencia de `@buape/carbon` en lugar del flag `OPENCLAW_UPDATED`.

---

## [Script v1.0.19] - 2026-04-06

### Corregido
- Dependencias del channel faltantes tras install con `--ignore-scripts` — se reinstalan dentro del directorio del paquete openclaw para restaurar módulos opcionales como `@buape/carbon` y `grammy` ([#92](https://github.com/desarrollo032/openclaw-android/issues/92)).

---

## [Script v1.0.18] - 2026-04-04

### Corregido
- **Pathing issues**: Corregido `process.execPath` en `glibc-compat.js` (apuntaba a `bin/node`), causando fallos al spawnear procesos hijo en OpenClaw 4.2 ([#88](https://github.com/desarrollo032/openclaw-android/issues/88)).
- **Variables de entorno**: Añadida `_OA_WRAPPER_PATH` al wrapper de node para eliminar path guessing en `glibc-compat.js`.
- **Validación**: `verify-compat.sh` ahora valida comportamiento (ejecutabilidad) en lugar de paths ELF hardcodeados.
- **Script de instalación**: `install.sh` ahora incluye `$BIN_DIR` en el `$PATH` de la sesión para prevenir fallos de comandos node/npm.
- **Corrupción de symlinks**: Corregido error donde el wrapper npm seguía symlinks y corrompía `openclaw.mjs` durante la ejecución ([#89](https://github.com/desarrollo032/openclaw-android/issues/89)).

---

## [Script v1.0.17] - 2026-04-03

### Corregido
- **Falso positivo "glibc node wrapper not found"**: Resuelto en `verify-install.sh` y `status.sh` actualizando las referencias del directorio `node/bin/` (obsoleto) al correcto `bin/` ([#87](https://github.com/desarrollo032/openclaw-android/issues/87)).
- **Path drift**: Añadida constante `BIN_DIR` a `lib.sh` para prevenir inconsistencias futuras en paths de scripts de verificación.

---

## [Script v1.0.16] - 2026-04-02

### Corregido
- Auto-parcheo del wrapper del CLI openclaw tras `npm install/update -g openclaw` — previene la ruptura del shebang `/usr/bin/env` en Termux ([#86](https://github.com/desarrollo032/openclaw-android/issues/86)).
- Movidos los wrappers node/npm/npx a un directorio dedicado `bin/` que no es sobrescrito por npm.
- Corregida la creación faltante del wrapper `bin/node` en el path de reparación cuando ya estaba instalado.

---

## [Script v1.0.15] - 2026-04-01

### Corregido
- `dns.promises.lookup` no estaba parcheado en `glibc-compat.js`. La funcionalidad SSRF guard de `web_search` en OpenClaw usaba `node:dns/promises`, omitiendo el fix de DNS c-ares y causando errores `getaddrinfo EAI_AGAIN` en hosts sin archivo `resolv.conf` ([#83](https://github.com/desarrollo032/openclaw-android/issues/83)).

---

## [Script v1.0.14] - 2026-04-01

### Corregido
- Auto-desactivación de Bonjour/mDNS en runtime cuando solo se ve la interfaz loopback — Android/Termux no puede emitir multicast, provocando logs repetidos "Announcement failed as of socket errors!" del gateway ([#84](https://github.com/desarrollo032/openclaw-android/issues/84)).

---

## [Script v1.0.13] - 2026-03-31

### Añadido
- **Playwright support**: Añadido como herramienta de instalación opcional vía `oa --install`, que gestiona `playwright-core` y configura rutas Chromium y variables de entorno automáticamente.
- **Wrapper auto-patching**: Auto-parcheo del wrapper CLI openclaw tras instalaciones/actualizaciones globales (`npm install/update -g openclaw`) para prevenir ruptura del shebang en Termux ([#86](https://github.com/desarrollo032/openclaw-android/issues/86)).

### Cambiado
- **Dependencias actualizadas**: Gson 2.12.1 → 2.13.2, androidx.core:core-ktx 1.17.0 → 1.18.0, ktlint 14.1.0 → 14.2.0, Gradle 9.3.1 → 9.4.1, eslint 9.39.4 → 10.0.3, globals 16.5.0 → 17.4.0, eslint-plugin-react-refresh 0.4.24 → 0.5.2.
- **GitHub Actions actualizadas**: checkout v4 → v6, setup-node v4 → v6, setup-java v4 → v5, upload-artifact v4 → v7, download-artifact v4 → v8.

---

## [App v0.4.0 / Script v1.0.12] - 2026-03-30

### Añadido
- **App nativa (v0.4.0)**: Primera release funcional de la app nativa con proot + Alpine. Refactorización completa del instalador legacy basado en `payload-v2.tar.xz` a un sistema modular basado en proot + Alpine Linux.
- **Flujo de instalación**: Descarga de Alpine minirootfs, extracción con symlinks preservados, sanity check con proot.
- **Flujo de frameworks**: Instalación de Node.js + npm via `apk add`, instalación de pnpm y OpenClaw vía npm.
- **Gateway Service**: Servicio en foreground que ejecuta `openclaw gateway` dentro del contenedor proot.
- **Health-check con timeout**: Verificación periódica del gateway con timeout de 5 segundos.
- **Botón "Start/Stop" Gateway**: Control del gateway desde la UI React.
- **Bridge ampliado**: `getSetupStatus()`, `getInstallPhase()`, `installOpenClaw()`, `getGatewayStatus()`, `startGateway()`, `stopGateway()`.
- **Instalación con fases**: Progreso en vivo con fases numeradas y descripción textual.
- **Frontend Setup mejorado**: Botón "Reintentar" automático, vista de logs en vivo estilizada.
- **Frontend Dashboard**: Tarjeta de estado de instalación vs gateway.
- **Instalador resiliente**: Reintento de descarga ante fallos de red con timeout de 2 min.
- **Múltiples fuentes de descarga**: Fallback HTTP si HTTPS falla.
- **Wizard de setup**: Pantalla de bienvenida obligatoria antes de la instalación.

### Cambiado
- **OpenClawInstaller**: Refactorizado para soportar el nuevo flujo proot + Alpine. Eliminados métodos legacy (`installPayload`, `getPayloadDir`, `KEY_PAYLOAD_INSTALLED`).
- **OpenClawConstants**: Campos `payloadReady` → `alpineReady`, `payloadAvailable` → `alpineAvailable`.
- **SetupBridge**: Refactorizado para manejar el nuevo flujo de instalación con fases independientes.
- **InstallPhaseTracker**: Refactorizado como clase independiente para seguimiento de progreso de instalación.
- **Installer model**: Creados `InstallPhase`, `SetupPhase`, `InstallState`, `SetupStep` en `installer/model/`.
- **Layout del Setup**: Rediseñado con mejor espaciado y tipografía.

### Corregido
- Instalación en dispositivos Samsung Knox (solución `--link2symlink` + `-0`).
- Health-check falsos positivos con timeout robusto.
- Logs truncados en pantalla de instalación.

---

## [v1.0.6] - 2026-03-10

### Añadido
-   Nueva interfaz de lenguaje unificado con i18n.
-   Cache de dependencias del gateway.
-   Soporte para múltiples archivos de configuración en bridges.

### Cambiado
-   Optimización de tiempos de carga del gateway.
-   Mejora en la gestión de errores de red.

### Corregido
-   Error de timeout en conexiones lentas.
-   Problema de encoding en logs con caracteres especiales.

---

## [v1.0.5] - 2026-03-06

### Añadido
-   Soporte experimental para bridge de plugins externos.

### Cambiado
-   Refactorización del sistema de logging para mejor rendimiento.

### Corregido
-   Varios bugs de estabilidad en sesiones de terminal largas.

---

## [v1.0.4] - 2025-12-15

### Añadido
-   Integración inicial con el gateway OpenClaw.
-   Sistema de health-check básico.

### Cambiado
-   Mejora en la gestión de procesos en segundo plano.

### Corregido
-   Error de memoria en sesiones de terminal extendidas.

---

## [v1.0.3] - 2025-11-20

### Añadido
-   Soporte para múltiples bridges de comunicación.
-   Sistema de eventos para progreso de instalación.

### Cambiado
-   Refactorización del Bridge para soportar nuevos comandos.

### Corregido
-   Problemas de sincronización en la comunicación Kotlin ↔ WebView.

---

## [v1.0.2] - 2025-10-15

### Añadido
-   Implementación del terminal embebido con Termux libraries.
-   Soporte para entrada de teclado y scroll táctil.

### Cambiado
-   Migración del frontend a React con Vite.
-   Actualización del sistema de compilación.

### Corregido
-   Problemas de rendering en dispositivos con pantallas plegables.

---

## [v1.0.1] - 2025-09-01

### Añadido
-   Bridge de comunicación nativo con WebView.
-   Sistema básico de logging.

### Cambiado
-   Refactorización del `AndroidBridge` para mejor mantenibilidad.

### Corregido
-   Errores de permisos en Android 14+.

---

## [v1.0.0] - 2025-08-15

### Añadido
-   Release inicial de la app.
-   Instalación básica de payload OpenClaw.
-   Dashboard con estado de instalación.
-   Integración con WebView para UI React.
-   Servicio en foreground básico.
