# Guía de testing

Esta guía cubre las pruebas actuales del proyecto Android y del frontend WebView.

## Kotlin y Android

Ejecuta desde `android/`:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Tests unitarios actuales:

- `AssetDetectorTest`
- `InstallScriptTest`
- `OpenClawExtensionsTest`
- `OpenClawInstallerTest`
- `OpenClawProotExtractionTest`
- `OpenClawRuntimeLayoutTest`
- `OpenClawTerminalActivityTest`
- `OpenClawTerminalManagerTest`

Compilación Kotlin enfocada:

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

Build APK debug:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Frontend React

Ejecuta desde la raíz:

```powershell
npm --prefix android/www ci
npm --prefix android/www test -- --run
npm --prefix android/www run lint
npm --prefix android/www run build
```

El build web produce `android/www/dist`, y Gradle copia esa salida a `android/app/src/main/assets/www`.

## Tests E2E

El proyecto incluye dependencias de Playwright. Ejecuta desde `android/www`:

```powershell
npx playwright install
npm run test:e2e
```

Los E2E deben enfocarse en rutas de frontend que puedan correr sin dispositivo. Los flujos que dependen del bridge nativo deben usar mocks de `window.OpenClaw`.

## Markdown

El workflow de CI lint-ea `.github/**/*.md` y `docs/**/*.md`. Para revisar todo el set documental localmente:

```powershell
npx --yes markdownlint-cli2 '**/*.md' '!node_modules/**' '!android/www/node_modules/**' '!android/www/dist/**' '!android/app/build/**' '!android/build/**' '!build/**'
```

## CI

- `.github/workflows/android-build.yml`: compila el frontend y el APK debug.
- `.github/workflows/code-quality.yml`: Markdown lint, lint Kotlin disponible y tests unitarios.
- `.github/workflows/release.yml`: genera artefactos por tag `v*`.

## Buenas prácticas

- Agrega tests para cambios de instalador, bridge o terminal.
- Para bugs de scripts shell, valida el texto generado en `InstallScriptTest` o una prueba dedicada.
- Para React, prueba hooks y componentes cerca de `android/www/src/test`.
- No confíes solo en logs parciales: verifica exit code y salida final del comando.
