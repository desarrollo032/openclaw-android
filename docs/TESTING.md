# Guía de testing

## Kotlin / Android

Ejecuta desde `android/`:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

**Tests unitarios actuales:**

- `AssetDetectorTest`
- `InstallScriptTest`
- `OpenClawExtensionsTest`
- `OpenClawInstallerTest`
- `OpenClawProotExtractionTest`
- `OpenClawRuntimeLayoutTest`
- `OpenClawTerminalActivityTest`
- `OpenClawTerminalManagerTest`

**Compilación Kotlin:**

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

**Build APK debug:**

```powershell
.\gradlew.bat :app:assembleDebug
```

## Frontend React

```powershell
npm --prefix android/www ci
npm --prefix android/www test -- --run
npm --prefix android/www run lint
npm --prefix android/www run build
```

El build web produce `android/www/dist`. Gradle copia esa salida a `android/app/src/main/assets/www`.

## Tests E2E

```powershell
npx playwright install
npm --prefix www run test:e2e
```

Los E2E deben enfocarse en rutas de frontend sin dispositivo. Los flujos que dependen del bridge nativo deben usar mocks de `window.OpenClaw`.

## Markdown

```powershell
npx --yes markdownlint-cli2 '**/*.md' '!node_modules/**' '!android/www/node_modules/**' '!android/www/dist/**' '!android/app/build/**' '!android/build/**' '!build/**'
```

## CI

| Workflow | Propósito |
|---|---|
| `.github/workflows/android-build.yml` | Compila frontend y APK debug |
| `.github/workflows/code-quality.yml` | Markdown lint, Kotlin lint, tests unitarios |
| `.github/workflows/release.yml` | Artefactos por tag `v*` |

## Buenas prácticas

- Agrega tests para cambios de instalador, bridge o terminal
- Para bugs de scripts shell, valida el texto generado en `InstallScriptTest`
- Para React, prueba hooks y componentes cerca de `android/www/src/test`
- No confíes solo en logs parciales: verifica exit code y salida final
