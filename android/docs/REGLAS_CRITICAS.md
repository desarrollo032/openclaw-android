# Reglas críticas

Reglas que protegen las zonas más frágiles del proyecto.

## Procesos

- Usar `ProcessSupervisor` para procesos largos, gateway, comandos async y cleanup
- No usar `ProcessBuilder.start()` directo si necesitas timeout, logs o control de ciclo de vida
- Leer stdout y stderr para evitar bloqueos
- Mantener timeouts explícitos

## Instalador

- Todo script debe emitir `PHASE:<key>:<status>:<message>`
- Pasos idempotentes
- Después de `apk add`, validar con `apk info -e` antes de marcar fallo definitivo
- No marcar grupo completo si falta una dependencia esencial

## Bridge

- Métodos `@JavascriptInterface` con argumentos simples
- Estructuras complejas como JSON string
- No exponer ejecución arbitraria sin gesto del usuario
- Documentar cada método nuevo en `BRIDGE.md`

## Frontend

- Usar helpers de bridge
- Mantener mocks para tests
- No hacer fetch a assets remotos para experiencia principal
- Build compatible con WebView local

## Terminal

- Respetar límite de cuatro sesiones
- No bloquear UI con comandos
- Throttling de logs
- Limpiar sesiones al cerrar

## Seguridad

- No loguear tokens completos
- No guardar secretos en Markdown
- No agregar prompts, memoria local ni notas personales al repo
- Gateway local salvo decisión explícita de arquitectura

## Build

- Frontend debe compilar antes de copiar assets
- No editar `android/app/src/main/assets/www` manualmente si el cambio viene de `android/www/src`
- Verificar `:app:compileDebugKotlin` después de tocar Kotlin
- Verificar `npm run build` después de tocar React
