# 📜 Historial de cambios

> Registro de versiones del proyecto OpenClaw Android.

---

## [No publicado]

### Documentación

- Rediseño completo de la documentación con estructura unificada
- Documentadas clases faltantes: `OpenClawLogsActivity`, `OpenClawExtensions`, `OpenClawInstaller`, `proot/InstallScript`
- Corregido `GatewayState` enum en docs (`STOPPED`/`ERROR` → `RESTARTING`/`FAILED`)
- Diagrama de capas expandido con componentes React

### Correcciones

- Corregida instalación de Alpine en flujo de 2 grupos (precarga de APKINDEX desde host Android)

---

## [0.1.0] — 2024-01-XX

### Funcionalidades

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

### Testing

- Tests unitarios de bridge Android
- Tests de scripts de instalación
- Tests de terminal y layout runtime
- Tests de frontend React (Vitest + Testing Library)

---

## 📚 Documentos relacionados

- [📦 Guía de versionado](guias/versionado.md)
- [🚀 Guía rápida](guia-rapida.md)
