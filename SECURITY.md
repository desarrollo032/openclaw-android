# Política de seguridad

OpenClaw Android ejecuta herramientas de desarrollo dentro de un rootfs Alpine. El objetivo es aislar y supervisar procesos locales, no ofrecer un sandbox de alta seguridad frente a código malicioso.

## Versiones con soporte

El soporte activo se concentra en `main` y en tags publicados en GitHub Releases. Las builds debug de CI son artefactos de validación, no una distribución firmada de producción.

## Reporte de vulnerabilidades

No abras issues públicos con secretos, tokens, payloads explotables o instrucciones de abuso. Reporta de forma privada al mantenedor con:

- Versión o commit afectado
- Dispositivo, versión de Android y ABI
- Pasos de reproducción
- Logs mínimos (tokens redactados)
- Impacto esperado y alcance

## Superficie sensible

- `window.OpenClaw` — bridge JavaScript expuesto al WebView
- Gateway local y token de autenticación
- Terminal PTY y comandos dentro de Alpine
- Instalador proot/Alpine y scripts apk/Node.js/npm/pnpm
- Archivos importados por el usuario
- Logs persistidos en almacenamiento privado

## Controles actuales

- Gateway como foreground service
- `ProcessSupervisor` para timeouts, límites de reinicio y throttling de logs
- Token local para llamadas al gateway
- Redacción de tokens conocidos en logs
- Rootfs bajo almacenamiento privado de la app
- Bridge dividido por dominios: setup, gateway, terminal, sistema

## Fuera de alcance

- Dispositivos rooteados o comprometidos
- Código arbitrario que el usuario instala dentro de Alpine
- Secretos pegados manualmente en terminal o logs
- Builds modificadas fuera del repositorio
- Vulnerabilidades upstream sin parche disponible

## Recomendaciones

- No expongas métodos de bridge que ejecuten comandos sin validación
- No registres tokens, rutas sensibles o contenido completo de archivos
- Mantén el gateway local (no abrir puertos externos)
- Mantén scripts de instalación idempotentes con errores explícitos por fase
