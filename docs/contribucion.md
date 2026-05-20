# 🤝 Contribución

> Gracias por tu interés en contribuir a OpenClaw Android.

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
npm --prefix www ci
```

---

## 🚀 Flujo de trabajo

1. **Fork** el repositorio
2. Crea una **rama** (`git checkout -b feature/mi-feature`)
3. **Commit** tus cambios (`git commit -m "feat: ..."`)
4. **Push** a la rama (`git push origin feature/mi-feature`)
5. Abre un **Pull Request**

> Usa **Conventional Commits**: `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:` como prefijos.

---

## 🧪 Antes de enviar un PR

- [ ] Los tests pasan localmente
- [ ] El código sigue las [reglas críticas](referencia/reglas-criticas.md)
- [ ] Los cambios en bridge tienen docs actualizados
- [ ] Los cambios en instalación actualizan la documentación correspondiente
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

## 📚 Documentación por componente

| Si cambias... | Actualiza... |
|:--------------|:-------------|
| Bridge / métodos | `docs/puente.md` |
| Instalación / scripts | `docs/instalacion.md` |
| Gateway / PRoot | `docs/gateway.md` |
| Terminal / sesiones | `docs/terminal.md` |
| Frontend / componentes | `docs/frontend.md` |
| Reglas de desarrollo | `docs/referencia/reglas-criticas.md` |

---

## 📐 Estilo de código

- **Kotlin**: Estilo estándar de Kotlin + `@JavascriptInterface` para bridge
- **React/TS**: ESLint + Prettier configurados en `www/`
- **Scripts shell**: Idempotentes, reportan `PHASE:<key>:<status>:<message>`

---

## 🐛 Reportar bugs

Abre un issue con:

- Descripción clara del problema
- Pasos para reproducir
- Comportamiento esperado vs real
- Logs relevantes (`OpenClawLogsActivity`)
- Modelo de dispositivo y versión de Android

---

## 📚 Documentos relacionados

- [📐 Reglas críticas](referencia/reglas-criticas.md)
- [🔒 Seguridad](seguridad.md)
- [📜 Código de conducta](CODE_OF_CONDUCT.md)
