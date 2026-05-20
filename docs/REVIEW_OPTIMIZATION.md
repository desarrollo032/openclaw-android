![Priority](https://img.shields.io/badge/priority-high-red?style=flat-square)
![Status](https://img.shields.io/badge/status-actionable-blue?style=flat-square)
![Category](https://img.shields.io/badge/category-review_guide-orange?style=flat-square)

# 🎯 Revisión y Optimización — OpenClaw Android

> Guía priorizada para revisar, optimizar y estabilizar el código del proyecto. Organizado por impacto: lo que **rompe**, lo que **frena**, y lo que **mejora**.

---

## 🔴 Prioridad Máxima — Bloqueantes

> Estas issues causan fallos concretos o comportamiento incorrecto. Atender **inmediatamente**.

### Instalación

| Issue | Impacto | Archivo |
|-------|---------|---------|
| HTTPS dentro de PRoot falla si no se precargan índices | ❌ Instalación falla en redes sin caché previa | `OpenClawProot.kt` |
| Scripts shell con placeholders `{{...}}` no validan sintaxis | ⚠️ Error silencioso en reemplazo | `BaseInstallScript.kt`, `FrameworkInstallScript.kt` |
| `apk update --no-network` sin verificar que índices existan | ❌ Falla con mensaje críptico | `base-install.sh` |

### Gateway

| Issue | Impacto | Archivo |
|-------|---------|---------|
| Gateway puede iniciar sin verificar que Node.js esté instalado | ❌ READY falso positivo | `OpenClawGatewayService.kt` |
| Logs persistentes sin límite de tamaño | ⚠️ Consume almacenamiento | `OpenClawLogger.kt` |

### Terminal

| Issue | Impacto | Archivo |
|-------|---------|---------|
| Sesiones terminal no verifican que PRoot esté activo | ❌ Escribir a terminal muerta | `OpenClawTerminalManager.kt` |
| `writeToTerminal` sin validación de sesión | ❌ Posible crash | `TerminalBridge.kt` |

---

## 🟠 Prioridad Media — Fricción

> Estas issues complican el desarrollo, testing o debugging. Atender **próximo sprint**.

### Testing

| Issue | Impacto | Archivos |
|-------|---------|----------|
| `OpenClawProot` sin tests unitarios (métodos clave) | ⚠️ Riesgo alto en regresiones | `OpenClawProotTest.kt` (no existe) |
| `BaseInstallScript` sin tests (lógica de placeholders) | ⚠️ Riesgo en cambios de script | `BaseInstallScriptTest.kt` (no existe) |
| Scripts de instalación sin tests de integración | ⚠️ No detectan cambios en Alpine repos | — |
| Gateway sin test de health-check | ⚠️ Falso positivo no detectable | — |

### Código

| Issue | Impacto | Archivo |
|-------|---------|---------|
| Varios métodos sin documentación KDoc | 🐌 Dificulta onboarding | Múltiples |
| Excepciones sin stacktrace en algunos bridges | 🐌 Debugging difícil | `SetupBridge.kt` |
| Constantes duplicadas (URLs de Alpine repos) | 🐌 Inconsistencia potencial | Múltiples |

---

## 🟢 Prioridad Baja — Mejora Continua

> Estas issues son deseables pero no urgentes. Atender **cuando haya tiempo**.

| Issue | Beneficio |
|-------|-----------|
| Tests de rendimiento del gateway con carga | Conocer límites |
| Benchmarks de PRoot vs nativo | Documentar overhead |
| Health-check automático periódico | Detección temprana de falls |
| UI de logs con filtros y búsqueda | Mejor experiencia debugging |
| Tema oscuro nativo Android consistente | Consistencia visual |

---

## ✅ Checklist de Revisión

### Pre-commit

- [ ] ¿El bridge expone `@JavascriptInterface` correctamente?
- [ ] ¿Manejé errores con `try/catch`?
- [ ] ¿Agregué log de entrada/salida?
- [ ] ¿Verifiqué nulabilidad de parámetros?

### Pre-release

- [ ] Tests Kotlin: `./gradlew test`
- [ ] Tests React: `cd www && pnpm test`
- [ ] TypeScript: `cd www && pnpm typecheck`
- [ ] Lint Kotlin: `./gradlew ktlintCheck`
- [ ] Lint React: `cd www && pnpm lint`
- [ ] Verificar cambio de repos HTTPS→HTTP en scripts (si aplica)

### Pre-deploy

- [ ] Probar instalación limpia en dispositivo físico
- [ ] Verificar gateway inicia correctamente
- [ ] Probar terminal interactiva
- [ ] Verificar persistencia en segundo plano
- [ ] Verificar logs desde notificación

---

> 🔗 **Ver también:** [REGLAS_CRITICAS.md](REGLAS_CRITICAS.md) | [TESTING.md](../../docs/TESTING.md)
