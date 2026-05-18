# Reglas críticas de desarrollo

Estas reglas protegen las zonas más frágiles del proyecto.

## Procesos

- Usa `ProcessSupervisor` para procesos largos, gateway, comandos async y cleanup.
- No uses `ProcessBuilder.start()` directo si necesitas timeout, logs o control de ciclo de vida.
- Lee stdout y stderr para evitar bloqueos.
- Mantén timeouts explícitos.

## Instalador

- Todo script debe emitir `PHASE:<key>:<status>:<message>`.
- Los pasos deben ser idempotentes.
- Después de `apk add`, valida con `apk info -e` antes de marcar fallo definitivo.
- No marques un grupo completo si falta una dependencia esencial.

## Bridge

- Métodos `@JavascriptInterface` con argumentos simples.
- Estructuras complejas como JSON string.
- No exponer ejecución arbitraria sin gesto del usuario.
- Documenta cada método nuevo en `BRIDGE.md`.

## Frontend

- Usa helpers de bridge.
- Mantén mocks para tests.
- No hagas fetch a assets remotos para la experiencia principal.
- Mantén el build compatible con WebView local.

## Terminal

- Respeta el límite de cuatro sesiones.
- No bloquees la UI con comandos.
- Usa throttling de logs.
- Limpia sesiones al cerrar.

## Seguridad

- No loguear tokens.
- No guardar secretos en Markdown.
- No agregar prompts, memoria local ni notas personales al repo.
- Mantener gateway local salvo decisión explícita de arquitectura.

## Build

- El frontend debe compilar antes de copiar assets.
- No editar `android/app/src/main/assets/www` manualmente si el cambio viene de `android/www/src`.
- Verifica `:app:compileDebugKotlin` después de tocar Kotlin.
- Verifica `npm run build` después de tocar React.
