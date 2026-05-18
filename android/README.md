# Módulo Android

Este directorio contiene el proyecto Android real de OpenClaw Android. Ejecuta Gradle desde aquí.

## Contenido

```text
android/
├── app/                  # Módulo com.openclaw.android
├── docs/                 # Documentación técnica del módulo
├── gradle/               # Wrapper Gradle
├── www/                  # React/Vite WebView UI
├── gradlew(.bat)
├── settings.gradle.kts
└── verify_alignment.ps1
```

## Requisitos

- Android SDK 35.
- JDK 17+.
- Node.js 22.
- Dispositivo Android 12+ `arm64-v8a` para pruebas reales.

## Build

```powershell
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:assembleDebug
```

El APK debug queda en:

```text
android/app/build/outputs/apk/debug/
```

## Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

## Arquitectura rápida

- `OpenClawDashboardActivity`: WebView principal e inyección del bridge.
- `AndroidBridge`: fachada `@JavascriptInterface`.
- `installer/`: instalación por grupos.
- `proot/`: Alpine, proot, scripts y extracción.
- `OpenClawGatewayService`: gateway en foreground service.
- `OpenClawTerminalActivity`: terminal PTY nativa.

## Documentos internos

- [Arquitectura](docs/ARQUITECTURA.md)
- [Instalación](docs/INSTALACION.md)
- [Bridge](docs/BRIDGE.md)
- [Gateway](docs/GATEWAY.md)
- [Terminal](docs/TERMINAL.md)
- [Frontend React](docs/REACT_FRONTEND.md)
- [Reglas críticas](docs/REGLAS_CRITICAS.md)
- [Revisión y optimización](docs/REVIEW_OPTIMIZATION.md)
- [Alineación 16 KB](GUIA_ALINEACION_16KB.md)
