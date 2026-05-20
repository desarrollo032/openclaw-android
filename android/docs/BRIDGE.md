# Bridge Android-React

`AndroidBridge.kt` expone `window.OpenClaw` al WebView y delega en bridges especializados por dominio. El frontend consume los métodos mediante helpers en `src/lib/bridge.ts`.

## Dominios

| Bridge | Responsabilidad |
|---|---|
| `SetupBridge` | Instalación, fases, reinstalación, plataformas |
| `GatewayBridge` | Gateway, token, URL, estado, logs |
| `TerminalBridge` | Terminal PTY, sesiones, comandos |
| `SystemBridge` | App info, storage, tools, updates |

## Setup

| Método | Descripción |
|---|---|
| `getSetupStatus()` | Estado actual del setup |
| `startSetup()` | Inicia instalación |
| `startSetupWithChannel(channel)` | Instalación con canal específico |
| `getInstallPhases()` | Fases instaladas |
| `reinstallAlpine()` | Reinstala Alpine |
| `reinstallAlpineWithChannel(channel)` | Reinstalación con canal |
| `skipPhase(key)` | Salta una fase |
| `bypassInstall()` | Omite instalación completa |
| `getAssetStatus()` | Estado de assets |
| `pickFile(callbackId)` | Selector de archivos |
| `installFromUri(uri, configUri)` | Instalación desde URI |
| `installPlatform(id)` | Instala una plataforma |

## Gateway

| Método | Descripción |
|---|---|
| `startGateway()` | Inicia gateway |
| `stopGateway()` | Detiene gateway |
| `restartGateway()` | Reinicia gateway |
| `getGatewayToken()` | Token de acceso |
| `getGatewayState()` | Estado actual |
| `getGatewayUrl()` | URL del gateway |
| `getGatewayUptime()` | Tiempo activo |
| `getGatewayLogs()` | Logs recientes |
| `clearGatewayLogs()` | Limpia logs |

## Terminal

| Método | Descripción |
|---|---|
| `openTerminal()` | Abre actividad terminal |
| `showTerminal()` | Muestra terminal en WebView |
| `showWebView()` | Vuelve a WebView |
| `createSession()` | Nueva sesión PTY |
| `switchSession(id)` | Cambia a sesión |
| `closeSession(id)` | Cierra sesión |
| `getTerminalSessions()` | Lista sesiones |
| `writeToTerminal(id, data)` | Escribe en sesión |
| `launchInteractiveCommand(command)` | Comando interactivo |
| `runCommand(command)` | Comando sin output streaming |
| `runCommandAsync(callbackId, command)` | Comando async con callback |

## Sistema

| Método | Descripción |
|---|---|
| `getSystemInfo()` | Información del dispositivo |
| `getAppInfo()` | Información de la app |
| `getStorageInfo()` | Almacenamiento disponible |
| `copyToClipboard(text)` | Copia al portapapeles |
| `openUrl(url)` | Abre URL externa |
| `getLocale()` | Idioma actual |
| `getSystemTheme()` | Tema del sistema |
| `getAvailablePlatforms()` | Plataformas disponibles |
| `getInstalledPlatforms()` | Plataformas instaladas |
| `getInstalledTools()` | Tools instaladas |
| `checkForUpdates()` | Busca actualizaciones |
| `applyUpdate(component)` | Aplica actualización |

## Eventos nativos

Android emite eventos al frontend mediante:

```kotlin
notifyReact(event, dataJson)
```

React escucha desde `window` y valida payloads antes de actualizar estado.

## Reglas

- Argumentos simples: `String`, `Boolean`, `Int`
- Estructuras complejas como JSON string
- No ejecutar comandos sin acción explícita del usuario
- Todo método nuevo debe documentarse aquí y tener helper frontend si React lo usa
