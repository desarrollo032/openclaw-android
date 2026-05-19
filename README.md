<p align="center">
  <img src="docs/images/openclaw.svg" alt="OpenClaw Logo" width="120" />
</p>

<h1 align="center">OpenClaw Android</h1>

<p align="center">
  <em>Ejecuta OpenClaw en Android con Alpine Linux aislado y frontend React</em>
</p>

<p align="center">
  <img src="docs/images/openclaw_android.png" alt="OpenClaw Android" width="600" />
</p>

<p align="center">
  <a href="#estado-actual">Estado</a> &bull;
  <a href="#build-local">Build</a> &bull;
  <a href="#documentaci%C3%B3n">Docs</a> &bull;
  <a href="CONTRIBUTING.md">Contribuir</a>
</p>

---

## Qu&eacute; es

App Android nativa que ejecuta **OpenClaw** dentro de un entorno **Alpine Linux** aislado con `proot`. La interfaz es un frontend **React** empaquetado en un WebView y conectado a Kotlin mediante `window.OpenClaw`.

<p align="center">
  <img src="docs/images/openclaw_android_alpineLinux.png" alt="Alpine Linux" width="500" />
</p>

## Estado actual

- App `com.openclaw.android` &mdash; `minSdk 31`, `targetSdk 35`, ABI `arm64-v8a`
- Instalaci&oacute;n modular: base Alpine, frameworks Node/pnpm y plataformas
- Frontend **React 19** + **Vite 7** + **Tailwind CSS 4** en `android/www`
- Terminal **PTY** nativa basada en AARs de Termux, hasta cuatro sesiones
- Gateway en foreground service con health-check, reinicio supervisado y token local
- Tests unitarios Kotlin, tests React/Vitest y workflows de GitHub Actions

## Estructura

```
.
├── .github/workflows/        CI: build, calidad, release
├── docs/                     Documentaci&oacute;n general
├── android/
│   ├── app/                  M&oacute;dulo Android/Kotlin
│   ├── docs/                 Documentaci&oacute;n del m&oacute;dulo
│   ├── gradle/               Wrapper y configuraci&oacute;n
│   ├── www/                  UI React/Vite → assets/www
│   └── gradlew(.bat)         Wrapper para builds locales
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

> El task `:app:buildWebUI` construye `android/www` y copia `dist/` a `assets/www`.

## Verificaci&oacute;n r&aacute;pida

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

## Documentaci&oacute;n

| Recurso | Descripci&oacute;n |
|---|---|
| [Documentaci&oacute;n t&eacute;cnica](docs/DOCUMENTACION_TECNICA.md) | Arquitectura y detalles t&eacute;cnicos |
| [Testing](docs/TESTING.md) | Gu&iacute;a de pruebas |
| [Troubleshooting](docs/troubleshooting.md) | Problemas comunes |
| [Arquitectura Android](android/docs/ARQUITECTURA.md) | Dise&ntilde;o del m&oacute;dulo |
| [Bridge Android-React](android/docs/BRIDGE.md) | Comunicaci&oacute;n WebView ↔ Kotlin |
| [Gateway](android/docs/GATEWAY.md) | Servicio de gateway |
| [Terminal](android/docs/TERMINAL.md) | Terminal PTY |
| [Frontend React](android/docs/REACT_FRONTEND.md) | UI React |

## Licencia

Este repositorio se distribuye bajo la licencia incluida en [LICENSE](LICENSE).
