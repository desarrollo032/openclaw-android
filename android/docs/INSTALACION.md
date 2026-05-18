# Proceso de instalación

Instalar OpenClaw en Android implica preparar un entorno **Alpine Linux completo** usando **proot**, que permite ejecutar Linux sin permisos de root. La instalación está organizada en **3 grupos modulares**.

---

## Índice

- [Arquitectura: proot + Alpine](#arquitectura-proot--alpine)
- [Configuración de Gradle](#configuración-de-gradle)
- [Instalación modular — 3 grupos](#instalación-modular--3-grupos)
- [Wizard de instalación (UI React)](#wizard-de-instalación-ui-react)
- [Verificación post-instalación](#verificación-post-instalación)
- [Errores comunes](#errores-comunes)

---

## Arquitectura: proot + Alpine

| Componente | Propósito |
| --- | --- |
| **proot** | Traductor de llamadas al sistema que permite ejecutar Linux sin root. Usa `--link2symlink` (symlinks en filesystem Android) y `-0` (fake root compatible Samsung Knox). |
| **Alpine Linux** | Distribución Linux mínima (`~5 MB` base) que contiene `sh`, `apk`, y puede instalar Node.js. |
| **Node.js + npm** | Instalados dentro de Alpine mediante `apk add nodejs npm`. |
| **pnpm** | Instalado globalmente via npm para gestión de paquetes moderna. |
| **OpenClaw** | Instalado globalmente dentro de Alpine mediante `pnpm add -g openclaw@beta`. |

**No se necesita glibc, ni binarios ELF precompilados, ni payload-v2.tar.xz.** Todo el ecosistema corre dentro del Alpine vía proot.

---

## Configuración de Gradle

Para assets comprimidos dentro del APK, es recomendable configurar `noCompress` en `app/build.gradle.kts`:

```kotlin
androidResources {
    noCompress += listOf("xz", "gz", "tar", "tar.xz", "tar.gz")
}
```

---

## Instalación modular — 3 grupos

### Grupo 1 — Base (`BaseInstallScript`, `BaseEnvironmentInstaller`)

Prepara el entorno base Alpine Linux:

1. **Verificación de espacio** — se comprueba que haya al menos 500 MB libres.
2. **Verificación de red y proot** — se verifica que `libproot.so` esté presente y ejecutable, y que haya conexión a Internet.
3. **Descarga del rootfs Alpine** — se descarga Alpine minirootfs ARM64 desde dl-cdn.alpinelinux.org (con fallback HTTP).
4. **Extracción con symlinks** — se extrae el tar.gz preservando enlaces simbólicos (crítico: `bin/sh` → `busybox`). Se aplican permisos `+x` a todos los binarios en `bin/`, `sbin/`, `usr/bin/`, etc.
5. **Creación de directorios base** — se crean `/root`, `/tmp` y `/.l2s` (requerido por `--link2symlink`) dentro del rootfs.
6. **Sanity check** — se ejecuta `/bin/sh -c 'echo ok'` dentro de proot para verificar que el contenedor funciona.

### Grupo 2 — Frameworks (`FrameworkInstallScript`, `FrameworkInstaller`)

Instala Node.js, npm y OpenClaw dentro del Alpine:

1. **Instalación de Node.js y npm** — `apk add nodejs npm` dentro del Alpine.
2. **Instalación de pnpm** — `npm install -g pnpm` (gestor de paquetes moderno).
3. **Instalación de OpenClaw** — `pnpm add -g openclaw@beta` dentro del Alpine.
4. **Configuración del entorno** — `PATH`, `OPENCLAWHOME`, `TERM`.
5. **Ejecución de onboard** — `openclaw onboard` para completar la configuración inicial.
6. **Verificación** — `openclaw --version` para confirmar la instalación.
7. **Marcar instalación completa** — se persiste la flag de instalación.

### Grupo 3 — Plataformas (`PlatformInstallScript`, `PlatformPlugin`, `OpenClawPlugin`)

Plataformas OpenClaw opcionales:

1. **Selector de plataformas** (UI React) — el usuario elige qué plataformas instalar.
2. **Instalación** — `openclaw platforms install <id>` para cada plataforma seleccionada.
3. **Opcional** — el usuario puede saltar este paso y configurar plataformas después desde el dashboard.

---

## Wizard de instalación (UI React)

La pantalla de Setup muestra un **wizard de 3 pasos** con progreso en tiempo real:

### Paso 1: Instalación (Grupo 1 + Grupo 2)

```text
┌──────────────────────────────────┐
│  Instalación                     │
│                                  │
│  ┌────────────────────────────┐  │
│  │ Grupo 1: Base              │  │
│  │ ████████████░░░░ 75%       │  │
│  │ ✓ Alpine rootfs extraído   │  │
│  │ ✓ Directorios creados      │  │
│  │ ◌ Sanity check...          │  │
│  └────────────────────────────┘  │
│                                  │
│  ┌────────────────────────────┐  │
│  │ Grupo 2: Frameworks        │  │
│  │ ████████░░░░░░░░ 50%       │  │
│  │ ✓ Node.js instalado        │  │
│  │ ◌ Instalando pnpm...       │  │
│  └────────────────────────────┘  │
└──────────────────────────────────┘
```

- Cada grupo se muestra como `GroupCard` con su propia barra de progreso.
- Las fases (steps) se listan con iconos de estado: pendiente, activo, completado, error.

### Paso 2: Plataformas (Grupo 3, opcional)

```text
┌──────────────────────────────────┐
│  Selección de plataformas        │
│                                  │
│  ☑ openclaw-platform-chat       │
│  ☐ openclaw-platform-code      │
│  ☑ openclaw-platform-agent     │
│                                  │
│  [Omitir]     [Instalar (2)]    │
└──────────────────────────────────┘
```

- El usuario selecciona las plataformas deseadas.
- Puede omitir completamente este paso.

### Paso 3: Listo

```text
┌──────────────────────────────────┐
│  ✅ Instalación completada       │
│                                  │
│  Bases:     Grupo 1 ✓            │
│  Frameworks: Grupo 2 ✓           │
│  Plataformas: 2 instaladas       │
│                                  │
│  [Ir al Dashboard]               │
└──────────────────────────────────┘
```

---

## Verificación post-instalación

`isAlpineSetupComplete(context)` verifica:

- El rootfs Alpine existe y contiene `/bin/sh` ejecutable.
- `busybox` es ejecutable (target de `/bin/sh`).
- `libproot.so` está presente y es ejecutable en `nativeLibraryDir`.
- OpenClaw está instalado como módulo global de npm.

Si todo está en orden, se actualiza la flag de instalación en `SharedPreferences`.

---

## Errores comunes

| Error | Causa | Solución |
| --- | --- | --- |
| `No hay espacio suficiente` | Menos de 500 MB libres. | Liberar espacio y reintentar. |
| `proot error: execve: Permission denied` | `libproot.so` incorrecto o permisos insuficientes. | Verificar que proot esté en `nativeLibraryDir` y sea ejecutable. |
| `proot error: Function not implemented` | Flag `--change-id=0:0` en lugar de `-0`. | Usar `-0` (compatible Samsung Knox) en lugar de `--change-id=0:0`. |
| `apk: not found` | Alpine no se bootstrapó correctamente. | Reintentar instalación o reinstalar Alpine desde Ajustes. |
| `Connection refused (port 18789)` | Gateway no iniciado o Node.js no instalado. | Verificar instalación de Alpine + Node.js. |
| **Timeout en instalación** | Proceso bloqueado por más de 10 min. | `ProcessSupervisor` fuerza cleanup y muestra error claro. |
