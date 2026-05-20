# Módulo Android

Proyecto Android real de OpenClaw Android. Ejecuta Gradle desde aquí.

## Contenido

```
android/
├── app/                  Módulo com.openclaw.android
├── docs/                 Documentación técnica del módulo
├── gradle/               Wrapper Gradle
├── www/                  React/Vite WebView UI
├── gradlew(.bat)
├── settings.gradle.kts
└── verify_alignment.ps1
```

## Requisitos

- Android SDK 35
- JDK 17+
- Node.js 22
- Dispositivo Android 12+ `arm64-v8a` para pruebas reales

## Build

```powershell
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:assembleDebug
```

APK debug en: `android/app/build/outputs/apk/debug/`

## Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

## Arquitectura rápida

| Componente | Rol |
|---|---|
| `OpenClawDashboardActivity` | WebView principal e inyección del bridge |
| `AndroidBridge` | Fachada `@JavascriptInterface` |
| `installer/` | Instalación por grupos |
| `proot/` | Alpine, proot, scripts y extracción |
| `OpenClawGatewayService` | Gateway en foreground service |
| `OpenClawTerminalActivity` | Terminal PTY nativa |
| `OpenClawInstaller` | Fachada del instalador (delega en `InstallationOrchestrator`) |
| `OpenClawLogsActivity` | Visor de logs del gateway (desde notificación) |
| `OpenClawExtensions` | Utilidades: health-check, borrado recursivo seguro |

## Documentos internos

| Documento | Descripción |
|---|---|
| [Arquitectura](docs/ARQUITECTURA.md) | Diseño del módulo |
| [Instalación](docs/INSTALACION.md) | Proceso de instalación |
| [Bridge](docs/BRIDGE.md) | Comunicación WebView ↔ Kotlin |
| [Gateway](docs/GATEWAY.md) | Servicio de gateway |
| [Terminal](docs/TERMINAL.md) | Terminal PTY |
| [Frontend React](docs/REACT_FRONTEND.md) | UI React |
| [Reglas críticas](docs/REGLAS_CRITICAS.md) | Reglas de desarrollo |
| [Revisión y optimización](docs/REVIEW_OPTIMIZATION.md) | Deuda técnica |
| [Alineación 16 KB](GUIA_ALINEACION_16KB.md) | Compatibilidad Android 15+ |
