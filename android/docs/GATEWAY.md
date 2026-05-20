# Gateway

El gateway ejecuta OpenClaw dentro de Alpine y mantiene un endpoint local para la UI. Android lo maneja como foreground service para sobrevivir en segundo plano.

## Componentes

| Componente | Rol |
|---|---|
| `OpenClawGatewayService` | Lifecycle, notificación, proceso, health-check |
| `GatewayBridge` | API para React |
| `OpenClawProot` | Construcción del comando proot |
| `ProcessSupervisor` | Reinicios, timeouts, cleanup, logs |

## Ciclo de vida

1. React llama `startGateway()`
2. Android inicia `OpenClawGatewayService`
3. El service construye el proceso vía `OpenClawProot`
4. `ProcessSupervisor` supervisa salida y reinicios
5. El bridge expone estado, URL, token, logs y uptime

## Estados

| Estado | Descripción |
|---|---|
| `STARTING` | Iniciando proceso |
| `READY` | Gateway operativo |
| `RESTARTING` | Reiniciando |
| `FAILED` | Error irrecuperable |

## Reinicios

`ProcessSupervisor` limita reinicios por ventana temporal. Al alcanzar el límite, el gateway se detiene hasta intervención del usuario o reinicio de la app.

## Logs

Los logs pasan por `OpenClawLogger` con throttling para no saturar UI ni disco. Los tokens no se registran completos.

`OpenClawLogsActivity` es un visor nativo de estos logs, accesible desde la notificación del foreground service. Permite copiar y limpiar los logs persistentes.

## Diagnóstico

```sh
# Desde terminal proot
openclaw --version
```

```kotlin
// Desde React/bridge
getGatewayState()
getGatewayUrl()
getGatewayUptime()
getGatewayLogs()
```

## Reglas

- No abrir gateway a interfaces externas sin diseño de seguridad
- Token local redactado en logs
- Usar `ProcessSupervisor.kill("gateway")` para cleanup controlado
- No duplicar lógica de proceso fuera del service
