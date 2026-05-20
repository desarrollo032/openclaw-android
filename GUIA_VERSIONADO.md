# 📦 Guía de versionado

> Política de versionado semántico para OpenClaw Android.

![SemVer](https://img.shields.io/badge/versioning-SemVer-FF6600?style=flat)

---

## 📐 Formato

```
MAJOR.MINOR.PATCH
```

| Componente | Cuándo incrementar |
|:-----------|:-------------------|
| **MAJOR** 🏗️ | Cambios incompatibles en bridge, instalador o estructura de datos |
| **MINOR** ✨ | Nuevas funcionalidades compatibles hacia atrás |
| **PATCH** 🐛 | Bug fixes, mejoras internas, documentación |

---

## 🧩 ¿Qué versionamos?

| Componente | Rango | Ejemplo |
|:-----------|:------|:--------|
| App Android (`com.openclaw.android`) | `MAJOR.MINOR.PATCH` | `1.2.3` |
| Frontend React (`android/www`) | Sigue versión de app | `1.2.3` |
| Scripts de instalación | Siguen versión de app | `1.2.3` |
| Bridge API | `MAJOR` = cambios incompatibles | Documentado en `BRIDGE.md` |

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
- [ ] Bridge documentado en `BRIDGE.md`
- [ ] Versión actualizada en `build.gradle.kts`

---

## 🔄 Ciclo de release

```
main (desarrollo) → tag vX.Y.Z → release · APK
```
