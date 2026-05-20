# 🚀 OpenClaw Android

> App Android nativa que ejecuta **OpenClaw** dentro de un entorno **Alpine Linux** aislado con `proot`. Interfaz **React** empaquetada en WebView + bridge Kotlin.

![Android](https://img.shields.io/badge/minSdk-31-44CC11?style=flat&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat&logo=kotlin)
![React](https://img.shields.io/badge/React-19-61DAFB?style=flat&logo=react)
![Alpine](https://img.shields.io/badge/Alpine-3.23-0D597F?style=flat&logo=alpinelinux)
![License](https://img.shields.io/badge/license-MIT-22BB66?style=flat)

---

## 📋 Estado

| Componente | Detalle |
|:-----------|:--------|
| **App ID** | `com.openclaw.android` |
| **SDK** | `minSdk 31`, `targetSdk 35`, ABI `arm64-v8a` |
| **Instalación** | Modular: Alpine → Node/pnpm → plataformas |
| **Frontend** | React 19 + Vite 7 + Tailwind CSS 4 |
| **Terminal** | PTY nativa (Termux AARs), hasta 4 sesiones |
| **Gateway** | Foreground service con health-check |

---

## 📁 Estructura

```
.
├── .github/workflows/    CI/CD
├── docs/                 Documentación unificada
├── app/                  Módulo Android/Kotlin
├── www/                  UI React/Vite
├── gradle/               Wrapper Gradle
├── gradlew(.bat)
├── settings.gradle.kts
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
└── CODE_OF_CONDUCT.md
```

---

## 🔧 Build local

```powershell
cd android
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:assembleDebug
```

> 💡 `:app:buildWebUI` construye `android/www` y copia `dist/` a `assets/www`.

---

## ✅ Verificación

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

---

## 📚 Documentación

| Recurso | Descripción |
|:--------|:------------|
| [📖 Portal de documentación](docs/README.md) | Índice completo de toda la documentación |
| [🚀 Guía rápida](docs/guia-rapida.md) | Build, tests y verificación |
| [🏗️ Arquitectura](docs/arquitectura.md) | Capas, componentes y flujo de datos |
| [📦 Instalación](docs/instalacion.md) | Alpine, Node.js y plataformas |
| [🔌 Puente (Bridge)](docs/puente.md) | Comunicación WebView ↔ Kotlin |
| [🌐 Gateway](docs/gateway.md) | Servicio HTTP embebido |
| [🖥️ Terminal](docs/terminal.md) | Terminal PTY nativa |
| [🎨 Frontend](docs/frontend.md) | UI React y componentes |
| [🧪 Testing](docs/testing.md) | Guía de pruebas unitarias |
| [🔒 Seguridad](docs/seguridad.md) | Políticas de seguridad |
| [🔧 Troubleshooting](docs/troubleshooting.md) | Problemas comunes |

---

## 📄 Licencia

Este repositorio se distribuye bajo la licencia incluida en [LICENSE](LICENSE).
