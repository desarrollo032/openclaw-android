# Historial de cambios

Este changelog resume los cambios documentados del repositorio actual. Las fechas usan formato `AAAA-MM-DD`.

## Sin publicar

### Cambiado

- Documentación del repositorio sincronizada con la arquitectura actual: Android nativo, Alpine/proot, instalador por grupos, React WebView, gateway y terminal.
- Limpieza de archivos Markdown que eran prompts o memoria de agente y no documentación del proyecto.

### Corregido

- El instalador Alpine revalida `apk info -e "$pkg"` después de `apk add` para no marcar como fallidos paquetes que sí quedaron instalados bajo proot.
- Eliminados casts redundantes en `InstallationOrchestrator`.
- Corregida numeración Markdown en `docs/troubleshooting.md`.

## 2026-05-18

### Añadido

- Instalador modular en tres grupos:
  - Grupo 1: Alpine, DNS, repositorios APK y dependencias base.
  - Grupo 2: Node.js, npm, pnpm y OpenClaw.
  - Grupo 3: plataformas opcionales mediante `PlatformPlugin`.
- UI de instalación con tarjetas de grupo, lista de fases, progreso y selector de plataformas.
- Bridge Android/React dividido por setup, gateway, terminal y sistema.
- Terminal PTY multi-sesión con límite de cuatro sesiones.
- Gateway supervisado como foreground service.

### Cambiado

- Frontend migrado a React 19, Vite 7 y Tailwind CSS 4 dentro de `android/www`.
- Gradle construye el frontend con `:app:buildWebUI` y copia `dist/` a `assets/www`.
- Documentación técnica movida a `docs/` y `android/docs/`.

### Corregido

- Rutas de assets web embebidos en `android/app/src/main/assets/www`.
- Manejo de logs y timeouts de procesos largos mediante `ProcessSupervisor`.
- Pruebas unitarias para scripts de instalación, terminal, layout runtime y extracción.
