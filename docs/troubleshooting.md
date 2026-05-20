# Solución de problemas

Guía enfocada en errores del flujo actual: Alpine/proot, instalador, gateway, terminal y frontend.

## Paquetes fallidos en dependencias mínimas

**Síntoma:** `PHASE:sys_deps:error:Paquetes fallidos: bash ca-certificates ...`

**Causa:** `apk add` puede instalar el paquete dentro de proot y devolver código distinto de cero por triggers posteriores. El instalador revalida con `apk info -e "$pkg"`.

**Acciones:**
1. Reintenta desde el wizard
2. Abre terminal y verifica:

   ```sh
   apk info -e bash ca-certificates libstdc++ libgcc curl tar xz
   ```

3. Si los paquetes están instalados pero la fase sigue en error, reinstala Alpine desde la app
4. Revisa `BaseInstallScript.kt` antes de cambiar lógica

## Timeout durante instalación

**Síntoma:** `Process timed out after 10 minutes`

**Acciones:**
1. Verifica conectividad dentro de Alpine:

   ```sh
   ping -c 3 8.8.8.8
   apk update
   ```

2. Reintenta desde el wizard
3. Revisa logs en pantalla de logs
4. Busca el `PHASE:<key>:error` exacto

## Gateway no arranca

**Síntomas:** `gateway already running` / `gateway not connected` / `Gateway restart limit reached`

**Acciones:**
1. Detén el gateway desde la UI
2. Abre logs y busca el primer error
3. Verifica Alpine y OpenClaw:

   ```sh
   openclaw --version
   ```

4. Espera la ventana de reinicio de `ProcessSupervisor` o reinicia la app

## Terminal sin sesión nueva

**Causa:** límite de 4 sesiones alcanzado o runtime Alpine no listo.

**Acciones:**
1. Cierra sesiones desde el menú de terminal
2. Consulta `getTerminalSessions()` desde el bridge
3. Verifica que `canCreateSession()` no esté bloqueado por sesiones huérfanas

## `openclaw --version` falla

**Acciones:**
1. Ejecuta:

   ```sh
   which openclaw
   node --version
   npm --version
   pnpm --version
   ```

2. Si falta Node.js, reejecuta Grupo 2
3. Si falta Alpine, reinstala Grupo 1
4. Si el binario existe pero falla por permisos, revisa `TarExtractor`

## Frontend no carga en WebView

**Acciones:**
1. Reconstruye assets:

   ```powershell
   cd android
   .\gradlew.bat :app:buildWebUI
   ```

2. Verifica que exista `android/app/src/main/assets/www/index.html`
3. Revisa errores de WebView en logcat

## Bridge no responde

**Acciones:**
1. Confirma que `OpenClawDashboardActivity` haya inyectado `AndroidBridge`
2. Usa helpers de `android/www/src/lib/bridge.ts`
3. Revisa nombres expuestos en `AndroidBridge.kt`
4. Mantén argumentos como strings simples en `@JavascriptInterface`

## Problemas de release o APK

**Acciones:**
1. Verifica SDK 35 y JDK 17+
2. Ejecuta:

   ```powershell
   cd android
   .\gradlew.bat :app:assembleDebug
   ```

3. Si el problema son librerías nativas, consulta [Guía de alineación 16 KB](../android/GUIA_ALINEACION_16KB.md)
