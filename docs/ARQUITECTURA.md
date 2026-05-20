# 🏗️ Arquitectura del sistema

> OpenClaw Android organizado en capas: **Kotlin nativo** ↔ **React WebView** ↔ **Alpine Linux**.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat&logo=kotlin)
![React](https://img.shields.io/badge/React-19-61DAFB?style=flat&logo=react)
![Alpine](https://img.shields.io/badge/Alpine-3.23-0D597F?style=flat&logo=alpinelinux)
![MinSDK](https://img.shields.io/badge/minSdk-31-44CC11?style=flat&logo=android)

---

## 🗺️ Diagrama de capas

```
┌─────────────────────────────────────────────────────┐
│                  React WebView UI                    │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌────────┐ │
│  │ Dashboard │ │   Setup  │ │  Terminal│ │Settings│ │
│  │ Chat/Logs │ │  Memory  │ │  Skills  │ │  ...*  │ │
│  └──────────┘ └──────────┘ └──────────┘ └────────┘ │
│  ┌──────────────────────────────────────────────┐   │
│  │ 23 Components · 4 Hooks · bridge.ts · i18n   │   │
│  └──────────────────────┬───────────────────────┘   │
└─────────────────────────┼───────────────────────────┘
                          │ window.OpenClaw
┌─────────────────────────┴───────────────────────────┐
│             AndroidBridge (Kotlin)                    │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌────────┐ │
│  │  Setup   │ │ Gateway  │ │ Terminal │ │ System │ │
│  │  Bridge  │ │  Bridge  │ │  Bridge  │ │ Bridge │ │
│  └──────────┘ └──────────┘ └──────────┘ └────────┘ │
│  ┌─────────────────────────────────────────────┐    │
│  │  Services · Managers · Instalador · Logger  │    │
│  └─────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────┐
│           Alpine rootfs via proot                     │
│       OpenClaw · Node.js · pnpm · Plataformas       │
└─────────────────────────────────────────────────────┘
┌─────────────────────────────────────────────────────┐
│   Utilities · Logs Viewer · Proot Scripts            │
└─────────────────────────────────────────────────────┘
```

---

## 🚀 Inicio de app

```
MainActivity → OpenClawDashboardActivity
                    ↓
         WebView + AndroidBridge bridge
                    ↓
         assets/www/index.html → React
                    ↓
         Consulta setup, gateway, terminal, sistema
```

---

## 🧱 Instalación

| Grupo | Contenido | Responsables |
|:------|:----------|:-------------|
| **1** 🏠 | Alpine + Node.js + npm + pnpm | `BaseEnvironmentInstaller`, `FrameworkInstaller` |
| **2** 🧩 | Plataformas opcionales | `PlatformPlugin`, `OpenClawPlugin` |

> 💡 `InstallationOrchestrator` decide qué grupo ejecutar, emite progreso y mantiene `GroupProgress`.

---

## ⚙️ Componentes clave

| Componente | Rol |
|:-----------|:----|
| `OpenClawProot` 🏗️ | Prepara comandos proot, variables de entorno y rutas privadas |
| `ProcessSupervisor` ⏱️ | Timeouts, reinicios, limpieza de procesos |
| `OpenClawGatewayService` 🌐 | Foreground service del gateway |
| `OpenClawInstaller` 📦 | Fachada del instalador (delega en `InstallationOrchestrator`) |
| `OpenClawTerminalManager` 🖥️ | Gestión de sesiones PTY (máx 4) |
| `OpenClawLogger` 📋 | Logs con throttling y redacción de tokens |
| `OpenClawLogsActivity` 👁️ | Visor nativo de logs persistentes |
| `OpenClawExtensions` 🛠️ | Utilidades: `isGatewayAlive()`, `deleteRecursivelySafe()` |
| `InstallScript` 📜 | Procesa plantillas `.sh` con placeholders `{{...}}` |
| `InstallPhaseTracker` 📊 | Seguimiento de fases de instalación |

---

## 🌐 Gateway states

| Estado | Descripción |
|:-------|:------------|
| 🔄 `STARTING` | Iniciando proceso |
| ✅ `READY` | Gateway operativo |
| 🔁 `RESTARTING` | Reiniciando |
| ❌ `FAILED` | Error irrecuperable |

> ⚠️ Logs con throttling vía `OpenClawLogger`. **Tokens no se registran completos**.

---

## 🖥️ Terminal

`OpenClawTerminalActivity` + `OpenClawTerminalManager` + AARs de Termux → sesiones PTY. Hasta **4 sesiones simultáneas**.

---

## 🎨 Frontend

```
android/www/src/
├── screens/      → 16 pantallas
├── components/   → 23 componentes reutilizables
├── hooks/        → 4 hooks compartidos
├── lib/          → bridge.ts, router.tsx, api
├── i18n/         → es/en
└── installer/    → tipos y hooks del setup
```

---

## 📐 Reglas de diseño

- 🧠 **Kotlin** decide procesos, archivos y permisos
- 🎨 **React** decide navegación, presentación y estado de UI
- 🔌 **Bridge** transporta comandos pequeños y JSON serializable
- 📜 **Scripts shell** idempotentes, reportan `PHASE:<key>:<status>:<message>`
- 📝 La **documentación** se actualiza cuando cambia cualquier contrato entre capas
