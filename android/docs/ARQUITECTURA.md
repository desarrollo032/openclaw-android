# Arquitectura del sistema

OpenClaw Android organizado en capas con responsabilidades separadas entre Android, React y Alpine.

## Capas

```
React WebView UI
├── Screens
│   ├── Dashboard · Setup · Chat
│   ├── Terminal · Logs · Memory
│   ├── Skills · Channels
│   └── Settings* (8 pantallas)
├── Components
│   ├── GatewayStatus · GatewayLogViewer
│   ├── InstallationCard · GroupCard
│   ├── PhaseList · PlatformSelector
│   ├── TerminalView · EnvironmentInstallCard
│   ├── SearchInput · CopyButton · Skeleton
│   └── 23 componentes en total
├── Hooks
│   ├── useGatewayStatus · useInstallation
│   └── useLogs · useTerminal
├── Bridge (lib/bridge.ts · window.OpenClaw)
├── Router (lib/router.tsx)
├── i18n (es/en) · styles · api
└── installer/ (types, usePlatforms, constants)
    │
AndroidBridge (fachada @JavascriptInterface)
    ├── SetupBridge
    ├── GatewayBridge
    ├── TerminalBridge
    └── SystemBridge
Kotlin services/managers
    ├── InstallationOrchestrator
    ├── OpenClawGatewayService
    ├── OpenClawTerminalManager
    ├── OpenClawProot
    ├── OpenClawInstaller (fachada)
    └── OpenClawLogger
Alpine rootfs via proot
    └── OpenClaw, Node.js, pnpm, plataformas
Utilities
    ├── OpenClawExtensions (health-check, file ops)
    └── OpenClawLogsActivity (visor de logs)
Proot scripts
    ├── InstallScript (procesa plantillas .sh)
    └── InstallPhaseTracker (fases de instalación)
```

## Inicio de app

1. `MainActivity` abre `OpenClawDashboardActivity`
2. Dashboard configura WebView y carga `assets/www/index.html`
3. `AndroidBridge` se registra como `window.OpenClaw`
4. React consulta estado de setup, gateway, terminal y sistema

## Instalación

| Grupo | Componentes | Responsable |
|---|---|---|
| Grupo 1 | Alpine + Node.js + npm + pnpm | `BaseEnvironmentInstaller`, `FrameworkInstaller` |
| Grupo 2 | Plataformas opcionales | `PlatformPlugin`, `OpenClawPlugin` |

`InstallationOrchestrator` decide si un grupo puede ejecutarse, emite progreso y mantiene `GroupProgress`.

## Runtime

`OpenClawProot` prepara comandos proot, variables de entorno y rutas privadas. Las operaciones largas deben pasar por `ProcessSupervisor`.

## Gateway

`OpenClawGatewayService` ejecuta el gateway dentro de Alpine como foreground service. Publica estado, uptime y logs al bridge.

## Terminal

`OpenClawTerminalActivity` usa AARs de Termux para crear sesiones PTY. `OpenClawTerminalManager` mantiene hasta 4 sesiones.

## Frontend

React vive en `android/www/src`. El build se copia a `android/app/src/main/assets/www` y se sirve sin red externa.

## Reglas de diseño

- Kotlin decide sobre procesos, archivos y permisos
- React decide navegación, presentación y estado de UI
- El bridge transporta comandos pequeños y JSON serializable
- Los scripts shell deben ser idempotentes y reportar `PHASE`
- La documentación debe actualizarse cuando cambie cualquier contrato entre capas
