# Guía de versionado

El proyecto usa tags Git para releases y un `version.properties` opcional leído por Gradle. Si el archivo no existe, `android/app/build.gradle.kts` usa `VERSION_CODE=1` y `VERSION_NAME=1.6-dev`.

## Formato

| Elemento | Formato |
|---|---|
| Tags públicos | `vX.Y.Z` |
| Pre-releases | `vX.Y.Z-beta.N` |
| `VERSION_NAME` | Versión sin prefijo `v` (ej. `1.6.0`) |
| `VERSION_CODE` | Entero creciente para Android |

## Crear una versión

1. Actualiza `CHANGELOG.md`.
2. Crea o actualiza `android/version.properties`:

   ```properties
   VERSION_CODE=6
   VERSION_NAME=1.6.0
   ```

3. Verifica el build:

   ```powershell
   cd android
   .\gradlew.bat :app:assembleDebug
   ```

4. Crea el tag:

   ```powershell
   git tag -a v1.6.0 -m "OpenClaw Android v1.6.0"
   git push origin v1.6.0
   ```

El workflow `.github/workflows/release.yml` publica APK debug, `www.zip` y checksums al recibir un tag `v*`.

## Comandos útiles

```powershell
git tag --list
git tag -d v1.6.0
git push origin :refs/tags/v1.6.0
```

## Archivos relacionados

| Archivo | Propósito |
|---|---|
| `android/app/build.gradle.kts` | Lee version.properties, configura SDK, empaqueta frontend |
| `.github/workflows/android-build.yml` | Build de validación en main y PRs |
| `.github/workflows/release.yml` | Publicación por tag |
| `CHANGELOG.md` | Cambios por versión |
