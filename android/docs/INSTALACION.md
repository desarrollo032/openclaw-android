# Instalación

El setup prepara Alpine Linux y OpenClaw dentro del almacenamiento privado de la app. La UI lo presenta como wizard progresivo.

## Grupos de instalación

### Grupo 1 — Base

Responsables: `BaseEnvironmentInstaller`, `BaseInstallScript`, `AlpineDownloader`, `TarExtractor`

| Fase | Descripción |
|---|---|
| `dirs` | Directorios privados |
| `alpine` | Descarga y extracción de `alpine-minirootfs-3.23.4-aarch64.tar.gz` |
| `arch` | Detección ARM64 |
| `apk_repos` | DNS y repositorios APK |
| `apk_update` | Refresh de índice APK |
| `sys_deps` | `bash`, `ca-certificates`, `libstdc++`, `libgcc`, `curl`, `tar`, `xz` |

### Grupo 1 — Frameworks

Responsables: `FrameworkInstaller`, `FrameworkInstallScript`

Instala Node.js, npm y pnpm desde repositorios Alpine `v3.23`. Configura wrappers para proot. Luego instala OpenClaw.

### Grupo 2 — Plataformas

Responsables: `PlatformPlugin`, `PlatformRegistry`, `OpenClawPlugin`

Plataformas opcionales instalables sin bloquear el entorno base.

## Flujo del wizard

1. Instalación base + frameworks
2. Selección e instalación de plataformas
3. Estado listo con accesos a gateway y terminal

## Progreso

Formato estándar desde los scripts shell:

```
PHASE:sys_deps:step:Instalando bash
PHASE:sys_deps:ok:Dependencias de runtime instaladas
```

Estados: `start`, `step`, `ok`, `skip`, `error`

## Idempotencia

El instalador debe ser idempotente. Si una fase ya está completa y sus dependencias siguen presentes, se salta. Si `apk add` parece fallar, se revalida con `apk info -e`.

## Verificación manual

```sh
apk --version
node --version
npm --version
pnpm --version
openclaw --version
```

## Archivos clave

| Archivo | Rol |
|---|---|
| `installer/InstallationOrchestrator.kt` | Coordinador de grupos |
| `installer/group1/BaseInstallScript.kt` | Script base Alpine |
| `installer/group1/FrameworkInstallScript.kt` | Script Node.js/pnpm |
| `installer/group2/PlatformPlugin.kt` | Contrato de plataformas |
| `OpenClawInstaller.kt` | Fachada del instalador (delega en `InstallationOrchestrator`) |
| `proot/OpenClawProot.kt` | Preparación proot y APKINDEX |
| `proot/InstallScript.kt` | Procesa plantillas `.sh` (placeholders `{{...}}`) |
