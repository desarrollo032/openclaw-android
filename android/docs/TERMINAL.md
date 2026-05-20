# Terminal PTY

Terminal nativa para interactuar con Alpine y OpenClaw desde la app.

## Componentes

| Componente | Rol |
|---|---|
| `OpenClawTerminalActivity` | UI nativa de terminal |
| `OpenClawTerminalManager` | Registro de sesiones |
| `TerminalBridge` | Acceso desde WebView |
| `terminal-emulator.aar` | Emulador de terminal |
| `terminal-view.aar` | Vista de terminal |

## Sesiones

- Máximo: cuatro sesiones
- Una sesión activa recibe escritura directa
- Crear, cambiar y cerrar desde UI o bridge

## Shell

Cuando Alpine está listo, usa el shell dentro de proot. Si el runtime no está listo, la UI informa el estado sin crear sesiones inválidas.

## Bridge

| Método | Descripción |
|---|---|
| `createSession()` | Nueva sesión PTY |
| `switchSession(id)` | Cambia a sesión |
| `closeSession(id)` | Cierra sesión |
| `getTerminalSessions()` | Lista sesiones activas |
| `writeToTerminal(id, data)` | Escribe datos |
| `launchInteractiveCommand(cmd)` | Comando interactivo |
| `runCommand(cmd)` | Comando simple |
| `runCommandAsync(id, cmd)` | Comando async con callback |

## Teclas y entrada

Barra de teclas especiales para navegación, escape, control y comandos frecuentes. Copiar y pegar desde callbacks de `TerminalView`.

## Diagnóstico

Si no abre sesión:

1. Verificar Alpine instalado
2. Comprobar < 4 sesiones abiertas
3. Revisar logs de `OpenClawTerminalActivity`
4. Consultar `getTerminalSessions()` desde WebView

## Reglas

- No exceder límite de sesiones sin cambiar UI y tests
- No bloquear hilo principal con comandos
- Comandos largos por `ProcessSupervisor`
- Logs con throttling
