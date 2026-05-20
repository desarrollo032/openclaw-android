# 📜 CHANGELOG

> Registro de cambios del proyecto OpenClaw Android.

![GitHub](https://img.shields.io/badge/releases-1-FF6600?style=flat&logo=github)

---

## [Unreleased]

### 📝 Documentación

- Rediseño completo de toda la documentación con estilo moderno (emojis, badges, diagramas ASCII)
- Documentadas clases faltantes: `OpenClawLogsActivity`, `OpenClawExtensions`, `OpenClawInstaller`, `proot/InstallScript`
- Corregido `GatewayState` enum en docs (`STOPPED`/`ERROR` → `RESTARTING`/`FAILED`)
- Eliminada referencia obsoleta a `PlatformInstallScript`
- Diagrama de capas expandido con componentes React

### 🐛 Fixes

- Corregida instalación de Alpine en flujo de 2 grupos (precarga de APKINDEX desde host Android)

---

## [0.1.0] - 2024-01-XX

### 🚀 Features

- Instalador modular en 2 grupos (base + plataformas)
- Bridge Android-React con 4 dominios (Setup, Gateway, Terminal, System)
- Gateway como foreground service con health-check
- Terminal PTY nativa (Termux AARs, hasta 4 sesiones)
- Frontend React 19 + Vite 7 + Tailwind CSS 4
- Soporte multi-idioma (es/en)
- Selector de canales (estable/beta)
- Sistema de plataformas plugin
- PRoot con Alpine 3.23 aarch64
- Notificaciones de estado del gateway
- Logs persistentes con visor nativo

### 🧪 Testing

- Tests unitarios de bridge Android
- Tests de scripts de instalación
- Tests de terminal y layout runtime
- Tests de frontend React (Vitest + Testing Library)
