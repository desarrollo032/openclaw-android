# Guía de contribución

Gracias por tu interés en contribuir a **OpenClaw Android**. Esta guía resume cómo configurar el entorno, qué convenciones seguir y cómo proponer cambios.

---

## Índice

- [Primeros pasos](#primeros-pasos)
- [Setup de desarrollo](#setup-de-desarrollo)
- [Flujo de contribución](#flujo-de-contribución)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Estilo de código](#estilo-de-código)
- [Consideraciones clave](#consideraciones-clave)
- [Reportar issues](#reportar-issues)
- [Licencia](#licencia)

---

## Primeros pasos

Las contribuciones de cualquier tamaño son bienvenidas. Si es tu primera vez:

1. **Busca un issue.** Filtra por la etiqueta [`good first issue`](https://github.com/desarrollo032/openclaw-android/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22).
2. **Elige un alcance pequeño.** Buenas opciones:
   - Correcciones de tipografía o documentación.
   - Bugs con pasos claros de reproducción.
3. **Sigue el flujo fork → PR** descrito más abajo.

---

## Setup de desarrollo

### App Android

```bash
cd android

# Compilar APK debug
./gradlew assembleDebug

# Linters de Kotlin
./gradlew ktlintCheck
./gradlew detekt

# Formateo automático
./gradlew ktlintFormat
```

**Requisitos:** **JDK 17**, Android SDK (API 35), NDK arm64-v8a, Node.js 20+.

### WebView UI

```bash
cd android/www
pnpm install     # o: npm install
pnpm build       # o: npm run build
```

Stack: **React 19 · Vite 7 · TypeScript 5.9 · Tailwind 4**.

### Activar git hooks

```bash
git config core.hooksPath .githooks
```

El hook `pre-commit` ejecuta automáticamente:

- **Kotlin**: `ktlint` (formato) + `detekt` (análisis estático).
- **Markdown**: `markdownlint` (requiere `markdownlint-cli2`).
- **WebView**: `ESLint` sobre TypeScript/React de `android/www/`.

---

## Flujo de contribución

### 1. Fork y clone

```bash
git clone https://github.com/<tu-usuario>/openclaw-android.git
cd openclaw-android
```

### 2. Realiza tus cambios

Todo el trabajo se hace sobre **`main`** — flujo de rama única, sin prefijos especiales.

### 3. Verifica antes de commitear

| Cambio | Verificación |
| --- | --- |
| App Android | `./gradlew assembleDebug` |
| Código Kotlin | `./gradlew ktlintCheck && ./gradlew detekt` |
| Frontend | `pnpm build` desde `android/www` |

### 4. Commit

Los mensajes van en **inglés**, modo imperativo, sin prefijo:

```
Fix update-core.sh syntax error
Add multi-session terminal tab bar
Migrate runtime to proot + Alpine Linux
```

- Empieza con mayúscula, sin punto final.
- Asunto bajo los **50 caracteres**.
- Tiempo presente imperativo (`Fix`, no `Fixed`/`Fixes`).

### 5. Abre el Pull Request

PR contra `main`. En la descripción incluye:

- **Qué** hace el cambio.
- **Por qué** es necesario.
- **Cómo probarlo**.

---

## Estructura del proyecto

| Capa | Ruta | Descripción |
| --- | --- | --- |
| App Android | `android/app/` | Kotlin + WebView UI + terminal nativa. |
| Instalador modular | `android/app/src/main/java/com/openclaw/android/installer/` | `InstallationOrchestrator`, `ProcessSupervisor`, grupos 1/2/3. |
| Frontend | `android/www/` | React 19 + Vite 7 + Tailwind 4. |
| Frontend (instalador) | `android/www/src/installer/` | Tipos compartidos (`types.ts`, `usePlatforms.ts`). |
| Docs | `docs/`, `android/docs/` | Guías técnicas y operativas. |

Consulta el [README principal](README.md) para la arquitectura completa.

---

## Estilo de código

| Lenguaje | Estilo | Indentación |
| --- | --- | --- |
| Kotlin | [Convenciones oficiales](https://kotlinlang.org/docs/coding-conventions.html) | 4 espacios |
| XML | Convenciones estándar de Android | 2 espacios |
| TypeScript/React | Config ESLint de `android/www/` | 2 espacios |

---

## Consideraciones clave

Al contribuir, ten presente:

- **proot + Alpine** — el runtime de OpenClaw corre dentro de un contenedor proot + Alpine Linux, no como binarios nativos de Android.
- **Instalación modular** — la instalación se organiza en 3 grupos secuenciales (Base → Frameworks → Plataformas). El `InstallationOrchestrator` coordina la ejecución.
- **ProcessSupervisor** — para procesos largos usar siempre `ProcessSupervisor.execute()` con timeout explícito. No usar `Process.waitFor()` sin timeout.
- **Multi-sesión** — el terminal soporta hasta 4 sesiones PTY simultáneas.
- **Rango Android** — la app objetivo es **`minSdk 31` → `targetSdk 35`** (Android 12 a 14).
- **Idempotencia** — los scripts de instalación/actualización deben poder ejecutarse múltiples veces sin efectos secundarios.

> 🔥 Antes de tocar el runtime lee [android/docs/REGLAS_CRITICAS.md](android/docs/REGLAS_CRITICAS.md).

---

## Reportar issues

- **Bugs**: incluye versión de Android, modelo del dispositivo, versión de Termux y pasos de reproducción.
- **Features**: describe el caso de uso y la propuesta de implementación.
- **Seguridad**: consulta [SECURITY.md](SECURITY.md) para divulgación responsable.

---

## Licencia

Al contribuir aceptas que tus cambios se distribuirán bajo la licencia **MIT** del proyecto (ver [LICENSE](LICENSE)).
