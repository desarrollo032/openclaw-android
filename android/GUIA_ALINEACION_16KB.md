# Guía de alineación 16 KB

Android 15+ exige que librerías nativas estén preparadas para páginas de memoria de 16 KB. Esta guía ayuda a revisar los AARs de terminal y cualquier `.so` incluido en el APK.

## Cuándo usarla

- El build o Play Console advierte sobre alineación de librerías nativas
- Se actualizan `terminal-emulator.aar` o `terminal-view.aar`
- Se agregan nuevos `.so` a `android/app/src/main/jniLibs` o a dependencias

## Verificación

```powershell
# Desde android/
.\verify_alignment.ps1

# Para un APK específico
.\verify_alignment.ps1 -ApkPath app\build\outputs\apk\debug\app-debug.apk
```

## Build recomendado

```powershell
npm --prefix www ci
.\gradlew.bat :app:assembleDebug
.\verify_alignment.ps1
```

## Si una librería falla

1. Identifica el `.so` y su dependencia de origen
2. Actualiza el AAR o recompila la librería con toolchain compatible con 16 KB
3. Agrega flags de linker:

   **CMake:**
   ```cmake
   target_link_options(<target> PRIVATE "-Wl,-z,max-page-size=16384")
   ```

   **ndk-build:**
   ```makefile
   LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384
   ```

4. Reconstruye el APK y vuelve a ejecutar `verify_alignment.ps1`

## Archivos relacionados

| Archivo | Propósito |
|---|---|
| `android/verify_alignment.ps1` | Script de verificación |
| `android/app/build.gradle.kts` | Configuración de build |
| `android/app/libs/terminal-emulator.aar` | AAR de terminal |
| `android/app/libs/terminal-view.aar` | AAR de vista de terminal |

## Criterio de aceptación

- APK compila
- Script no reporta `.so` problemáticos
- Terminal abre y crea sesión en dispositivo `arm64-v8a`
