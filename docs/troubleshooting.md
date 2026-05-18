# Solución de problemas

Esta guía se enfoca en errores reales del flujo actual: Alpine/proot, instalador modular, gateway, terminal y frontend embebido.

## Paquetes fallidos en dependencias mínimas

Síntoma:

```text
PHASE:sys_deps:error:Paquetes fallidos: bash ca-certificates libstdc++ curl tar xz
```

Causa habitual: `apk add` puede instalar el paquete dentro de proot y aun así devolver un código distinto de cero por triggers o salida posterior. El instalador ya revalida con `apk info -e "$pkg"` después de cada intento.

Acciones:

1. Reintenta la instalación desde el wizard.
2. Si persiste, abre la terminal y comprueba:

```sh
apk info -e bash ca-certificates libstdc++ libgcc curl tar xz
```

1. Si los paquetes aparecen instalados pero la fase sigue en error, limpia marcadores de instalación o reinstala Alpine desde la app.
1. Revisa `android/app/src/main/java/com/openclaw/android/installer/group1/BaseInstallScript.kt` antes de cambiar la lógica.

## Timeout durante instalación

Síntoma:

```text
Process timed out after 10 minutes
```

Acciones:

1. Verifica conectividad dentro de Alpine:

```sh
ping -c 3 8.8.8.8
apk update
```

1. Reintenta desde el wizard.
1. Revisa logs en la pantalla de logs.
1. Si ocurre siempre en la misma fase, busca el `PHASE:<key>:error` exacto.

## Gateway no arranca

Síntomas:

```text
gateway already running
gateway not connected
Gateway restart limit reached
```

Acciones:

1. Detén el gateway desde la UI.
2. Abre logs y busca el primer error, no solo el último reinicio.
3. Verifica que Alpine y OpenClaw estén instalados:

```sh
openclaw --version
```

1. Espera la ventana de reinicio de `ProcessSupervisor` o reinicia la app.
1. Si hay un proceso colgado, `ProcessSupervisor.kill("gateway")` debe limpiar al destruir el service.

## Terminal sin sesión nueva

Causa probable: se alcanzó el límite de cuatro sesiones o el runtime Alpine no está listo.

Acciones:

1. Cierra sesiones desde el menú de terminal.
2. Consulta `getTerminalSessions()` desde el bridge si estás depurando WebView.
3. Verifica que `OpenClawTerminalManager.canCreateSession()` no esté bloqueado por sesiones huérfanas.

## `openclaw --version` falla

Acciones:

1. Ejecuta:

```sh
which openclaw
node --version
npm --version
pnpm --version
```

1. Si falta Node.js, reejecuta Grupo 2.
1. Si falta Alpine o `apk`, reinstala Grupo 1.
1. Si el binario existe pero falla por permisos, revisa extracción y permisos en `TarExtractor`.

## Frontend no carga en WebView

Acciones:

1. Reconstruye assets:

```powershell
cd android
.\gradlew.bat :app:buildWebUI
```

1. Comprueba que exista `android/app/src/main/assets/www/index.html`.
1. Verifica rutas relativas en `android/www/dist/index.html`.
1. Revisa errores de WebView en logcat.

## Bridge no responde

Acciones:

1. Confirma que `OpenClawDashboardActivity` haya inyectado `AndroidBridge`.
2. Desde React, usa helpers de `android/www/src/lib/bridge.ts`.
3. Revisa nombres expuestos en `AndroidBridge.kt`.
4. Mantén argumentos como strings simples si el método cruza `@JavascriptInterface`.

## Problemas de release o APK

Acciones:

1. Verifica SDK 35 y JDK.
2. Ejecuta:

```powershell
cd android
.\gradlew.bat :app:assembleDebug
```

1. Si el problema apunta a librerías nativas, consulta [Guía de alineación 16 KB](../android/GUIA_ALINEACION_16KB.md).
