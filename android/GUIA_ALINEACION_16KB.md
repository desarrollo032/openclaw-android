# Guía de alineación 16 KB

Android 15+ exige que librerías nativas estén preparadas para páginas de memoria de 16 KB. Esta guía ayuda a revisar los AARs de terminal y cualquier `.so` incluido en el APK.

## Cuándo usarla

- El build o Play Console advierte sobre alineación de librerías nativas.
- Se actualizan `terminal-emulator.aar` o `terminal-view.aar`.
- Se agregan nuevos `.so` a `android/app/src/main/jniLibs` o a dependencias.

## Verificación rápida

Desde `android/`:

```powershell
.\verify_alignment.ps1
```

Si quieres revisar un APK concreto:

```powershell
.\verify_alignment.ps1 -ApkPath app\build\outputs\apk\debug\app-debug.apk
```

## Build recomendado

```powershell
npm --prefix www ci
.\gradlew.bat :app:assembleDebug
.\verify_alignment.ps1
```

## Si una librería falla

1. Identifica el `.so` y su dependencia de origen.
2. Actualiza el AAR o recompila la librería con toolchain compatible con 16 KB.
3. Si usas CMake, agrega flags de linker compatibles:

```cmake
target_link_options(<target> PRIVATE "-Wl,-z,max-page-size=16384")
```

1. Si usas `ndk-build`, agrega:

```makefile
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384
```

1. Reconstruye el APK y vuelve a ejecutar `verify_alignment.ps1`.

## Archivos relacionados

- `android/verify_alignment.ps1`
- `android/app/build.gradle.kts`
- `android/app/libs/terminal-emulator.aar`
- `android/app/libs/terminal-view.aar`

## Criterio de aceptación

- El APK compila.
- El script no reporta `.so` problemáticos.
- La terminal abre y crea sesión en un dispositivo `arm64-v8a`.
