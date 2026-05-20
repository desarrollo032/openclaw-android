# 🏗️ Arquitectura del sistema

> OpenClaw Android organizado en capas: **Kotlin nativo** ↔ **React WebView** ↔ **Alpine Linux** vía PRoot.

---

## 🗺️ Diagrama de capas

```
┌──────────────────────────────────────────────────────────┐
│                    React WebView UI                       │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌─────────────┐ │
│  │ Dashboard │ │   Setup  │ │  Terminal│ │  Settings*  │ │
│  │ Chat/Logs │ │  Memory  │ │  Skills  │ │  (8 pant.)  │ │
│  └──────────┘ └──────────┘ └──────────┘ └─────────────┘ │
│  ┌──────────────────────────────────────────────────┐    │
│  │ 23 componentes · 4 hooks · bridge.ts · i18n     │    │
│  └────────────────────────┬─────────────────────────┘    │
└───────────────────────────┼──────────────────────────────┘
                            │ window.OpenClaw
┌───────────────────────────┴──────────────────────────────┐
│                 AndroidBridge (Kotlin)                     │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌────────────┐  │
│  │  Setup   │ │ Gateway  │ │ Terminal │ │   System   │  │
│  │  Bridge  │ │  Bridge  │ │  Bridge  │ │   Bridge   │  │
│  └──────────┘ └──────────┘ └──────────┘ └────────────┘  │
│  ┌──────────────────────────────────────────────────┐    │
│  │  Services · Managers · Instalador · Logger       │    │
│  └──────────────────────────────────────────────────┘    │
└──────────────────────────────────────────────────────────┘
┌──────────────────────────────────────────────────────────┐
│              Alpine rootfs via PRoot                       │
│         OpenClaw · Node.js · pnpm · Plataformas          │
└──────────────────────────────────────────────────────────┘
┌──────────────────────────────────────────────────────────┐
│     Utilidades · Visor de logs · Scripts PRoot           │
└──────────────────────────────────────────────────────────┘
```

---

## 🚀 Flujo de inicio

```
MainActivity → OpenClawDashboardActivity
                    ↓
         WebView + AndroidBridge
                    ↓
         assets/www/index.html → React
                    ↓
         Consulta: setup, gateway, terminal, sistema
```

---

## 🧱 Componentes clave del sistema

| Componente | Rol |
|:-----------|:----|
| `OpenClawProot` | Prepara comandos PRoot, variables de entorno y rutas privadas |
| `ProcessSupervisor` | Timeouts, reinicios y limpieza de procesos |
| `OpenClawGatewayService` | Foreground service del gateway HTTP |
| `OpenClawInstaller` | Fachada del instalador (delega en `InstallationOrchestrator`) |
| `OpenClawTerminalManager` | Gestión de sesiones PTY (máx. 4) |
| `OpenClawLogger` | Logs con throttling y redacción de tokens |
| `OpenClawLogsActivity` | Visor nativo de logs persistentes |
| `OpenClawExtensions` | Utilidades: `isGatewayAlive()`, `deleteRecursivelySafe()` |
| `InstallScript` | Procesa plantillas `.sh` con placeholders `{{...}}` |
| `InstallPhaseTracker` | Seguimiento de fases de instalación |

---

## 📦 Instalación modular

| Grupo | Contenido | Responsables |
|:------|:----------|:-------------|
| **1 — Entorno** | Alpine + Node.js + npm + pnpm | `BaseEnvironmentInstaller`, `FrameworkInstaller` |
| **2 — Plataformas** | Plataformas opcionales | `PlatformPlugin`, `OpenClawPlugin` |

`InstallationOrchestrator` decide qué grupo ejecutar, emite progreso y mantiene el estado de cada grupo.

---

## 🌐 Gateway states

| Estado | Descripción |
|:-------|:------------|
| `STARTING` | Iniciando proceso |
| `READY` | Gateway operativo |
| `RESTARTING` | Reiniciando |
| `FAILED` | Error irrecuperable |

> Los logs pasan por `OpenClawLogger` con throttling. Los tokens **nunca** se registran completos.

---

## 🖥️ Terminal

`OpenClawTerminalActivity` + `OpenClawTerminalManager` + AARs de Termux → sesiones PTY.
Hasta **4 sesiones simultáneas** independientes.

---

## 🎨 Frontend

```
www/src/
├── screens/      → 16 pantallas (Dashboard, Setup, Terminal, Logs, Settings*, etc.)
├── components/   → 23 componentes reutilizables
├── hooks/        → 4 hooks compartidos (useGatewayStatus, useInstallation, etc.)
├── lib/          → bridge.ts, router.tsx, gateway.ts
├── api/          → Clientes HTTP para gateway y terminal
├── installer/    → Tipos y utilidades del instalador
├── i18n/         → Traducciones español/inglés
└── test/         → Tests con Vitest
```

---

## 📐 Reglas de diseño

| Regla | Descripción |
|:------|:------------|
| 🧠 **Kotlin decide** | Procesos, archivos y permisos |
| 🎨 **React decide** | Navegación, presentación y estado de UI |
| 🔌 **Bridge transporta** | Comandos pequeños y JSON serializable |
| 📜 **Scripts shell** | Idempotentes, reportan `PHASE:<key>:<status>:<message>` |
| 📝 **Documentación viva** | Se actualiza cuando cambia cualquier contrato entre capas |

---

## 📚 Documentos relacionados

- [📦 Instalación detallada](instalacion.md)
- [🔌 API del bridge](puente.md)
- [🌐 Gateway](gateway.md)
- [🖥️ Terminal](terminal.md)
- [🎨 Frontend](frontend.md)
- [📐 Reglas críticas](referencia/reglas-criticas.md)
