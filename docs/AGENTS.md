# AGENTS.md

Guía para agentes y colaboradores automatizados que trabajan en este repositorio.

## Layout

- Raíz: documentación, CI y `settings.gradle.kts` de conveniencia.
- `android/`: proyecto Android real y Gradle wrapper.
- `android/app/`: app Kotlin.
- `android/www/`: frontend React/Vite.
- `docs/`: documentación general.
- `android/docs/`: documentación técnica específica del módulo Android.

## Reglas de edición

- No elimines cambios de usuario.
- No edites archivos generados o dependencias salvo que el task lo pida.
- No agregues prompts, memoria de agente ni instrucciones locales al repo.
- Si cambias instalación, gateway, bridge o terminal, actualiza docs relevantes.
- Usa rutas reales y comandos verificables.

## Comandos

```powershell
# Kotlin
cd android
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug

# Web
npm --prefix www ci
npm --prefix www run build
npm --prefix www test -- --run

# Markdown desde la raíz
cd ..
npx --yes markdownlint-cli2 '.github/**/*.md' 'docs/**/*.md' '!node_modules' '!android/www/node_modules' '!android/www/dist' '!android/app/build'
```

## Arquitectura que debes respetar

- Instalación en tres grupos: base, frameworks y plataformas.
- Procesos largos supervisados con `ProcessSupervisor`.
- Bridge dividido en setup, gateway, terminal y sistema.
- UI React habla con Kotlin mediante `window.OpenClaw`.
- Terminal PTY tiene límite de cuatro sesiones.
- Frontend se construye antes de empaquetar assets Android.

## Documentación de referencia

- [README](../README.md)
- [Documentación técnica](DOCUMENTACION_TECNICA.md)
- [Testing](TESTING.md)
- [Troubleshooting](troubleshooting.md)
- [Arquitectura Android](../android/docs/ARQUITECTURA.md)
