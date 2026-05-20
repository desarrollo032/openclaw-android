# 🔧 Troubleshooting

> Guía de problemas comunes y soluciones para OpenClaw Android.

---

## 🚨 Problemas de instalación

### Alpine no se instala

**Síntomas**: La instalación se queda en `alpine` o `apk_update` y falla.

| Causa | Solución |
|:------|:---------|
| Sin conexión a internet | Verificar conectividad. `isNetworkAvailable()` debe ser `true` |
| HTTPS falla en PRoot | Los APKINDEX se precargan desde el host Android. Verificar `preLoadApkIndices()` |
| Tamaño de descarga | `alpine-minirootfs-3.23.4-aarch64.tar.gz` (~5 MB). Verificar espacio disponible |
| Caché corrupto | `proot.wipeAlpine()` y reintentar |

### Node.js / npm / pnpm no se instalan

**Síntomas**: `sys_deps` se completa pero `nodejs` falla.

```sh
# Verificar dentro de PRoot
apk info -e nodejs npm
node --version
npm --version
```

> `apk add` puede fallar en PRoot aunque el paquete se instale. El script revalida con `apk info -e`.

---

## 🌐 Problemas de gateway

### Gateway no inicia

| Síntoma | Causa | Solución |
|:--------|:------|:---------|
| `STARTING` → `FAILED` | OpenClaw no instalado | Ejecutar setup completo |
| `STARTING` → `FAILED` | PRoot no responde | Verificar `proot --version` |
| Reinicio infinito | `ProcessSupervisor` alcanzó límite | Forzar detención y reintentar |

```kotlin
// Verificar estado desde bridge
getGatewayState()  // STARTING | READY | RESTARTING | FAILED
getGatewayLogs()   // Últimos 200 logs
```

### Gateway no responde

```sh
# Desde terminal PRoot
curl http://127.0.0.1:18789/health
# Debería responder 200 OK
```

---

## 🖥️ Problemas de terminal

### No abre sesión

1. ¿Alpine está instalado? → `isAlpineSetupComplete()`
2. ¿Hay menos de 4 sesiones? → `getTerminalSessions()`
3. Revisar logs de `OpenClawTerminalActivity`
4. Verificar que los AARs están en `libs/`

### Comandos no responden

- Usar `launchInteractiveCommand()` para comandos interactivos
- Usar `runCommand()` para comandos simples (no interactivos)
- Comandos largos deben ir por `ProcessSupervisor`

---

## 🔌 Problemas de bridge

### `window.OpenClaw` no está disponible

1. ¿El WebView cargó correctamente?
2. ¿`AndroidBridge` se registró? Verificar `@JavascriptInterface`
3. Revisar `WebView.getSettings().javaScriptEnabled`
4. Verificar que `assets/www/index.html` existe

---

## 🏗️ Problemas de build

### `:app:buildWebUI` falla

```powershell
# Verificar build de React primero
npm --prefix www ci
npm --prefix www run build
```

### `compileDebugKotlin` falla

```powershell
# Limpiar y reconstruir
.\gradlew.bat clean
.\gradlew.bat :app:compileDebugKotlin
```

---

## 📋 Checklist de diagnóstico

- [ ] Ejecutar `getSetupStatus()` desde WebView
- [ ] Verificar logs en `OpenClawLogsActivity`
- [ ] Comprobar conectividad (`isNetworkAvailable()`)
- [ ] Verificar espacio en disco (`getStorageInfo()`)
- [ ] Revisar que los AARs de terminal están en `app/libs/`

---

## 📚 Documentos relacionados

- [📦 Instalación](instalacion.md)
- [🌐 Gateway](gateway.md)
- [🖥️ Terminal](terminal.md)
