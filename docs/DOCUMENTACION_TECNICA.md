# Documentación técnica — OpenClaw Android

> Última revisión: 2026-05-30 (arquitectura modular 3 grupos + ProcessSupervisor + multi-sesión)

Referencia técnica del runtime, bridge, gateway y pipeline de build de la app.

---

## Índice

- [Objetivo](#objetivo)
- [Componentes clave](#componentes-clave)
- [Instalación modular — 3 grupos](#instalación-modular--3-grupos)
- [ProcessSupervisor](#processsupervisor)
- [Terminal multi-sesión](#terminal-multi-sesión)
- [Gateway y ciclo de vida](#gateway-y-ciclo-de-vida)
- [Frontend y WebView](#frontend-y-webview)
- [Seguridad](#seguridad)
- [Build y automatización](#build-y-automatización)
- [Prácticas operativas recomendadas](#prácticas-operativas-recomendadas)
- [Referencias internas](#referencias-internas)

---

## Objetivo

Describir cómo **OpenClaw** se ejecuta de forma autónoma en Android usando **proot + Alpine Linux**:

- Bootstrap de Alpine + instalación de Node.js/npm (Grupo 1 + Grupo 2).
- Selección opcional de plataformas (Grupo 3).
- Bridge **Kotlin ↔ WebView** (`window.OpenClaw`).
- Servicio gateway en foreground dentro del contenedor proot.
- Pipeline de build (Gradle + Vite).

---

## Componentes clave

### Contenedor proot + Alpine

| Componente | Función |
| --- | --- |
| **proot** | Traductor de syscalls (chroot sin root). Corre desde `nativeLibraryDir`. |
| **Alpine Linux** | Distribución Linux mínima con `sh`, `apk`, Node.js, npm. |
| **Termux libs** | `terminal-emulator.aar` + `terminal-view.aar` para la terminal PTY (multi-sesión). |

### Arquitectura de instalación modular

| Grupo | Componentes | Función |
| --- | --- | --- |
| **Grupo 1 — Base** | `BaseInstallScript`, `BaseEnvironmentInstaller` | Alpine rootfs, directorios base, sanity check. |
| **Grupo 2 — Frameworks** | `FrameworkInstallScript`, `FrameworkInstaller` | Node.js, npm, pnpm, OpenClaw. |
| **Grupo 3 — Plataformas** | `PlatformInstallScript`, `PlatformPlugin`, `OpenClawPlugin` | Plataformas OpenClaw opcionales. |

**Orquestación:** `InstallationOrchestrator` coordina la ejecución secuencial de los 3 grupos, emitiendo progreso y detectando fallos.

### ProcessSupervisor

Singleton que centraliza la gestión de procesos:

| Función | Descripción |
| --- | --- |
| `execute(command, timeout, tag)` | Ejecuta comando con timeout (10 min por defecto) y cleanup zombie. |
| `canRestart(tag)` | Máx 3 reinicios en ventana de 5 minutos. |
| `kill(tag)` / `killAll()` | Matal procesos activos. |
| `throttledLog(tag, msg)` | Log con throttling (50ms entre emisiones, thread-safe). |

### Terminal multi-sesión

`OpenClawTerminalManager` soporta hasta **4 sesiones PTY simultáneas**:

- `createSession(label, command?)` — crea sesión con UUID único.
- `switchSession(id)` / `closeSession(id)` / `closeAllSessions()`.
- Al alcanzar el límite de 4, cierra automáticamente la más antigua.
- API estática accesible desde `TerminalBridge`.

### Bridge `window.OpenClaw`

Capa de interoperabilidad entre **React** y **Kotlin**. Expone:

- Estado de instalación y Alpine (incluyendo `getGroup1Status`, `getGroup2Status`, `getGroup3Status`, `getAllGroupsStatus`).
- Control del gateway.
- Ejecución de comandos (síncronos y asíncronos, supervisados por ProcessSupervisor).
- Gestión de sesiones terminal (hasta 4).
- Información del sistema y de la app.
- Gestión de herramientas y plataformas.

Detalle completo en [android/docs/BRIDGE.md](android/docs/BRIDGE.md).

---

## Instalación modular — 3 grupos

### Grupo 1 — Base (`BaseEnvironmentInstaller`)

Procesos:

1. Verificación de espacio (500+ MB libres).
2. Verificación de red y proot.
3. Descarga Alpine minirootfs ARM64 (con fallback HTTP).
4. Extracción con symlinks preservados.
5. Creación de directorios base (`/root`, `/tmp`, `/.l2s`).
6. Sanity check (`/bin/sh -c 'echo ok'` dentro de proot).

### Grupo 2 — Frameworks (`FrameworkInstaller`)

Procesos:

1. `apk add nodejs npm` — instala Node.js 20+ y npm.
2. `npm install -g pnpm` — instala pnpm.
3. `pnpm add -g openclaw@beta` — instala OpenClaw.
4. Configuración de `PATH`, `OPENCLAW_HOME`, `TERM`.
5. `openclaw onboard` — configuración inicial.
6. Verificación con `openclaw --version`.

### Grupo 3 — Plataformas (`PlatformPlugin`)

Procesos (opcional):

1. UI React muestra selector de plataformas.
2. `openclaw platforms install <id>` para cada seleccionada.
3. El usuario puede saltar este paso.

---

## ProcessSupervisor

### Ubicación

```
android/app/src/main/java/com/openclaw/android/installer/ProcessSupervisor.kt
```

### Timeouts

| Contexto | Timeout | Afecta a |
| --- | --- | --- |
| `DEFAULT_TIMEOUT_MS` | 10 min | `runInProot()`, instalación, comandos largos |
| `QUICK_TIMEOUT_MS` | 30 s | Health-check, version checks |
| Health-check gateway | 5 s | `GatewayService` |

### Cleanup zombie

```kotlin
finally {
    if (proc?.isAlive == true) {
        proc.destroyForcibly()      // SIGKILL
        proc.waitFor(5, TimeUnit.SECONDS)  // espera confirmación
        if (proc.isAlive) {
            proc.destroyForcibly()  // fuerza si aún vive
        }
    }
}
```

### Diagrama de flujo

```text
Proceso inicia
    │
    ▼
withTimeout(DEFAULT_TIMEOUT_MS) {
    coroutineScope {
        launch(Dispatchers.IO) {
            forEachLine { onLine(it) }  // lector de stdout
        }
        proccess.waitFor()              // espera proceso
    }
}
    │
    ├── Normal exit ──► devuelve exit code
    │
    └── TimeoutCancellationException ──► finally destroyForcibly()
                                         │
                                         ▼
                                    devuelve -1, log error
```

---

## Terminal multi-sesión

`OpenClawTerminalManager` gestiona las sesiones PTY:

```kotlin
data class SessionInfo(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
    var isRunning: Boolean = true
)
```

- **Hasta 4 sesiones simultáneas** (`MAX_SESSIONS = 4`).
- Implementación thread-safe con `ConcurrentHashMap`.
- Sesión más antigua se cierra automáticamente al alcanzar el límite.
- `TerminalActivity` expone API estática (`getSessionList`, `switchActiveSession`, etc.).
- Menú contextual en la UI: Nueva sesión, Cerrar, Cerrar todas.

---

## Gateway y ciclo de vida

- El gateway corre como **Foreground Service** en `127.0.0.1:18789`.
- Ejecuta `openclaw` **dentro del contenedor proot + Alpine**.
- Supervisión del proceso con **ProcessSupervisor**:
  - **Timeout** de 10 min con cleanup forzoso.
  - **Límite de reinicios**: máximo 3 en una ventana de 5 minutos.
  - Si se excede el límite, el servicio se marca como `FAILED`.
- **Health-check** cada 10 s contra `/health` con timeout de 5 s.
- **Throttling de logs**: máximo 1 línea cada 50ms, las intermedias se resumen.
- **Redacción de tokens** sensibles en los logs.
- **Uptime tracking** expuesto a la UI y a soporte.

Más detalles en [android/docs/GATEWAY.md](android/docs/GATEWAY.md).

---

## Frontend y WebView

- Frontend en **React 19 + Vite 7 + Tailwind 4** en `android/www/`.
- El WebView usa `WebViewAssetLoader` para servir los assets locales bajo un dominio virtual y evitar problemas de CORS.
- **Wizard de Setup de 3 pasos**: Instalación (Grupos 1+2) → Plataformas (Grupo 3) → Listo.
- **Componentes nuevos**: `GroupCard`, `PhaseList`, `GroupProgressBar`, `LogViewer`, `PlatformSelector`.
- **Tipos compartidos**: `installer/types.ts` con `GroupStatus`, `PhaseInfo`, `InstallProgressEvent`.

---

## Seguridad

- Datos y configuración viven en **almacenamiento interno privado**.
- Sin dependencia obligatoria de permisos amplios de almacenamiento externo.
- **Tokens efímeros** (UUID + timestamp) y **sanitización de logs**.
- El token de dashboard **nunca** se persiste a disco.
- **ProcessSupervisor** garantiza que procesos zombis no queden colgados.

---

## Build y automatización

Al ejecutar `./gradlew assembleDebug` (o `assembleRelease`):

1. Compila el frontend (`npm run build` en `android/www`).
2. Sincroniza `www/dist` a `android/app/src/main/assets/www`.
3. Genera el APK con UI y runtime alineados.

> El build de Gradle ejecuta automáticamente `buildWebUI` + `copyWebUIAssets` antes del merge de assets.

---

## Prácticas operativas recomendadas

- Mantener **sincronía** entre el bridge Kotlin (`AndroidBridge.kt`) y los tipos TypeScript (`android/www/src/lib/bridge.ts`).
- Registrar cambios de runtime en [`CHANGELOG.md`](CHANGELOG.md).
- Ejecutar **smoke tests** del gateway tras cambios de instalación.
- Respetar las [reglas críticas de desarrollo](android/docs/REGLAS_CRITICAS.md).
- Para procesos largos, usar siempre `ProcessSupervisor.execute()` con timeout explícito.
- Verificar que el **throttling de logs** no suprime eventos importantes (usar `force = true` para fases).

---

## Referencias internas

- Visión general: [`README.md`](README.md)
- Guía de pruebas: [`TESTING.md`](TESTING.md)
- Contribución: [`CONTRIBUTING.md`](CONTRIBUTING.md)
- Seguridad: [`SECURITY.md`](SECURITY.md)
- Documentación del módulo Android: [`android/docs/`](android/docs/)
- Arquitectura: [`android/docs/ARQUITECTURA.md`](android/docs/ARQUITECTURA.md)
- Bridge: [`android/docs/BRIDGE.md`](android/docs/BRIDGE.md)
- Gateway: [`android/docs/GATEWAY.md`](android/docs/GATEWAY.md)
- Instalación: [`android/docs/INSTALACION.md`](android/docs/INSTALACION.md)
- Terminal multi-sesión: [`android/docs/TERMINAL.md`](android/docs/TERMINAL.md)
