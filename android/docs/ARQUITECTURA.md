# Arquitectura del sistema

OpenClaw Android está organizado en capas con responsabilidades separadas para mantener estable el puente entre Android, React y Alpine.

## Capas

```text
React WebView UI
    │ window.OpenClaw
AndroidBridge
    ├── SetupBridge
    ├── GatewayBridge
    ├── TerminalBridge
    └── SystemBridge
Kotlin services/managers
    ├── InstallationOrchestrator
    ├── OpenClawGatewayService
    ├── OpenClawTerminalManager
    └── OpenClawProot
Alpine rootfs via proot
    └── OpenClaw, Node.js, pnpm, plataformas
```

## Inicio de app

1. `MainActivity` abre `OpenClawDashboardActivity`.
2. La dashboard configura WebView y carga `assets/www/index.html`.
3. `AndroidBridge` se registra como `window.OpenClaw`.
4. React consulta estado de setup, gateway, terminal y sistema.

## Instalación

La instalación usa tres grupos:

- Grupo 1: base Alpine (`BaseEnvironmentInstaller`, `BaseInstallScript`).
- Grupo 2: frameworks (`FrameworkInstaller`, `FrameworkInstallScript`).
- Grupo 3: plataformas (`PlatformPlugin`, `PlatformRegistry`, `OpenClawPlugin`).

`InstallationOrchestrator` decide si un grupo puede ejecutarse, emite progreso y mantiene `GroupProgress`.

## Runtime

`OpenClawProot` prepara comandos proot, variables de entorno y rutas privadas. Las operaciones largas deben pasar por `ProcessSupervisor` cuando necesiten timeout, logs o cleanup.

## Gateway

`OpenClawGatewayService` ejecuta el gateway dentro de Alpine como foreground service. Publica estado, uptime y logs al bridge.

## Terminal

`OpenClawTerminalActivity` usa AARs de Termux para crear sesiones PTY. `OpenClawTerminalManager` mantiene hasta cuatro sesiones y expone estado al bridge.

## Frontend

React vive en `android/www/src`. El build se copia a `android/app/src/main/assets/www` y se sirve sin red externa.

## Reglas de diseño

- Kotlin decide sobre procesos, archivos y permisos.
- React decide navegación, presentación y estado de UI.
- El bridge transporta comandos pequeños y JSON serializable.
- Los scripts shell deben ser idempotentes y reportar `PHASE`.
- La documentación debe actualizarse cuando cambie cualquier contrato entre capas.
