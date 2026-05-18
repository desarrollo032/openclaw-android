# Proceso de instalación

El setup prepara Alpine Linux y OpenClaw dentro del almacenamiento privado de la app. La UI lo presenta como wizard de tres pasos.

## Grupo 1: base

Responsables:

- `BaseEnvironmentInstaller`
- `BaseInstallScript`
- `AlpineDownloader`
- `TarExtractor`

Fases principales:

- `dirs`: directorios privados.
- `alpine`: descarga y extracción de Alpine `aarch64`.
- `arch`: detección ARM64.
- `apk_repos`: DNS y repositorios APK.
- `apk_update`: refresh de índice.
- `sys_deps`: `bash`, `ca-certificates`, `libstdc++`, `libgcc`, `curl`, `tar`, `xz`.

## Grupo 2: frameworks

Responsables:

- `FrameworkInstaller`
- `FrameworkInstallScript`

Instala Node.js manual bajo `/usr/local`, configura npm, instala pnpm y luego OpenClaw.

## Grupo 3: plataformas

Responsables:

- `PlatformPlugin`
- `PlatformRegistry`
- `OpenClawPlugin`
- `PlatformInstallScript`

Permite instalar plataformas opcionales sin bloquear el entorno base.

## Wizard

1. Instalación base y frameworks.
2. Selección e instalación de plataformas.
3. Estado listo y accesos a gateway/terminal.

## Progreso

Formato:

```text
PHASE:<phase>:<status>:<message>
```

Ejemplo:

```text
PHASE:sys_deps:step:Instalando bash
PHASE:sys_deps:ok:Dependencias de runtime instaladas
```

## Reintentos

El instalador debe ser idempotente. Si una fase ya está marcada como completa y sus dependencias siguen presentes, se salta. Si una instalación `apk` parece fallar, el script revalida con `apk info -e`.

## Verificación manual

Desde terminal de la app:

```sh
apk --version
node --version
npm --version
pnpm --version
openclaw --version
```

## Archivos clave

- `android/app/src/main/java/com/openclaw/android/installer/InstallationOrchestrator.kt`
- `android/app/src/main/java/com/openclaw/android/installer/group1/BaseInstallScript.kt`
- `android/app/src/main/java/com/openclaw/android/installer/group2/FrameworkInstallScript.kt`
- `android/app/src/main/java/com/openclaw/android/installer/group3/PlatformPlugin.kt`
- `android/app/src/main/java/com/openclaw/android/proot/OpenClawProot.kt`
