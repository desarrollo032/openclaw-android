# 🔒 Seguridad

> Políticas y buenas prácticas de seguridad para OpenClaw Android.

---

## 🐛 Reportar vulnerabilidades

Si encuentras una vulnerabilidad de seguridad, **no abras un issue público**. Envía un email a:

```
security@openclaw.com
```

Espera la confirmación de recepción antes de divulgar públicamente.

---

## 🛡️ Prácticas de seguridad

### Bridge Android — React

| Regla | Descripción |
|:------|:------------|
| 🚫 **Sin ejecución arbitraria** | No sin acción explícita del usuario |
| 🔒 **Argumentos simples** | Solo `String`, `Boolean`, `Int` en `@JavascriptInterface` |
| 📦 **Estructuras complejas** | Como JSON string, no objetos serializados directamente |

### Gateway

| Regla | Descripción |
|:------|:------------|
| 🔐 **Token local** | Redactado en logs. No se registra completo |
| 🚫 **Sin exposición externa** | No abrir a interfaces externas sin diseño de seguridad explícito |
| 🧹 **Cleanup** | `ProcessSupervisor.kill("gateway")` para cierre controlado |

### Logs

| Regla | Descripción |
|:------|:------------|
| ✂️ **Throttling** | Los logs tienen límite para no saturar UI ni disco |
| 🔑 **Sin tokens** | Los tokens de acceso se redactan automáticamente |
| 🗑️ **Limpieza** | `OpenClawLogsActivity` permite limpiar logs persistentes |

### Frontend

- No depender de red externa para carga en WebView
- Assets servidos localmente desde `assets/www/`
- Build verificado por Gradle antes de empaquetar

---

## 🔄 Actualizaciones

Las actualizaciones de seguridad se aplican mediante:

1. `checkForUpdates()` desde el bridge
2. `applyUpdate(component)` para componentes específicos
3. `updateOpenClaw()` dentro de PRoot

---

## 📚 Documentos relacionados

- [📐 Reglas críticas](referencia/reglas-criticas.md)
- [🤝 Contribución](contribucion.md)
- [🌐 Gateway](gateway.md)
