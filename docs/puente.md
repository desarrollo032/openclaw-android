# 🔌 Puente Android — React (Bridge)

> `AndroidBridge.kt` expone `window.OpenClaw` al WebView y delega en bridges especializados.
> El frontend consume los métodos mediante helpers en `src/lib/bridge.ts`.

---

## 🏛️ Dominios del bridge

| Bridge | Responsabilidad |
|:-------|:----------------|
| **Setup** | Instalación, fases, reinstalación, plataformas |
| **Gateway** | Gateway, token, URL, estado, logs |
| **Terminal** | Terminal PTY, sesiones, comandos |
| **System** | Información del sistema, almacenamiento, herramientas, actualizaciones |

---

## 📦 Setup Bridge

| Método | Descripción |
|:-------|:------------|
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

---

## 🌐 Gateway Bridge

| Método | Descripción |
|:-------|:------------|
| `startGateway()` | Inicia gateway |
| `stopGateway()` | Detiene gateway |
| `restartGateway()` | Reinicia gateway |
| `getGatewayToken()` | Token de acceso |
| `getGatewayState()` | Estado actual |
| `getGatewayUrl()` | URL del gateway |
| `getGatewayUptime()` | Tiempo activo |
| `getGatewayLogs()` | Logs recientes |
| `clearGatewayLogs()` | Limpia logs |

---

## 🖥️ Terminal Bridge

| Método | Descripción |
|:-------|:------------|
| `openTerminal()` | Abre actividad terminal nativa |
| `showTerminal()` | Muestra terminal en WebView |
| `showWebView()` | Vuelve a WebView |
| `createSession()` | Nueva sesión PTY |
| `switchSession(id)` | Cambia a sesión |
| `closeSession(id)` | Cierra sesión |
| `getTerminalSessions()` | Lista sesiones activas |
| `writeToTerminal(id, data)` | Escribe datos en sesión |
| `launchInteractiveCommand(cmd)` | Comando interactivo |
| `runCommand(cmd)` | Comando sin output streaming |
| `runCommandAsync(callbackId, cmd)` | Comando asíncrono con callback |

---

## ⚙️ System Bridge

| Método | Descripción |
|:-------|:------------|
| `getSystemInfo()` | Información del dispositivo |
| `getAppInfo()` | Información de la app |
| `getStorageInfo()` | Almacenamiento disponible |
| `copyToClipboard(text)` | Copia al portapapeles |
| `openUrl(url)` | Abre URL externa |
| `getLocale()` | Idioma actual |
| `getSystemTheme()` | Tema del sistema |
| `getAvailablePlatforms()` | Plataformas disponibles |
| `getInstalledPlatforms()` | Plataformas instaladas |
| `getInstalledTools()` | Herramientas instaladas |
| `checkForUpdates()` | Busca actualizaciones |
| `applyUpdate(component)` | Aplica actualización |

---

## 📡 Eventos nativos

Android emite eventos al frontend mediante:

```kotlin
notifyReact(event, dataJson)
```

React escucha desde `window` y valida los payloads antes de actualizar el estado.

### Eventos principales

| Evento | Descripción |
|:-------|:------------|
| `onInstallComplete` | Instalación finalizada |
| `onInstallError` | Error de instalación |
| `onInstallProgress` | Progreso de instalación |
| `onGatewayStateChanged` | Cambio de estado del gateway |
| `onTokenRefresh` | Token renovado |

---

## 📐 Reglas del bridge

| Regla | Descripción |
|:------|:------------|
| 🔒 **Argumentos simples** | Solo `String`, `Boolean`, `Int` en `@JavascriptInterface` |
| 📦 **Estructuras complejas** | Como JSON string, no objetos serializados |
| 🚫 **Sin ejecución arbitraria** | No sin acción explícita del usuario |
| 📝 **Documentar** | Todo método nuevo debe documentarse aquí |
| 🧪 **Helper frontend** | Si React lo usa, debe tener helper en `src/lib/bridge.ts` |

---

## 📚 Documentos relacionados

- [🏗️ Arquitectura](arquitectura.md)
- [🌐 Gateway](gateway.md)
- [🖥️ Terminal](terminal.md)
- [🎨 Frontend](frontend.md)
- [📐 Reglas críticas](referencia/reglas-criticas.md)
