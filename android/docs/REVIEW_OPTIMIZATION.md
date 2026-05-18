# Revisión y optimización

Este documento funciona como registro vivo de deuda técnica y criterios de revisión del módulo Android.

## Estado saludable

- Instalador modular separado por grupos.
- Bridge dividido por dominio.
- `ProcessSupervisor` centraliza procesos largos.
- Frontend WebView vive en `android/www` y se empaqueta con Gradle.
- Tests unitarios cubren scripts, terminal y layout runtime.

## Prioridad alta

- Mantener CI alineado con comandos reales disponibles en Gradle.
- Agregar tests cuando se modifique `BaseInstallScript`, `FrameworkInstallScript` o `PlatformInstallScript`.
- Revisar cualquier método nuevo de bridge por seguridad y serialización.
- Validar gateway en dispositivo físico después de cambios en proot o foreground service.

## Prioridad media

- Ampliar tests del frontend para flujos de instalación y eventos nativos.
- Reducir duplicación entre scripts legacy y scripts modulares si ambos siguen siendo necesarios.
- Documentar cada plataforma nueva en `PlatformRegistry`.
- Revisar strings hardcodeados de terminal y moverlos si crece la localización.

## Prioridad baja

- Mejorar reporte visual de logs largos.
- Agregar métricas de almacenamiento del rootfs.
- Documentar matriz de dispositivos probados.

## Checklist de review

- El cambio tiene verificación local o una razón clara para no tenerla.
- No introduce archivos ajenos al proyecto.
- No rompe comandos de README.
- No agrega métodos bridge sin docs.
- No cambia scripts de instalación sin actualizar troubleshooting.
- No modifica assets generados cuando corresponde editar fuente React.
