# 📦 Instalación

> El wizard de instalación prepara **Alpine Linux**, **Node.js** y **OpenClaw** dentro del almacenamiento privado de la app.

---

## 🧱 Grupos de instalación

### 🏠 Grupo 1 — Entorno base

**Responsables**: `BaseEnvironmentInstaller`, `BaseInstallScript`, `AlpineDownloader`, `TarExtractor`

| Fase | Descripción |
|:-----|:------------|
| `dirs` | Creación de directorios privados |
| `alpine` | Descarga y extracción de `alpine-minirootfs-3.23.4-aarch64.tar.gz` |
| `arch` | Detección de arquitectura ARM64 |
| `apk_repos` | Configuración de DNS y repositorios APK |
| `apk_update` | Actualización de índice APK |
| `sys_deps` | Instalación de dependencias: `bash`, `ca-certificates`, `libstdc++`, `libgcc`, `curl`, `tar`, `xz` |

### ⚡ Grupo 1 — Frameworks

**Responsables**: `FrameworkInstaller`, `FrameworkInstallScript`

Instala Node.js, npm y pnpm desde repositorios Alpine `v3.23`. Configura wrappers para PRoot y luego instala OpenClaw.

### 🧩 Grupo 2 — Plataformas

**Responsables**: `PlatformPlugin`, `PlatformRegistry`, `OpenClawPlugin`

Plataformas opcionales que se instalan sin bloquear el entorno base.

---

## 🧭 Flujo del wizard

```
1. Instalación base + frameworks
           ↓
2. Selección e instalación de plataformas
           ↓
3. Estado listo → gateway + terminal
```

---

## 📊 Formato de progreso

Los scripts shell emiten progreso en formato estándar:

```
PHASE:sys_deps:step:Instalando bash
PHASE:sys_deps:ok:Dependencias de runtime instaladas
```

| Estado | Significado |
|:-------|:------------|
| `start` | Iniciando fase |
| `step` | Ejecutando paso |
| `ok` | Completado |
| `skip` | Saltado (ya completo) |
| `error` | Error en la fase |

---

## 🔁 Idempotencia

El instalador es **idempotente**: si una fase ya está completa y sus dependencias siguen presentes, se salta automáticamente. Si `apk add` parece fallar, se revalida con `apk info -e`.

---

## ⚠️ PRoot y HTTPS

PRoot **no traduce correctamente** las syscalls SSL/TLS. Por esta razón:

- Los índices APK se descargan desde el **host Android** (donde HTTPS funciona)
- Se depositan en `/var/cache/apk/` del rootfs
- Dentro de PRoot se usa `apk update --no-network`

---

## ✅ Verificación manual

```sh
# Dentro del entorno PRoot
apk --version    # 3.23.x
node --version   # 22.x
npm --version    # 10.x
pnpm --version   # 11.x
openclaw --version
```

---

## 📁 Archivos clave del instalador

| Archivo | Rol |
|:--------|:----|
| `installer/InstallationOrchestrator.kt` | Coordinador de grupos de instalación |
| `installer/group1/BaseInstallScript.kt` | Script base de Alpine |
| `installer/group1/FrameworkInstallScript.kt` | Script de Node.js/pnpm |
| `installer/group2/PlatformPlugin.kt` | Contrato de plataformas |
| `OpenClawInstaller.kt` | Fachada pública del instalador |
| `proot/OpenClawProot.kt` | Preparación de PRoot y APKINDEX |
| `proot/InstallScript.kt` | Procesa plantillas `.sh` con placeholders |

---

## 📚 Documentos relacionados

- [🚀 Guía rápida](guia-rapida.md)
- [🏗️ Arquitectura](arquitectura.md)
- [🔧 Troubleshooting](troubleshooting.md)
