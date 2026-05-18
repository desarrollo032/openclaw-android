# Terminal PTY

La terminal nativa permite interactuar con Alpine y OpenClaw desde la app.

## Componentes

- `OpenClawTerminalActivity`: UI nativa de terminal.
- `OpenClawTerminalManager`: registro de sesiones.
- `TerminalBridge`: acceso desde WebView.
- AARs: `terminal-emulator.aar` y `terminal-view.aar`.

## Sesiones

- Máximo actual: cuatro sesiones.
- Una sesión activa recibe escritura directa.
- Las sesiones se pueden crear, cambiar y cerrar desde UI o bridge.

## Shell

Cuando Alpine está listo, la terminal usa el shell dentro de proot. Si el runtime no está listo, la UI debe informar el estado en vez de crear una sesión inválida.

## Bridge

Métodos relevantes:

- `createSession()`
- `switchSession(id)`
- `closeSession(id)`
- `getTerminalSessions()`
- `writeToTerminal(id, data)`
- `launchInteractiveCommand(command)`
- `runCommand(command)`
- `runCommandAsync(callbackId, command)`

## Teclas y entrada

La UI incluye barra de teclas especiales para navegación, escape, control y comandos frecuentes. Copiar y pegar se maneja desde callbacks de `TerminalView`.

## Diagnóstico

Si no abre una sesión:

1. Verifica que Alpine esté instalado.
2. Comprueba que no existan cuatro sesiones abiertas.
3. Revisa logs de `OpenClawTerminalActivity`.
4. Consulta `getTerminalSessions()` desde WebView.

## Reglas

- No exceder el límite de sesiones sin cambiar UI y tests.
- No bloquear el hilo principal con comandos.
- Pasar comandos largos por `ProcessSupervisor`.
- Mantener logs con throttling.
