# Revisión y optimización

Registro vivo de deuda técnica y criterios de revisión del módulo Android.

## Estado saludable

- Instalador modular separado por grupos
- Bridge dividido por dominio
- `ProcessSupervisor` centraliza procesos largos
- Frontend WebView en `android/www`, empaquetado con Gradle
- Tests unitarios cubren scripts, terminal y layout runtime

## Prioridad alta

- Mantener CI alineado con comandos reales de Gradle
- Agregar tests al modificar `BaseInstallScript` o `FrameworkInstallScript`
- Revisar métodos nuevos de bridge por seguridad y serialización
- Validar gateway en dispositivo físico tras cambios en proot o foreground service

## Prioridad media

- Ampliar tests del frontend para flujos de instalación y eventos nativos
- Reducir duplicación entre scripts legacy y modulares
- Documentar cada plataforma nueva en `PlatformRegistry`
- Revisar strings hardcodeados de terminal

## Prioridad baja

- Mejorar reporte visual de logs largos
- Agregar métricas de almacenamiento del rootfs
- Documentar matriz de dispositivos probados

## Checklist de review

- Cambio verificado localmente o razón clara para no hacerlo
- No introduce archivos ajenos al proyecto
- No rompe comandos de README
- No agrega métodos bridge sin docs
- No cambia scripts de instalación sin actualizar troubleshooting
- No modifica assets generados cuando corresponde editar fuente React
