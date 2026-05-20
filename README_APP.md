# 📱 Módulo Android

> Proyecto Android nativo de OpenClaw Android. Ejecuta Gradle desde aquí.

![Android](https://img.shields.io/badge/minSdk-31-44CC11?style=flat&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat&logo=kotlin)
![Gradle](https://img.shields.io/badge/Gradle-8.x-02303A?style=flat&logo=gradle)
![SDK](https://img.shields.io/badge/targetSdk-35-44CC11?style=flat&logo=android)

---

## 📁 Contenido

```
android/
├── app/                  Módulo com.openclaw.android
├── docs/                 Documentación técnica
├── gradle/               Wrapper Gradle
├── www/                  React/Vite WebView UI
├── gradlew(.bat)
├── settings.gradle.kts
└── verify_alignment.ps1
```

---

## ⚙️ Requisitos

| Requisito | Versión |
|:----------|:--------|
| 📱 Android SDK | 35 |
| ☕ JDK | 17+ |
| 🟢 Node.js | 22 |
| 📱 Dispositivo | Android 12+ `arm64-v8a` |

---

## 🔧 Build

```powershell
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:assembleDebug
```

> 📦 APK debug en: `android/app/build/outputs/apk/debug/`

---

## ✅ Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run
```

---

## 🏗️ Componentes principales

| Componente | Rol |
|:-----------|:----|
| `OpenClawDashboardActivity` 🏠 | WebView principal e inyección del bridge |
| `AndroidBridge` 🔌 | Fachada `@JavascriptInterface` |
| `installer/` 📦 | Instalación por grupos |
| `proot/` 🏗️ | Alpine, proot, scripts y extracción |
| `OpenClawGatewayService` 🌐 | Gateway en foreground service |
| `OpenClawTerminalActivity` 🖥️ | Terminal PTY nativa |
| `OpenClawInstaller` 🧩 | Fachada del instalador |
| `OpenClawLogsActivity` 📋 | Visor de logs del gateway |
| `OpenClawExtensions` 🛠️ | Utilidades (health-check, file ops) |

---

## 📚 Documentación interna

| Documento | Descripción |
|:----------|:------------|
| [🏗️ Arquitectura](docs/ARQUITECTURA.md) | Diseño del módulo |
| [📦 Instalación](docs/INSTALACION.md) | Proceso de instalación |
| [🔌 Bridge](docs/BRIDGE.md) | Comunicación WebView ↔ Kotlin |
| [🌐 Gateway](docs/GATEWAY.md) | Servicio de gateway |
| [🖥️ Terminal](docs/TERMINAL.md) | Terminal PTY |
| [🎨 Frontend React](docs/REACT_FRONTEND.md) | UI React |
| [📐 Reglas críticas](docs/REGLAS_CRITICAS.md) | Reglas de desarrollo |
| [📋 Revisión](docs/REVIEW_OPTIMIZATION.md) | Deuda técnica |
| [🔢 Alineación 16 KB](GUIA_ALINEACION_16KB.md) | Compatibilidad Android 15+ |
