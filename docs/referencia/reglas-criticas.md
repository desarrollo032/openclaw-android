# 📐 Reglas críticas

> Reglas que protegen las zonas más frágiles del proyecto. Violarlas puede causar bugs difíciles de rastrear.

---

## ⚙️ Procesos

| Regla | Descripción |
|:------|:------------|
| 🛡️ **Usar `ProcessSupervisor`** | Para procesos largos, gateway, comandos asíncronos y cleanup |
| 🚫 **No `ProcessBuilder` directo** | Si necesitas timeout, logs o control de ciclo de vida |
| 📖 **Leer stdout y stderr** | Para evitar bloqueos por buffer lleno |
| ⏱️ **Timeouts explícitos** | Siempre definir timeouts en operaciones de I/O |

---

## 📦 Instalador

| Regla | Descripción |
|:------|:------------|
| 📜 **Emitir `PHASE`** | Todo script debe emitir `PHASE:<key>:<status>:<message>` |
| 🔁 **Idempotencia** | Los pasos deben ejecutarse múltiples veces sin efecto secundario |
| ✅ **Revalidar con `apk info -e`** | Después de `apk add`, validar antes de marcar fallo definitivo |
| 🧩 **No marcar grupo completo si falta esencial** | No marcar grupo como completo si falta una dependencia esencial |

---

## 🔌 Bridge

| Regla | Descripción |
|:------|:------------|
| 🔒 **Argumentos simples** | `@JavascriptInterface` con `String`, `Boolean`, `Int` |
| 📦 **JSON para complejos** | Estructuras complejas como JSON string |
| 🚫 **Sin ejecución arbitraria** | No exponer sin gesto explícito del usuario |
| 📝 **Documentar** | Cada método nuevo en `docs/puente.md` |

---

## 🎨 Frontend

| Regla | Descripción |
|:------|:------------|
| 🔌 **Helpers de bridge** | No acceder a `window.OpenClaw` directamente |
| 🧪 **Mocks para tests** | Mantener mocks actualizados en `src/test/setup.ts` |
| 📡 **Sin red externa** | No hacer fetch a assets remotos para la experiencia principal |
| 📦 **Build local** | Compatible con WebView local (sin CDN) |

---

## 🖥️ Terminal

| Regla | Descripción |
|:------|:------------|
| 🔢 **Límite de 4 sesiones** | No exceder sin cambiar UI y tests |
| 🚫 **No bloquear UI** | Comandos largos por `ProcessSupervisor` |
| ✂️ **Throttling de logs** | Para no saturar la UI |
| 🧹 **Limpiar sesiones** | Al cerrar la terminal |

---

## 🔒 Seguridad

| Regla | Descripción |
|:------|:------------|
| 🔑 **No loguear tokens** | Completos |
| 📝 **No guardar secretos** | En Markdown ni en el repositorio |
| 🧠 **No prompts/memoria local** | Ni notas personales en el repositorio |
| 🏠 **Gateway local** | Salvo decisión explícita de arquitectura |

---

## 🏗️ Build

| Regla | Descripción |
|:------|:------------|
| 📦 **Frontend primero** | Debe compilar antes de copiar assets |
| 🚫 **No editar `assets/www/`** | Si el cambio viene de `www/src` |
| ✅ **Verificar `compileDebugKotlin`** | Después de tocar Kotlin |
| ✅ **Verificar `npm run build`** | Después de tocar React |

---

## 📚 Documentos relacionados

- [🎯 Revisión y optimización](revision.md)
- [🔌 Puente (Bridge)](../puente.md)
- [🔒 Seguridad](../seguridad.md)
