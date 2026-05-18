# Guía de versionado

El proyecto usa tags Git para releases y un `version.properties` opcional leído por Gradle. Si el archivo no existe, `android/app/build.gradle.kts` usa `VERSION_CODE=1` y `VERSION_NAME=1.6-dev`.

## Formato

- Tags públicos: `vX.Y.Z`.
- Pre-releases: `vX.Y.Z-beta.N` si aplica.
- `VERSION_NAME`: versión sin prefijo `v`, por ejemplo `1.6.0`.
- `VERSION_CODE`: entero creciente para Android.

## Crear una versión

1. Actualiza `CHANGELOG.md`.
2. Crea o actualiza `android/version.properties`:

```properties
VERSION_CODE=6
VERSION_NAME=1.6.0
```

1. Verifica el build:

```powershell
cd android
.\gradlew.bat :app:assembleDebug
```

1. Crea el tag:

```powershell
git tag -a v1.6.0 -m "OpenClaw Android v1.6.0"
git push origin v1.6.0
```

El workflow `.github/workflows/release.yml` publica APK debug, `www.zip` y checksums cuando recibe un tag `v*`.

## Comandos útiles

```powershell
git tag --list
git tag -d v1.6.0
git push origin :refs/tags/v1.6.0
```

## Archivos relacionados

- `android/app/build.gradle.kts`: lee `version.properties`, configura SDK y empaqueta el frontend.
- `.github/workflows/android-build.yml`: build de validación en `main` y pull requests.
- `.github/workflows/release.yml`: publicación por tag.
- `CHANGELOG.md`: cambios por versión.
