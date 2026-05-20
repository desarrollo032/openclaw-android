# 🌐 Gateway

> El gateway ejecuta OpenClaw dentro de Alpine y mantiene un endpoint local para la UI. Android lo maneja como **foreground service**.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat&logo=kotlin)
![Foreground Service](https://img.shields.io/badge/-Foreground%20Service-44CC11?style=flat)

---

## 🧩 Componentes

| Componente | Rol |
|:-----------|:----|
| `OpenClawGatewayService` 🛠️ | Lifecycle, notificación, proceso, health-check |
| `GatewayBridge` 🔌 | API para React |
| `OpenClawProot` 🏗️ | Construcción del comando proot |
| `ProcessSupervisor` ⏱️ | Reinicios, timeouts, cleanup, logs |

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

## 🚦 Estados

| Estado | Descripción |
|:-------|:------------|
| 🔄 `STARTING` | Iniciando proceso |
| ✅ `READY` | Gateway operativo |
| 🔁 `RESTARTING` | Reiniciando |
| ❌ `FAILED` | Error irrecuperable |

> 💡 `ProcessSupervisor` limita reinicios por ventana temporal. Al alcanzar el límite, el gateway se detiene hasta intervención del usuario.

---

## 📋 Logs

Los logs pasan por `OpenClawLogger` con **throttling** para no saturar UI ni disco. Los **tokens no se registran completos**.

`OpenClawLogsActivity` es un visor nativo de estos logs, accesible desde la **notificación del foreground service**. Permite copiar y limpiar los logs persistentes.

---

## 🔍 Diagnóstico

```sh
# Desde terminal proot
openclaw --version
```

```kotlin
// Desde bridge
getGatewayState()    // STARTING | READY | RESTARTING | FAILED
getGatewayUrl()      // http://127.0.0.1:18789
getGatewayUptime()   // "2h 15m"
getGatewayLogs()     // Últimos 200 logs
```

---

## 📐 Reglas

| Regla | Descripción |
|:------|:------------|
| 🔒 **Sin exposición externa** | No abrir a interfaces externas sin diseño de seguridad |
| 🔑 **Token local** | Redactado en logs |
| 🧹 **Cleanup** | `ProcessSupervisor.kill("gateway")` para cierre controlado |
| 🚫 **No duplicar** | Lógica de proceso solo en el service |
