# 📦 Instalación

> El setup prepara **Alpine Linux** y **OpenClaw** dentro del almacenamiento privado de la app. La UI lo presenta como wizard progresivo.

![Alpine](https://img.shields.io/badge/Alpine-3.23-0D597F?style=flat&logo=alpinelinux)
![Node](https://img.shields.io/badge/Node.js-22-339933?style=flat&logo=nodedotjs)
![pnpm](https://img.shields.io/badge/pnpm-11-F69220?style=flat&logo=pnpm)

---

## 🧱 Grupos de instalación

### 🏠 Grupo 1 — Base

**Responsables**: `BaseEnvironmentInstaller`, `BaseInstallScript`, `AlpineDownloader`, `TarExtractor`

| Fase | Descripción |
|:-----|:------------|
| `dirs` 📁 | Directorios privados |
| `alpine` 🏔️ | Descarga + extracción de `alpine-minirootfs-3.23.4-aarch64.tar.gz` |
| `arch` 🔍 | Detección ARM64 |
| `apk_repos` 🌐 | DNS y repositorios APK |
| `apk_update` 🔄 | Refresh de índice APK |
| `sys_deps` 📦 | `bash`, `ca-certificates`, `libstdc++`, `libgcc`, `curl`, `tar`, `xz` |

### 🏠 Grupo 1 — Frameworks

**Responsables**: `FrameworkInstaller`, `FrameworkInstallScript`

Instala Node.js, npm y pnpm desde repositorios Alpine `v3.23`. Configura wrappers para proot. Luego instala OpenClaw.

### 🧩 Grupo 2 — Plataformas

**Responsables**: `PlatformPlugin`, `PlatformRegistry`, `OpenClawPlugin`

Plataformas opcionales instalables sin bloquear el entorno base.

---

## 🧭 Flujo del wizard

```
1️⃣ Instalación base + frameworks
           ↓
2️⃣ Selección e instalación de plataformas
           ↓
3️⃣ Estado listo → gateway + terminal
```

---

## 📊 Progreso

Formato estándar desde los scripts shell:

```
PHASE:sys_deps:step:Instalando bash
PHASE:sys_deps:ok:Dependencias de runtime instaladas
```

| Estado | Significado |
|:-------|:------------|
| `start` 🟡 | Iniciando fase |
| `step` 🔄 | Ejecutando paso |
| `ok` ✅ | Completado |
| `skip` ⏭️ | Saltado (ya completo) |
| `error` ❌ | Error |

---

## 🔁 Idempotencia

> 💡 El instalador debe ser **idempotente**. Si una fase ya está completa y sus dependencias siguen presentes, se salta. Si `apk add` parece fallar, se revalida con `apk info -e`.

---

## ✅ Verificación manual

```sh
apk --version    # 3.23.x
node --version   # 22.x
npm --version    # 10.x
pnpm --version   # 11.x
openclaw --version
```

---

## 📁 Archivos clave

| Archivo | Rol |
|:--------|:----|
| `installer/InstallationOrchestrator.kt` 🎯 | Coordinador de grupos |
| `installer/group1/BaseInstallScript.kt` 📜 | Script base Alpine |
| `installer/group1/FrameworkInstallScript.kt` 📜 | Script Node.js/pnpm |
| `installer/group2/PlatformPlugin.kt` 🔌 | Contrato de plataformas |
| `OpenClawInstaller.kt` 📦 | Fachada del instalador |
| `proot/OpenClawProot.kt` 🏗️ | Preparación proot y APKINDEX |
| `proot/InstallScript.kt` 📝 | Procesa plantillas `.sh` con placeholders |
