# 📦 Versionado semántico

> Política de versionado para OpenClaw Android.

---

## 📐 Formato

```
MAJOR.MINOR.PATCH
```

| Componente | Cuándo incrementar |
|:-----------|:-------------------|
| **MAJOR** | Cambios incompatibles en bridge, instalador o estructura de datos |
| **MINOR** | Nuevas funcionalidades compatibles hacia atrás |
| **PATCH** | Correcciones de bugs, mejoras internas, documentación |

---

## 🧩 ¿Qué versionamos?

| Componente | Rango | Ejemplo |
|:-----------|:------|:--------|
| App Android (`com.openclaw.android`) | `MAJOR.MINOR.PATCH` | `1.2.3` |
| Frontend React (`www/`) | Sigue versión de app | `1.2.3` |
| Scripts de instalación | Siguen versión de app | `1.2.3` |
| Bridge API | `MAJOR` = cambios incompatibles | Documentado en `docs/puente.md` |

---

## 🏷️ Tags

```git
v1.2.3
```

Los tags se crean automáticamente en el workflow de release (`.github/workflows/release.yml`).

---

## 📋 Checklist pre-release

- [ ] `CHANGELOG.md` actualizado
- [ ] Tests pasando (`:app:testDebugUnitTest` + `npm test`)
- [ ] Build completo (`assembleDebug`)
- [ ] Bridge documentado en `docs/puente.md`
- [ ] Versión actualizada en `build.gradle.kts`

---

## 🔄 Ciclo de release

```
main (desarrollo) → tag vX.Y.Z → release · APK
```
