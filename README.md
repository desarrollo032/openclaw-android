# OpenClaw Android

App Android nativa que ejecuta **OpenClaw** dentro de un entorno **Alpine Linux** aislado con `proot`. La interfaz es un frontend **React** empaquetado en un WebView y conectado a Kotlin mediante `window.OpenClaw`.

## Estado

| Componente | Detalle |
|---|---|
| App ID | `com.openclaw.android` |
| SDK | `minSdk 31`, `targetSdk 35`, ABI `arm64-v8a` |
| Instalación | Modular: Alpine → Node/pnpm → plataformas |
| Frontend | React 19 + Vite 7 + Tailwind CSS 4 en `android/www` |
| Terminal | PTY nativa basada en AARs de Termux, hasta 4 sesiones |
| Gateway | Foreground service con health-check y reinicio supervisado |

## Estructura

```
.
├── .github/workflows/    CI: build, calidad, release
├── docs/                 Documentación general
├── android/
│   ├── app/              Módulo Android/Kotlin
│   ├── docs/             Documentación del módulo
│   ├── gradle/           Wrapper y configuración
│   ├── www/              UI React/Vite
│   └── gradlew(.bat)
├── CHANGELOG.md
├── CONTRIBUTING.md
└── SECURITY.md
```

## Build local

```powershell
cd android
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:assembleDebug
```

El task `:app:buildWebUI` construye `android/www` y copia `dist/` a `assets/www`.

## Verificación

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

## Documentación

| Recurso | Descripción |
|---|---|
| [Documentación técnica](docs/DOCUMENTACION_TECNICA.md) | Arquitectura y detalles técnicos |
| [Testing](docs/TESTING.md) | Guía de pruebas |
| [Troubleshooting](docs/troubleshooting.md) | Problemas comunes |
| [Arquitectura Android](android/docs/ARQUITECTURA.md) | Diseño del módulo Android |
| [Bridge Android-React](android/docs/BRIDGE.md) | Comunicación WebView ↔ Kotlin |
| [Gateway](android/docs/GATEWAY.md) | Servicio de gateway |
| [Terminal](android/docs/TERMINAL.md) | Terminal PTY |
| [Frontend React](android/docs/REACT_FRONTEND.md) | UI React |

## Licencia

Este repositorio se distribuye bajo la licencia incluida en [LICENSE](LICENSE).
