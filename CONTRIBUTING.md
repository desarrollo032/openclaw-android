# Guía de contribución

Gracias por colaborar en OpenClaw Android. Esta guía resume el flujo actual del proyecto y las verificaciones mínimas antes de abrir un cambio.

## Primeros pasos

1. Clona el repositorio.
2. Abre la carpeta `android/` en Android Studio o ejecuta Gradle desde esa carpeta.
3. Instala dependencias del frontend:

```powershell
npm --prefix android/www ci
```

1. Verifica que el proyecto compile:

```powershell
cd android
.\gradlew.bat :app:compileDebugKotlin
```

## Flujo de trabajo

1. Crea una rama corta y descriptiva.
2. Mantén los cambios separados por intención: Android, frontend, docs o CI.
3. Actualiza documentación cuando cambie una API, flujo de instalación, comando o pantalla.
4. Ejecuta las verificaciones relevantes antes de pedir review.
5. Usa commits pequeños con mensajes claros.

## Comandos frecuentes

```powershell
# Android
cd android
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug

# Frontend
npm --prefix www run build
npm --prefix www test -- --run
npm --prefix www run lint

# Markdown desde la raíz
cd ..
npx --yes markdownlint-cli2 '.github/**/*.md' 'docs/**/*.md' '!node_modules' '!android/www/node_modules' '!android/www/dist' '!android/app/build'
```

## Estructura de cambios

- Código Android: `android/app/src/main/java/com/openclaw/android`.
- Instalador modular: `android/app/src/main/java/com/openclaw/android/installer`.
- Entorno proot/Alpine: `android/app/src/main/java/com/openclaw/android/proot`.
- Frontend WebView: `android/www/src`.
- Tests Kotlin: `android/app/src/test`.
- Tests React: `android/www/src/test`.
- Documentación general: `docs/`.
- Documentación del módulo Android: `android/docs/`.

## Estilo

- Kotlin: sigue los patrones existentes, usa coroutines para trabajo de E/S y no bloquees el hilo principal.
- React: componentes funcionales, hooks enfocados y estado derivado cuando sea posible.
- Bridge: todo método expuesto al WebView debe mantener contratos JSON simples y trazables.
- Shell embebido: evita dependencias implícitas; el script corre dentro de Alpine vía proot.
- Docs: mantén comandos copiables y referencias a rutas reales.

## Antes del pull request

- El cambio compila o documentas por qué no pudiste verificarlo.
- Los tests relevantes pasan.
- No agregas archivos generados salvo que el build los requiera.
- No incluyes notas personales, prompts temporales ni memoria de agente.
- `README.md`, `docs/` y `android/docs/` siguen describiendo el comportamiento real.

## Reportar problemas

Incluye versión de Android, modelo/ABI, logs relevantes, fase de instalación afectada y pasos de reproducción. Para errores de seguridad, usa [SECURITY.md](SECURITY.md).
