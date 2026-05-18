# Arquitectura del sistema

**OpenClaw Android** combina una UI web (React) con el runtime de **OpenClaw ejecutándose dentro de un contenedor proot + Alpine Linux**, todo dentro del sandbox de Android.

---

## Índice

- [Capas del sistema](#capas-del-sistema)
- [Flujo de inicio](#flujo-de-inicio)
- [Instalación modular — 3 grupos](#instalación-modular--3-grupos)
- [ProcessSupervisor](#processsupervisor)
- [Terminal multi-sesión](#terminal-multi-sesión)
- [Terminal multi-sesión](#terminal-multi-sesión)

---

## Capas del sistema

| Capa | Tecnología | Función |
| --- | --- | --- |
| **Nativa** | Kotlin | Permisos, filesystem, Foreground Service, ejecución de procesos supervisada. |
| **ProcessSupervisor** | Kotlin (singleton) | Gestión centralizada de procesos: timeouts, cleanup zombie, límite de reinicios (máx 3). |
| **Instalación modular** | Kotlin (InstallationOrchestrator) | Orquesta 3 grupos de instalación: Base (Alpine), Frameworks (Node.js/npm), Plataformas (OpenClaw). |
| **Bridge** | `@JavascriptInterface` + CustomEvents | Comunicación bidireccional Kotlin ↔ WebView. |
| **Interfaz** | React 19 + Vite + Tailwind | Dashboard, terminal, ajustes con wizard de 3 pasos. |
| **Contenedor** | **proot** + **Alpine Linux** | Entorno Linux completo con `sh`, Node.js, npm y OpenClaw. |

---

## Flujo de inicio

```text
Usuario abre la app
         │
   MainActivity
         │
 ¿Alpine instalado? ──── NO ────► Wizard de instalación (3 pasos)
         │                          Paso 1: Grupo 1 + Grupo 2 (Base + Frameworks)
        SÍ                          Paso 2: Grupo 3 (Plataformas, opcional)
         │                          Paso 3: Listo
  Cargar UI React
         │
 ¿Gateway activo? ───── NO ────► Usuario pulsa "Start"
         │                       (lanza GatewayService dentro de proot)
        SÍ
         │
 Gateway Ready! ──────────────► Conexión a 127.0.0.1:18789
```

---

## Instalación modular — 3 grupos

### Grupo 1 — Base (`BaseInstallScript`, `BaseEnvironmentInstaller`)

Instala el entorno base Alpine Linux:

1. Verifica espacio libre (500+ MB).
2. Descarga Alpine minirootfs ARM64 (con fallback HTTP).
3. Extrae rootfs con symlinks preservados.
4. Crea directorios base (`/root`, `/tmp`, `/.l2s`).
5. Ejecuta sanity check con `/bin/sh -c 'echo ok'` dentro de proot.

### Grupo 2 — Frameworks (`FrameworkInstallScript`, `FrameworkInstaller`)

Instala Node.js y OpenClaw dentro del Alpine:

1. `apk add nodejs npm` — instala Node.js y npm.
2. Instala pnpm globalmente via npm.
3. Configura entorno: `PATH`, `OPENCLAW_HOME`, `TERM`.
4. Ejecuta `openclaw --version` para verificar.

### Grupo 3 — Plataformas (`PlatformInstallScript`, `PlatformPlugin`, `OpenClawPlugin`)

Plataformas OpenClaw opcionales:

1. Muestra selector de plataformas en la UI.
2. Ejecuta `openclaw platforms install <id>` para cada plataforma seleccionada.
3. `PlatformRegistry` gestiona el catálogo de plataformas disponibles.
4. El usuario puede saltar este paso y configurarlas después desde el dashboard.

### Orchestrator (`InstallationOrchestrator`)

Coordina la ejecución de los 3 grupos:

```kotlin
class InstallationOrchestrator(
    private val group1: BaseEnvironmentInstaller,
    private val group2: FrameworkInstaller,
    private val group3: PlatformPlugin
) {
    suspend fun install(context: Context): InstallResult {
        emitProgress(GroupProgress("group1", "Installing Alpine..."))
        group1.install(context)
        
        emitProgress(GroupProgress("group2", "Installing Node.js + npm..."))
        group2.install(context)
        
        emitProgress(GroupProgress("group3", "Configuring platforms..."))
        group3.install(context)
        
        return InstallResult.SUCCESS
    }
}
```

### Diagrama de flujo de instalación

```text
Inicio instalación
       │
   Grupo 1: Base
   ┌─────────────────────────────────────────────┐
   │ • Verificar espacio                         │
   │ • Descargar Alpine rootfs                   │
   │ • Extraer con symlinks                      │
   │ • Sanity check (echo ok)                    │
   └──────────────────────┬──────────────────────┘
                          │ éxito
   Grupo 2: Frameworks   ▼
   ┌─────────────────────────────────────────────┐
   │ • apk add nodejs npm                       │
   │ • pnpm add -g openclaw                    │
   │ • Configurar PATH y entorno                │
   │ • Verificar versión                        │
   └──────────────────────┬──────────────────────┘
                          │ éxito
   Grupo 3: Plataformas  ▼
   ┌─────────────────────────────────────────────┐
   │ • Selección de plataformas (UI React)       │
   │ • openclaw platforms install <id>          │
   │ • Opcional — puede saltarse                 │
   └──────────────────────┬──────────────────────┘
                          │ completo
   ✅ Instalación completa
```

> Ver [REACT_FRONTEND.md](./REACT_FRONTEND.md) para la implementación del wizard en React.

---

## ProcessSupervisor

`ProcessSupervisor` es un singleton que centraliza la gestión de todos los procesos del sistema:

```text
┌──────────────────────────────────────────────────┐
│              ProcessSupervisor                    │
│  ┌─────────────────────────────────────────────┐ │
│  │ execute(cmd, timeout, tag): suspend Result  │ │
│  │   • withTimeout(timeout)                    │ │
│  │   • destroyForcibly() en finally            │ │
│  │   • waitFor(5s) post-kill cleanup           │ │
│  └─────────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────┐ │
│  │ canRestart(tag): Boolean                    │ │
│  │   • Máx 3 reinicios en ventana de 5 min     │ │
│  └─────────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────┐ │
│  │ kill(tag) / killAll() / getStats()          │ │
│  └─────────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────┐ │
│  │ throttledLog(tag, msg): Boolean             │ │
│  │   • 1 línea cada 50ms (thread-safe)         │ │
│  │   • Líneas intermedias → "[N suprimidas]"   │ │
│  └─────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────┘
```

**Tiempos de timeout configurados:**

| Contexto | Timeout |
| --- | --- |
| `runInProot()` — comandos generales | 10 minutos |
| Health-check del gateway | 5 segundos |
| Procesos rápidos (version checks) | 30 segundos |

---

## Terminal multi-sesión

### Sesiones PTY

El terminal soporta hasta **4 sesiones PTY simultáneas** dentro del contenedor proot + Alpine:

```text
┌──────────────────────────────────────────────────┐
│            OpenClawTerminalManager                │
│  ┌─────────────────────────────────────────────┐ │
│  │ SessionInfo(id, label, createdAt, isRunning)│ │
│  │ MAX_SESSIONS = 4                            │ │
│  │ sessions: ConcurrentHashMap<String, Session>│ │
│  └─────────────────────────────────────────────┘ │
│                                                  │
│  ┌─────────────────────────────────────────────┐ │
│  │ createSession(label, cmd?) → id             │ │
│  │ getSession(id) → SessionInfo?               │ │
│  │ switchSession(id) → SessionInfo?            │ │
│  │ closeSession(id)                            │ │
│  │ closeAllSessions()                          │ │
│  │ writeToSession(id, input)                   │ │
│  └─────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────┘
```

- Cada sesión tiene un **UUID único**, una **etiqueta** ("Shell #1") y estado.
- Las sesiones se cierran limpiamente con `destroyForcibly()`.
- Si se alcanza el límite de 4, se cierra automáticamente la sesión más antigua.
- `TerminalActivity` expone una API estática (`getSessionList()`, `switchActiveSession()`) accesible desde `TerminalBridge`.
- La UI en la Activity muestra un menú contextual (Nueva sesión, Cerrar, etc.).

Ver [TERMINAL.md](./TERMINAL.md) para más detalles.
