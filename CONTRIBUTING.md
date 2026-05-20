# 🤝 CONTRIBUTING

> Gracias por tu interés en contribuir a OpenClaw Android.

![PRs](https://img.shields.io/badge/PRs-welcome-22BB66?style=flat&logo=github)
![Conventional Commits](https://img.shields.io/badge/commits-conventional-FF6600?style=flat)

---

## 📋 Requisitos

- Android SDK 35
- JDK 17+
- Node.js 22
- Dispositivo Android 12+ `arm64-v8a` para pruebas reales

---

## 🔧 Setup local

```powershell
git clone <repo>
cd openclaw-android
npm --prefix android/www ci
```

---

## 🚀 Flujo de trabajo

1. **Fork** el repositorio
2. Crea una **rama** (`git checkout -b feature/mi-feature`)
3. **Commit** tus cambios (`git commit -m "feat: ..."`)
4. **Push** a la rama (`git push origin feature/mi-feature`)
5. Abre un **Pull Request**

> 💡 **Conventional Commits**: Usa `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:` como prefijos.

---

## 🧪 Antes de enviar un PR

- [ ] Los tests pasan localmente
- [ ] El código sigue las reglas de `REGLAS_CRITICAS.md`
- [ ] Los cambios en bridge tienen docs actualizados en `BRIDGE.md`
- [ ] Los cambios en instalación actualizan `INSTALACION.md` y `troubleshooting.md`
- [ ] No se modificaron assets generados (`assets/www/`) manualmente

```powershell
# Verificar tests
.\gradlew.bat :app:testDebugUnitTest
npm --prefix www test -- --run

# Verificar build completo
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:compileDebugKotlin
```

---

## 📚 Documentación

Al cambiar componentes documentados, actualiza el documento correspondiente:

| Si cambias... | Actualiza... |
|:--------------|:-------------|
| Bridge/métodos | `BRIDGE.md` |
| Instalación/scripts | `INSTALACION.md` |
| Gateway/proot | `GATEWAY.md` |
| Terminal/sesiones | `TERMINAL.md` |
| Frontend/componentes | `REACT_FRONTEND.md` |
| Reglas de desarrollo | `REGLAS_CRITICAS.md` |

---

## 📐 Estilo de código

- **Kotlin**: Sigue el estilo estándar de Kotlin + `@JavascriptInterface` para bridge
- **React/TS**: ESLint + Prettier configurados en `android/www`
- **Scripts shell**: Idempotentes, reportan `PHASE:<key>:<status>:<message>`

---

## 🐛 Reportar bugs

Abre un issue con:
- Descripción clara del problema
- Pasos para reproducir
- Comportamiento esperado vs real
- Logs relevantes (`OpenClawLogsActivity`)
- Modelo de dispositivo y versión de Android
