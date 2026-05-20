# 🚀 Guía rápida

> Requisitos, build, tests y verificación del proyecto OpenClaw Android.

---

## 📋 Requisitos

| Requisito | Versión |
|:----------|:--------|
| Android SDK | 35 |
| JDK | 17+ |
| Node.js | 22 |
| Dispositivo | Android 12+ `arm64-v8a` |

---

## 🔧 Build

```powershell
cd android

# 1. Instalar dependencias del frontend
npm --prefix www ci

# 2. Construir UI React y copiar a assets
.\gradlew.bat :app:buildWebUI

# 3. Compilar Kotlin
.\gradlew.bat :app:compileDebugKotlin

# 4. Ensamblar APK debug
.\gradlew.bat :app:assembleDebug
```

> 📦 APK generado en: `app/build/outputs/apk/debug/`

### Build completo

```powershell
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:assembleDebug
```

---

## ✅ Tests

### Kotlin (JUnit 5)

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

### React (Vitest + Testing Library)

```powershell
npm --prefix www test -- --run
npm --prefix www run lint
```

---

## 🔍 Verificación

```powershell
# Tests completos
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run

# Build completo de verificación
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:compileDebugKotlin
```

---

## Componentes principales

| Componente | Rol |
|:-----------|:----|
| `OpenClawDashboardActivity` | WebView principal con bridge |
| `AndroidBridge` | Fachada `@JavascriptInterface` |
| `installer/` | Instalación modular por grupos |
| `proot/` | Gestión de Alpine y PRoot |
| `OpenClawGatewayService` | Gateway en foreground service |
| `OpenClawTerminalActivity` | Terminal PTY nativa |
| `OpenClawInstaller` | Fachada del instalador |
| `OpenClawLogsActivity` | Visor de logs |
| `OpenClawExtensions` | Utilidades (health-check, file ops) |

---

## 📚 Siguientes pasos

- [Entender la arquitectura](arquitectura.md)
- [Ver el proceso de instalación](instalacion.md)
- [Conocer la API del bridge](puente.md)
