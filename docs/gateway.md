# 🌐 Gateway

> El gateway ejecuta OpenClaw dentro de Alpine y mantiene un endpoint HTTP local para la UI.
> Android lo maneja como **foreground service** con notificación persistente.

---

## 🧩 Componentes

| Componente | Rol |
|:-----------|:----|
| `OpenClawGatewayService` | Lifecycle, notificación, proceso y health-check |
| `GatewayBridge` | API bridge para React |
| `OpenClawProot` | Construcción del comando PRoot |
| `ProcessSupervisor` | Reinicios, timeouts, cleanup y logs |

---

## 🔄 Ciclo de vida

```
React → startGateway()
           ↓
OpenClawGatewayService (foreground)
           ↓
OpenClawProot → comando proot
           ↓
ProcessSupervisor monitorea
           ↓
Bridge expone estado, URL, token, logs
```

---

## 🚦 Estados del gateway

| Estado | Descripción |
|:-------|:------------|
| `STARTING` | Iniciando proceso |
| `READY` | Gateway operativo y accesible |
| `RESTARTING` | Reiniciando (con límite de reintentos) |
| `FAILED` | Error irrecuperable |

> `ProcessSupervisor` limita los reinicios por ventana temporal. Al alcanzar el límite, el gateway se detiene hasta intervención del usuario.

---

## 🔗 Endpoints

| Ruta | Método | Propósito |
|:-----|:-------|:----------|
| `/health` | GET | Health-check del gateway |
| `/api/v1/execute` | POST | Ejecuta comandos en el entorno |
| `/ws` | WebSocket | Streaming de logs en tiempo real |

---

## 📋 Logs

Los logs pasan por `OpenClawLogger` con **throttling** para no saturar la UI ni el disco.

- Los **tokens de acceso se redactan automáticamente**
- `OpenClawLogsActivity` es un visor nativo accesible desde la **notificación del foreground service**
- Permite copiar y limpiar logs persistentes

---

## 🔍 Diagnóstico

```sh
# Desde terminal PRoot
openclaw --version

# Verificar health del gateway
curl http://127.0.0.1:18789/health
```

```kotlin
// Desde el bridge
getGatewayState()    // STARTING | READY | RESTARTING | FAILED
getGatewayUrl()      // http://127.0.0.1:18789
getGatewayUptime()   // "2h 15m"
getGatewayLogs()     // Últimos 200 logs
```

---

## 📐 Reglas

| Regla | Descripción |
|:------|:------------|
| 🔒 **Sin exposición externa** | No abrir a interfaces externas sin diseño de seguridad explícito |
| 🔑 **Token local** | Redactado en logs. No se registra completo |
| 🧹 **Cleanup** | `ProcessSupervisor.kill("gateway")` para cierre controlado |
| 🚫 **No duplicar lógica** | La lógica de proceso solo vive en el service |
| ✅ **Validar Node.js** | El gateway debe verificar que Node.js esté instalado antes de iniciar |

---

## 📚 Documentos relacionados

- [🔌 API del bridge](puente.md)
- [🏗️ Arquitectura](arquitectura.md)
- [🔧 Troubleshooting](troubleshooting.md)
- [🔒 Seguridad](seguridad.md)
