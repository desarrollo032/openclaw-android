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
├── docs/                 Documentación general
├── android/
│   ├── app/              Módulo Android/Kotlin
│   ├── docs/             Docs del módulo
│   ├── gradle/           Wrapper
│   ├── www/              UI React/Vite
│   └── gradlew(.bat)
├── CHANGELOG.md
├── CONTRIBUTING.md
└── SECURITY.md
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
| [📘 Documentación técnica](docs/DOCUMENTACION_TECNICA.md) | Arquitectura y detalles técnicos |
| [🧪 Testing](docs/TESTING.md) | Guía de pruebas |
| [🔧 Troubleshooting](docs/troubleshooting.md) | Problemas comunes |
| [🏗️ Arquitectura Android](android/docs/ARQUITECTURA.md) | Diseño del módulo Android |
| [🔌 Bridge Android-React](android/docs/BRIDGE.md) | Comunicación WebView ↔ Kotlin |
| [🌐 Gateway](android/docs/GATEWAY.md) | Servicio de gateway |
| [🖥️ Terminal](android/docs/TERMINAL.md) | Terminal PTY |
| [🎨 Frontend React](android/docs/REACT_FRONTEND.md) | UI React |

---

## 📄 Licencia

Este repositorio se distribuye bajo la licencia incluida en [LICENSE](LICENSE).
