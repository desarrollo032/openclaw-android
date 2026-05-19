# Documentación técnica

OpenClaw Android combina una app Kotlin nativa, un frontend React embebido y un runtime Alpine Linux ejecutado mediante proot. Esta página resume los componentes que atraviesan más de una carpeta.

## Capas

1. Android nativo: actividades, foreground service, terminal PTY y bridge WebView.
2. Instalador: orquestador por grupos y scripts shell generados desde Kotlin.
3. Runtime: Alpine `aarch64` con `apk`, Node.js/npm desde repos Alpine, pnpm y OpenClaw.
4. Frontend: React/Vite en `android/www`, servido desde assets locales.

## Instalador modular

El instalador vive en `android/app/src/main/java/com/openclaw/android/installer`.

- `InstallationOrchestrator`: coordina grupos, progreso y saltos.
- `group1/BaseEnvironmentInstaller`: prepara directorios, descarga Alpine y ejecuta `BaseInstallScript`.
- `group2/FrameworkInstaller`: instala Node.js, npm, pnpm y OpenClaw.
- `group3/PlatformPlugin`: contrato para plataformas opcionales.
- `model/InstallGroup`, `GroupProgress` y `PhaseState`: estado visible por la UI.

Las fases reportan progreso como:

```text
PHASE:<key>:<status>:<message>
```

Los estados esperados son `start`, `step`, `ok`, `skip` y `error`.

## Runtime Alpine

`OpenClawProot` administra rutas privadas, comandos proot y variables de entorno. El rootfs queda bajo almacenamiento privado de la app, por lo que no debe depender de rutas externas ni permisos de shell del dispositivo.

La base para instalaciones nuevas es `alpine-minirootfs-3.23.4-aarch64.tar.gz`, con repositorios APK fijados a `https://dl-cdn.alpinelinux.org/alpine/v3.23/main` y `https://dl-cdn.alpinelinux.org/alpine/v3.23/community`.

Dependencias base actuales:

- `bash`
- `ca-certificates`
- `libstdc++`
- `libgcc`
- `curl`
- `tar`
- `xz`

Después de instalar paquetes con `apk add`, el script revalida `apk info -e "$pkg"` para aceptar instalaciones que quedaron aplicadas aunque proot devuelva un código no confiable.

Node.js y npm se instalan con `apk add --no-progress --no-cache nodejs npm`. `pnpm` se instala con `npm install -g pnpm@latest-11 --no-audit --no-fund` para mantener la estrategia actual sin depender de tarballs MUSL no oficiales.

## Frontend WebView

El frontend vive en `android/www/src`.

- `screens/`: pantallas principales.
- `components/`: UI reutilizable.
- `hooks/`: estado de gateway, instalación, logs y terminal.
- `lib/bridge.ts`: adaptación de `window.OpenClaw`.
- `installer/types.ts`: tipos compartidos de instalación.
- `i18n/locales/`: traducciones `es` y `en`.

Gradle ejecuta `npm run build` mediante `:app:buildWebUI` y copia la salida a `android/app/src/main/assets/www`.

## Bridge Android React

`AndroidBridge.kt` delega en bridges por dominio:

- `SetupBridge`: instalación, reinstalación, fases, plataformas y archivos importados.
- `GatewayBridge`: start/stop/restart, token, URL, estado y logs.
- `TerminalBridge`: sesiones PTY, comandos y escritura interactiva.
- `SystemBridge`: información de app, storage, plataforma, tools, updates y utilidades del sistema.

Mantén contratos JSON pequeños y compatibles con el frontend.

## Gateway

`OpenClawGatewayService` ejecuta OpenClaw dentro de proot como foreground service. Usa `ProcessSupervisor` para:

- registrar procesos activos;
- aplicar timeouts;
- limitar reinicios;
- limpiar procesos al cerrar;
- reducir ruido de logs con throttling.

## Terminal

`OpenClawTerminalActivity` y `OpenClawTerminalManager` exponen una terminal PTY con hasta cuatro sesiones. La terminal usa el shell de Alpine cuando el runtime está listo y conserva helpers para cambiar sesión, copiar, pegar y enviar teclas especiales.

## Seguridad operativa

- No exponer puertos externos por defecto.
- No loguear tokens completos.
- No ejecutar comandos desde el bridge sin intención explícita de usuario.
- Mantener errores de instalación trazables por fase.
- Preferir verificación dentro de Alpine antes de asumir éxito o fallo.

## Referencias

- [Arquitectura Android](../android/docs/ARQUITECTURA.md)
- [Instalación](../android/docs/INSTALACION.md)
- [Bridge](../android/docs/BRIDGE.md)
- [Gateway](../android/docs/GATEWAY.md)
- [Terminal](../android/docs/TERMINAL.md)
- [Frontend](../android/docs/REACT_FRONTEND.md)
