# Gestión del gateway

El gateway ejecuta OpenClaw dentro de Alpine y mantiene un endpoint local para la UI. Android lo maneja como foreground service para sobrevivir en segundo plano cuando el sistema lo permite.

## Componentes

- `OpenClawGatewayService`: lifecycle, notificación, proceso y health-check.
- `GatewayBridge`: API para React.
- `OpenClawProot`: construcción del comando dentro de Alpine.
- `ProcessSupervisor`: reinicios, timeouts, cleanup y logs.

## Ciclo de vida

1. React llama `startGateway()`.
2. Android inicia `OpenClawGatewayService`.
3. El service construye el proceso vía `OpenClawProot`.
4. `ProcessSupervisor` supervisa salida y reinicios.
5. El bridge expone estado, URL, token, logs y uptime.

## Estado

Estados esperados:

- `STARTING`
- `READY`
- `STOPPED`
- `ERROR`

## Reinicios

`ProcessSupervisor` limita reinicios por ventana temporal. Si se alcanza el límite, el gateway queda detenido hasta que el usuario intervenga o se reinicie la app.

## Logs

Los logs pasan por `OpenClawLogger` y por throttling para evitar saturar UI y disco. No registres tokens completos.

## Diagnóstico

Desde terminal:

```sh
openclaw --version
```

Desde React/bridge:

- `getGatewayState()`
- `getGatewayUrl()`
- `getGatewayUptime()`
- `getGatewayLogs()`

## Reglas

- No abrir el gateway a interfaces externas sin diseño de seguridad.
- Mantener token local y redactado en logs.
- Usar `ProcessSupervisor.kill("gateway")` para cleanup controlado.
- No duplicar lógica de proceso fuera del service.
