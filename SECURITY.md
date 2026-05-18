# Política de seguridad

OpenClaw Android ejecuta herramientas de desarrollo dentro de un rootfs Alpine gestionado por la app. El objetivo de seguridad principal es aislar y supervisar procesos locales, no ofrecer un sandbox de alta seguridad frente a código malicioso.

## Versiones con soporte

El soporte activo se concentra en la rama `main` y en los tags publicados en GitHub Releases. Las builds debug generadas por CI son artefactos de validación y no equivalen a una distribución firmada de producción.

## Reporte de vulnerabilidades

No abras issues públicos con secretos, tokens, payloads explotables o instrucciones de abuso. Reporta de forma privada al mantenedor del repositorio con:

- Versión o commit afectado.
- Dispositivo, versión de Android y ABI.
- Pasos de reproducción.
- Logs mínimos necesarios, con tokens redactados.
- Impacto esperado y alcance.

## Superficie sensible

- `window.OpenClaw`, el bridge JavaScript expuesto al WebView.
- Gateway local y token de autenticación.
- Terminal PTY y comandos ejecutados dentro de Alpine.
- Instalador proot/Alpine y scripts `apk`, Node.js, npm y pnpm.
- Manejo de archivos importados por el usuario.
- Logs persistidos en almacenamiento privado de la app.

## Controles actuales

- Gateway ejecutado como foreground service.
- `ProcessSupervisor` para timeouts, límites de reinicio, limpieza de procesos y throttling de logs.
- Token local para llamadas al gateway.
- Redacción de tokens conocidos en logs.
- Rootfs bajo almacenamiento privado de la app.
- Bridge dividido por dominios: setup, gateway, terminal y sistema.

## Fuera de alcance

- Dispositivos rooteados o comprometidos.
- Código arbitrario que el usuario decide instalar dentro de Alpine.
- Secretos pegados manualmente en terminal o logs.
- Builds modificadas fuera del repositorio.
- Vulnerabilidades en dependencias upstream que no tengan parche disponible.

## Recomendaciones para cambios

- No expongas métodos de bridge que ejecuten comandos sin validación clara.
- No registres tokens, rutas sensibles o contenido completo de archivos de usuario.
- Evita abrir puertos externos; el gateway debe seguir siendo local.
- Mantén scripts de instalación idempotentes y con errores explícitos por fase.
- Verifica cambios de seguridad con tests o una reproducción manual documentada.
