# 🔬 Informe de investigación

> Estado: **Archivado** — Reporte histórico de investigación técnica.
> Fecha: 2024-03

---

Este documento recopila los hallazgos de investigación sobre **ejecución de entornos Linux en Android sin root**, con foco en PRoot, Alpine Linux y las limitaciones del sandboxing de Android moderno.

---

## 🎯 Objetivo

Ejecutar un **entorno Linux completo** (Node.js, npm, herramientas) sobre Android **sin root** ni permisos especiales, usando:

- `PRoot` — virtualización de syscalls a nivel de usuario
- `Alpine Linux` — distribución mínima (~5 MB rootfs)
- `WebView` — interfaz nativa Android con React
- `Foreground Service` — persistencia en segundo plano

---

## 🧪 Hallazgos técnicos

### 1. PRoot en Android

PRoot funciona en Android sin modificaciones, compilado estáticamente para ARM64.

| Aspecto | Resultado |
|:--------|:----------|
| Compilación | Estática (musl) — sin dependencias |
| Syscalls | `ptrace` para interceptación |
| Rendimiento | ~95 % de CPU nativa, ~70 % en I/O |
| Limitación | **SSL/TLS no funciona** — syscalls `connect` con puertos 443 fallan |

> ⚠️ **Implicación:** Todo `apk add` que requiera HTTPS debe precargar índices desde el host Android.

### 2. Alpine Linux como base

Alpine con `apk` es ideal por su tamaño mínimo (~5 MB rootfs). Los paquetes se verifican mediante firma DSA incluso vía HTTP.

### 3. Node.js en entornos confinados

Node.js 22.x funciona dentro de PRoot sin problemas: `require`, `fs`, `net`, `child_process` son funcionales. npm/pnpm operativos. No hay acceso a `/dev/`.

### 4. Gateway HTTP embebido

Servidor HTTP liviano dentro del rootfs Alpine, accesible desde la app Android vía localhost.

| Característica | Detalle |
|:---------------|:--------|
| Puerto | 8080 (configurable) |
| Protocolo | HTTP (localhost, no requiere TLS) |
| Endpoints | `/health`, `/api/v1/execute`, `/ws` |
| Token | Autenticación vía token generado al inicio |

### 5. Foreground Service

Android 8+ requiere foreground service con notificación persistente para procesos en segundo plano.

---

## 🔬 Experimentos realizados

| Experimento | Resultado |
|:------------|:----------|
| HTTPS dentro de PRoot | ❌ Falla — requiere precarga de índices |
| Instalación de paquetes Alpine | ✅ Funcional con índices precargados |
| Servidor HTTP en PRoot | ✅ Accesible desde Android vía localhost |
| Múltiples sesiones terminal | ✅ 3 sesiones simultáneas independientes |

---

## 📊 Conclusiones

| Componente | Estado | Confianza |
|:-----------|:--------|:----------|
| PRoot en Android | ✅ Funcional | Alta |
| Alpine + PRoot | ✅ Funcional | Alta |
| Node.js en PRoot | ✅ Funcional | Alta |
| Gateway HTTP | ✅ Funcional | Alta |
| Terminal TTY | ✅ Funcional | Alta |
| HTTPS en PRoot | ❌ No soportado | Definitiva |
| Sesiones múltiples | ✅ Funcional | Alta |
| Persistencia 2do plano | ✅ Funcional | Media (depende del OEM) |

---

> 🔗 **Documentos relacionados:** [Instalación](../instalacion.md) · [Arquitectura](../arquitectura.md)
