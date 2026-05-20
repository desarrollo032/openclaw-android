# Documentación técnica

OpenClaw Android combina una app Kotlin nativa, un frontend React embebido y un runtime Alpine Linux ejecutado mediante proot.

## Capas

1. **Android nativo** — actividades, foreground service, terminal PTY, bridge WebView
2. **Instalador** — orquestador por grupos y scripts shell generados desde Kotlin
3. **Runtime** — Alpine `aarch64` con apk, Node.js/npm desde repos Alpine, pnpm, OpenClaw
4. **Frontend** — React/Vite en `android/www`, servido desde assets locales

## Instalador modular

El instalador vive en `android/app/src/main/java/com/openclaw/android/installer`.

| Componente | Rol |
|---|---|
| `InstallationOrchestrator` | Coordina grupos, progreso y saltos |
| `group1/BaseEnvironmentInstaller` | Prepara directorios, descarga Alpine, ejecuta script base |
| `group1/FrameworkInstaller` | Instala Node.js, npm, pnpm |
| `group2/PlatformPlugin` | Contrato para plataformas opcionales |
| `OpenClawInstaller` | Fachada del instalador (delega en `InstallationOrchestrator`) |
| `model/InstallGroup`, `GroupProgress`, `PhaseState` | Estado visible por la UI |
| `proot/InstallScript` | Procesa plantillas `.sh` con placeholders |
| `proot/InstallPhaseTracker` | Seguimiento de fases de instalación |

Las fases reportan progreso como `PHASE:<key>:<status>:<message>`. Estados esperados: `start`, `step`, `ok`, `skip`, `error`.

## Runtime Alpine

`OpenClawProot` administra rutas privadas, comandos proot y variables de entorno. El rootfs queda bajo almacenamiento privado de la app.

- **Base**: `alpine-minirootfs-3.23.4-aarch64.tar.gz`
- **Repos APK**: `v3.23/main` y `v3.23/community`
- **Dependencias base**: `bash`, `ca-certificates`, `libstdc++`, `libgcc`, `curl`, `tar`, `xz`
- **Node.js/npm**: `apk add --no-progress --no-cache nodejs npm`
- **pnpm**: `npm install -g pnpm@latest-11 --no-audit --no-fund`

Después de `apk add`, el script revalida con `apk info -e "$pkg"` para aceptar instalaciones aplicadas aunque proot devuelva código no confiable.

## Frontend WebView

El frontend vive en `android/www/src`.

| Área | Contenido |
|---|---|
| `screens/` | Pantallas principales |
| `components/` | UI reutilizable |
| `hooks/` | Estado de gateway, instalación, logs, terminal |
| `lib/bridge.ts` | Adaptación de `window.OpenClaw` |
| `installer/types.ts` | Tipos compartidos de instalación |
| `i18n/locales/` | Traducciones es y en |

Gradle ejecuta `npm run build` mediante `:app:buildWebUI` y copia la salida a `android/app/src/main/assets/www`.

## Bridge Android-React

`AndroidBridge.kt` delega en bridges por dominio:

- **SetupBridge**: instalación, reinstalación, fases, plataformas, archivos importados
- **GatewayBridge**: start/stop/restart, token, URL, estado, logs
- **TerminalBridge**: sesiones PTY, comandos, escritura interactiva
- **SystemBridge**: info de app, storage, plataforma, tools, updates, utilidades

Mantén contratos JSON pequeños y compatibles con el frontend.

## Gateway

`OpenClawGatewayService` ejecuta OpenClaw dentro de proot como foreground service. Usa `ProcessSupervisor` para:

- Registrar procesos activos
- Aplicar timeouts
- Limitar reinicios
- Limpiar procesos al cerrar
- Throttling de logs

`OpenClawLogsActivity` es un visor nativo de logs persistente, accesible desde la notificación del service. `OpenClawExtensions` provee utilidades como `isGatewayAlive()` (health-check HTTP) y `File.deleteRecursivelySafe()`.

## Terminal

`OpenClawTerminalActivity` + `OpenClawTerminalManager` exponen terminal PTY con hasta 4 sesiones. Usa el shell de Alpine cuando el runtime está listo.

## Seguridad operativa

- No exponer puertos externos por defecto
- No loguear tokens completos
- No ejecutar comandos desde el bridge sin intención explícita de usuario
- Mantener errores de instalación trazables por fase
- Preferir verificación dentro de Alpine antes de asumir éxito o fallo

## Referencias

| Documento | Descripción |
|---|---|
| [Arquitectura Android](../android/docs/ARQUITECTURA.md) | Diseño del módulo Android |
| [Instalación](../android/docs/INSTALACION.md) | Proceso de instalación |
| [Bridge](../android/docs/BRIDGE.md) | Comunicación WebView ↔ Kotlin |
| [Gateway](../android/docs/GATEWAY.md) | Servicio de gateway |
| [Terminal](../android/docs/TERMINAL.md) | Terminal PTY |
| [Frontend](../android/docs/REACT_FRONTEND.md) | UI React |
