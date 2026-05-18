# Bridge Android React

`AndroidBridge.kt` expone `window.OpenClaw` al WebView y delega en bridges especializados. El frontend debe consumirlo mediante helpers de `android/www/src/lib/bridge.ts`.

## Dominios

- `SetupBridge`: instalación, fases, reinstalación, archivos importados y plataformas.
- `GatewayBridge`: gateway, token, URL, estado, uptime y logs.
- `TerminalBridge`: terminal PTY, sesiones, comandos y escritura.
- `SystemBridge`: información de app, storage, configuración, tools y updates.

## Métodos de setup

- `getSetupStatus()`
- `startSetup()`
- `startSetupWithChannel(channel)`
- `getInstallPhases()`
- `reinstallAlpine()`
- `reinstallAlpineWithChannel(channel)`
- `skipPhase(key)`
- `bypassInstall()`
- `getAssetStatus()`
- `pickFile(callbackId)`
- `installFromUri(uri, configUri)`
- `installPlatform(id)`

## Métodos de gateway

- `startGateway()`
- `stopGateway()`
- `restartGateway()`
- `getGatewayToken()`
- `getGatewayState()`
- `getGatewayUrl()`
- `getGatewayUptime()`
- `getGatewayLogs()`
- `clearGatewayLogs()`

## Métodos de terminal

- `openTerminal()`
- `showTerminal()`
- `showWebView()`
- `createSession()`
- `switchSession(id)`
- `closeSession(id)`
- `getTerminalSessions()`
- `writeToTerminal(id, data)`
- `launchInteractiveCommand(command)`
- `runCommand(command)`
- `runCommandAsync(callbackId, command)`

## Métodos de sistema

- `getSystemInfo()`
- `getAppInfo()`
- `getStorageInfo()`
- `copyToClipboard(text)`
- `openUrl(url)`
- `getLocale()`
- `getSystemTheme()`
- `getAvailablePlatforms()`
- `getInstalledPlatforms()`
- `getInstalledTools()`
- `checkForUpdates()`
- `applyUpdate(component)`

## Eventos

Android emite eventos con:

```kotlin
notifyReact(event, dataJson)
```

React debe escucharlos desde `window` y validar payloads antes de actualizar estado.

## Reglas

- Mantén argumentos simples: `String`, `Boolean`, `Int`.
- Devuelve JSON si hay estructuras complejas.
- No ejecutes comandos arbitrarios sin acción explícita del usuario.
- Todo método nuevo debe tener equivalente documentado y helper frontend si lo usa React.
