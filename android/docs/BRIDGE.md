# 🔌 Bridge Android-React

> `AndroidBridge.kt` expone `window.OpenClaw` al WebView y delega en bridges especializados. El frontend consume los métodos mediante helpers en `src/lib/bridge.ts`.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat&logo=kotlin)
![JavascriptInterface](https://img.shields.io/badge/-@JavascriptInterface-FF8800?style=flat)

---

## 🏛️ Dominios

| Bridge | Responsabilidad |
|:-------|:----------------|
| **Setup** 📦 | Instalación, fases, reinstalación, plataformas |
| **Gateway** 🌐 | Gateway, token, URL, estado, logs |
| **Terminal** 🖥️ | Terminal PTY, sesiones, comandos |
| **System** ⚙️ | App info, storage, tools, updates |

---

## 📦 Setup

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

## 🌐 Gateway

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

## 🖥️ Terminal

| Método | Descripción |
|:-------|:------------|
| `openTerminal()` | Abre actividad terminal |
| `showTerminal()` | Muestra terminal en WebView |
| `showWebView()` | Vuelve a WebView |
| `createSession()` | Nueva sesión PTY |
| `switchSession(id)` | Cambia a sesión |
| `closeSession(id)` | Cierra sesión |
| `getTerminalSessions()` | Lista sesiones |
| `writeToTerminal(id, data)` | Escribe en sesión |
| `launchInteractiveCommand(cmd)` | Comando interactivo |
| `runCommand(cmd)` | Comando sin output streaming |
| `runCommandAsync(callbackId, cmd)` | Comando async con callback |

---

## ⚙️ Sistema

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
| `getInstalledTools()` | Tools instaladas |
| `checkForUpdates()` | Busca actualizaciones |
| `applyUpdate(component)` | Aplica actualización |

---

## 📡 Eventos nativos

Android emite eventos al frontend mediante:

```kotlin
notifyReact(event, dataJson)
```

React escucha desde `window` y valida payloads antes de actualizar estado.

> Ejemplo: `onInstallComplete`, `onInstallError`, `onInstallProgress`, `onGatewayStateChanged`, `onTokenRefresh`.

---

## 📐 Reglas

| Regla | Descripción |
|:------|:------------|
| 🔒 **Argumentos simples** | Solo `String`, `Boolean`, `Int` en `@JavascriptInterface` |
| 📦 **Estructuras complejas** | Como JSON string |
| 🚫 **Sin ejecución arbitraria** | No sin acción explícita del usuario |
| 📝 **Documentar** | Todo método nuevo debe documentarse en este archivo |
| 🧪 **Helper frontend** | Si React lo usa, debe tener helper en `src/lib/bridge.ts` |
