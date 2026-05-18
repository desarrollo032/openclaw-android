# OpenClaw Android

OpenClaw Android es una app Android nativa que ejecuta OpenClaw dentro de un entorno Alpine Linux aislado con proot. La interfaz principal es un frontend React empacado en un WebView y conectado a Kotlin mediante `window.OpenClaw`.

## Estado actual

- App Android `com.openclaw.android` con `minSdk 31`, `targetSdk 35` y ABI `arm64-v8a`.
- Instalación modular en tres grupos: base Alpine, frameworks Node/pnpm y plataformas.
- Frontend React 19 + Vite 7 + Tailwind CSS 4 en `android/www`.
- Terminal PTY nativa basada en AARs de Termux, con hasta cuatro sesiones.
- Gateway en foreground service con health-check, reinicio supervisado y token local.
- Tests unitarios Kotlin, tests React/Vitest y workflows de GitHub Actions.

## Estructura

```text
.
├── .github/workflows/        # CI: build Android, calidad, release
├── docs/                     # Documentación general del repositorio
├── android/
│   ├── app/                  # Módulo Android/Kotlin
│   ├── docs/                 # Documentación interna del módulo Android
│   ├── gradle/               # Gradle wrapper y configuración
│   ├── www/                  # UI React/Vite que se copia a assets/www
│   ├── gradlew(.bat)         # Wrapper principal para builds locales
│   └── verify_alignment.ps1  # Verificación de alineación 16 KB
├── CHANGELOG.md
├── CONTRIBUTING.md
├── GUIA_VERSIONADO.md
├── SECURITY.md
└── settings.gradle.kts       # Conveniencia para abrir el módulo desde la raíz
```

## Requisitos

- Android Studio con SDK 35.
- JDK 17 o superior. En CI se usa Java 21; localmente Android Studio JBR funciona.
- Node.js 22 para construir `android/www`.
- Windows PowerShell o una shell POSIX para ejecutar los wrappers.
- Dispositivo o emulador Android 12+ (`arm64-v8a`) para pruebas manuales.

## Build local

Desde la raíz del repositorio:

```powershell
cd android
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:assembleDebug
```

El task `:app:buildWebUI` ejecuta `npm run build` en `android/www` y `copyWebUIAssets` copia `dist/` a `android/app/src/main/assets/www`.

## Verificación rápida

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

Para lint de Markdown desde la raíz:

```powershell
npx --yes markdownlint-cli2 '.github/**/*.md' 'docs/**/*.md' '!node_modules' '!android/www/node_modules' '!android/www/dist' '!android/app/build'
```

## Documentación

- [Documentación técnica](docs/DOCUMENTACION_TECNICA.md)
- [Testing](docs/TESTING.md)
- [Troubleshooting](docs/troubleshooting.md)
- [Guía de contribución](CONTRIBUTING.md)
- [Seguridad](SECURITY.md)
- [Módulo Android](android/README.md)
- [Arquitectura Android](android/docs/ARQUITECTURA.md)
- [Instalación](android/docs/INSTALACION.md)
- [Bridge Android React](android/docs/BRIDGE.md)
- [Gateway](android/docs/GATEWAY.md)
- [Terminal](android/docs/TERMINAL.md)
- [Frontend React](android/docs/REACT_FRONTEND.md)

## Licencia

Este repositorio se distribuye bajo la licencia incluida en [LICENSE](LICENSE).
