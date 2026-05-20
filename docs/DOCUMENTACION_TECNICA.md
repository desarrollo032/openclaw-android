![Status](https://img.shields.io/badge/status-active-success?style=flat-square)
![Docs](https://img.shields.io/badge/docs-complete-blue?style=flat-square)
![License](https://img.shields.io/badge/license-GPLv3-purple?style=flat-square)

# 📐 Documentación Técnica — OpenClaw Android

> **OpenClaw** ejecuta un entorno Linux completo (Alpine + Node.js) sobre dispositivos Android sin root, usando **PRoot** como capa de virtualización de procesos. Esta documentación cubre la arquitectura, el flujo de instalación y los componentes del sistema.

---

## 📦 Stack Tecnológico

| Capa | Tecnología | Propósito |
|------|-----------|-----------|
| 🖥️ **Host** | Android 8+ (API 26+) | Dispositivo anfitrión |
| 📦 **PRoot** | Estático (compilado para ARM) | Virtualización de syscalls sin root |
| 🐧 **Base OS** | Alpine Linux (x86_64/ARM64) | Entorno mínimo Linux |
| ⚡ **Runtime** | Node.js 22.x | Ejecución de código JavaScript/TypeScript |
| 🎨 **Frontend** | React 19 + TypeScript | Interfaz de usuario nativa WebView |
| 🔌 **Bridge** | Kotlin ↔ JavaScript (`@JavascriptInterface`) | Comunicación nativa ↔ WebView |

---

## 🧱 Instalador Modular

El instalador orquesta la descarga, extracción y configuración de Alpine, Node.js y las plataformas. Opera en **2 grupos** secuenciales:

### 📋 Grupos de Instalación

| Grupo | Fase | Componente | Rol |
|-------|------|-----------|-----|
| **1 — Entorno** | 1 | `AlpineDownloader` | Descarga y extrae rootfs Alpine |
| | 2 | `TarExtractor` | Extrae paquetes `.tar.gz` al rootfs |
| | 3 | `BaseInstallScript` | Procesa `base-install.sh` con placeholders |
| | 4 | `FrameworkInstaller` | Descarga e instala Node.js vía `framework-install.sh` |
| | 5 | `FrameworkInstallScript` | Procesa script framework con placeholders |
| **2 — Plataformas** | 6 | `PlatformRegistry` | Registro de plataformas disponibles |
| | 7 | `OpenClawPlugin` | Plugin base para plataformas OpenClaw |
| | 8 | `PlatformPlugin` | Plugin genérico para plataformas externas |

### 🧩 Clases del Instalador

| Clase | Archivo | Propósito |
|-------|---------|-----------|
| `InstallationOrchestrator` | `installer/InstallationOrchestrator.kt` | Orquesta el flujo completo de instalación |
| `BaseEnvironmentInstaller` | `installer/group1/BaseEnvironmentInstaller.kt` | Ejecuta Grupo 1 (entorno base) |
| `BaseInstallScript` | `installer/group1/BaseInstallScript.kt` | Procesa plantilla `base-install.sh` |
| `FrameworkInstaller` | `installer/group1/FrameworkInstaller.kt` | Instala Node.js y framework |
| `FrameworkInstallScript` | `installer/group1/FrameworkInstallScript.kt` | Procesa plantilla `framework-install.sh` |
| `ProcessSupervisor` | `installer/ProcessSupervisor.kt` | Supervisa procesos del instalador |
| `InstallScript` | `proot/InstallScript.kt` | Procesa plantillas `.sh` con placeholders `{{...}}` |
| `InstallPhaseTracker` | `proot/InstallPhaseTracker.kt` | Rastrea fases de instalación |

---

## 🔧 PRoot

`OpenClawProot` es el núcleo de virtualización. Gestiona el rootfs de Alpine, ejecuta comandos dentro del entorno PRoot y precarga APKINDEX desde el host Android.

### ⚙️ Métodos Clave

| Método | Función |
|--------|---------|
| `ensureDirectories()` | Crea estructura de directorios rootfs |
| `downloadAndExtractAlpine()` | Descarga y extrae Alpine Linux |
| `configureAlpineForInstall()` | Configura repositorios APK y precarga índices |
| `preLoadApkIndices()` | Descarga APKINDEX desde host (evita HTTPS en PRoot) |
| `runInProot(command)` | Ejecuta comando dentro del entorno PRoot |

> 💡 **Tip:** PRoot no traduce correctamente syscalls SSL/TLS. Por eso los APKINDEX se descargan desde el **host Android** (donde HTTPS funciona) y se depositan en `/var/cache/apk/` del rootfs. Dentro de PRoot se usa `apk update --no-network`.

---

## 🌐 Gateway HTTP

El **OpenClaw Gateway** es un servidor HTTP embebido que expone APIs REST y WebSocket para las plataformas.

### 🔗 Endpoints Principales

| Ruta | Método | Propósito |
|------|--------|-----------|
| `/health` | GET | Health-check del gateway |
| `/api/v1/execute` | POST | Ejecuta comandos en el entorno |
| `/ws` | WebSocket | Streaming de logs en tiempo real |

### 📡 Service Lifecycle

```
[App Inicia] → OpenClawGatewayService (Foreground)
                    │
                    ▼
              Configura puerto/token
                    │
                    ▼
              Inicia servidor HTTP
                    │
                    ▼
         ╔══════════════════════╗
         ║  Ciclo de vida:      ║
         ║  STARTING → READY    ║
         ║  → RESTARTING        ║
         ║  → FAILED / STOP     ║
         ╚══════════════════════╝
```

### 🔍 Diagnóstico

```bash
# Verificar health
curl http://localhost:8080/health

# Obtener logs del gateway (desde notificación)
# OpenClawLogsActivity muestra logs nativos persistentes
```

---

## 🖥️ Terminal

`OpenClawTerminalManager` gestiona sesiones de terminal interactiva dentro del rootfs PRoot.

### 📐 Componentes

| Componente | Archivo | Rol |
|-----------|---------|-----|
| `OpenClawTerminalManager` | `OpenClawTerminalManager.kt` | Gestión de sesiones TTY |
| `OpenClawTerminalActivity` | `OpenClawTerminalActivity.kt` | Actividad con TerminalView |
| `TerminalBridge` | `bridge/TerminalBridge.kt` | Puente JS ↔ terminal |
| `terminal-emulator.aar` | `libs/` | Librería de emulación terminal |
| `terminal-view.aar` | `libs/` | Vista de terminal Android |

---

## 🎨 Frontend React

La interfaz WebView está construida con React 19 + TypeScript, vite para build y vitest para testing.

### 📁 Estructura

```
android/www/src/
├── screens/       → Dashboard, Setup, Terminal, Logs, Settings*
├── components/    → 23 componentes reutilizables
├── hooks/         → useGatewayStatus, useInstallation, useLogs, useTerminal
├── api/           → Clientes HTTP para gateway y terminal
├── lib/           → bridge.ts, router.tsx, gateway.ts
├── installer/     → Tipos y utilidades del instalador
├── i18n/          → Español e Inglés
└── test/          → Tests con vitest
```

---

## 🔌 Bridge Kotlin ↔ JavaScript

La comunicación entre el mundo nativo (Kotlin) y la WebView (React) se realiza mediante `@JavascriptInterface`.

| Bridge | Métodos | Propósito |
|--------|---------|-----------|
| `SetupBridge` | 10 | Instalación, assets, fases |
| `GatewayBridge` | 6 | Gateway lifecycle, logs, token |
| `TerminalBridge` | 6 | Sesiones terminal, comandos |
| `SystemBridge` | 8 | Info sistema, tema, portapapeles |

---

## 🧪 Testing

| Tipo | Herramienta | Ubicación |
|------|------------|-----------|
| Kotlin Unit | JUnit 5 | `android/app/src/test/` |
| Android Instrumented | AndroidX Test | `android/app/src/androidTest/` |
| React Unit | Vitest + Testing Library | `android/www/src/test/` |

```bash
# Tests Kotlin
./gradlew test

# Tests React
cd android/www && pnpm test
```

---

## 📚 Documentos Relacionados

| Documento | Descripción |
|-----------|-------------|
| [ARQUITECTURA.md](../android/docs/ARQUITECTURA.md) | Diagrama de capas detallado |
| [BRIDGE.md](../android/docs/BRIDGE.md) | API completa del puente nativo |
| [GATEWAY.md](../android/docs/GATEWAY.md) | Gateway HTTP embebido |
| [INSTALACION.md](../android/docs/INSTALACION.md) | Flujo de instalación paso a paso |
| [REACT_FRONTEND.md](../android/docs/REACT_FRONTEND.md) | Frontend React y componentes |
| [TERMINAL.md](../android/docs/TERMINAL.md) | Terminal interactiva PRoot |
| [TESTING.md](TESTING.md) | Guía de testing completa |
| [REGLAS_CRITICAS.md](../android/docs/REGLAS_CRITICAS.md) | Reglas invariantes del sistema |

---

> 🔗 **Repositorio:** [github.com/user/openclaw-android](https://github.com/user/openclaw-android)
