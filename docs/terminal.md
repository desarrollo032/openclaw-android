# 🖥️ Terminal PTY

> Terminal nativa para interactuar con **Alpine Linux** y **OpenClaw** desde la app.
> Basada en los AARs de Termux con hasta **4 sesiones simultáneas**.

---

## 🧩 Componentes

| Componente | Rol |
|:-----------|:----|
| `OpenClawTerminalActivity` | UI nativa de terminal |
| `OpenClawTerminalManager` | Registro y gestión de sesiones (máx. 4) |
| `TerminalBridge` | Acceso desde WebView |
| `terminal-emulator.aar` | Librería de emulación de terminal |
| `terminal-view.aar` | Vista de terminal Android |

---

## 👥 Sesiones

| Propiedad | Valor |
|:----------|:------|
| **Máximo** | 4 sesiones simultáneas |
| **Sesión activa** | Recibe escritura directa |
| **Crear/Cerrar** | Desde UI nativa o bridge |
| **Shell** | Alpine (si el runtime está listo) |

> Si el runtime no está listo, la UI informa el estado en vez de crear una sesión inválida.

---

## 🔌 Métodos del bridge

| Método | Descripción |
|:-------|:------------|
| `createSession()` | Crea una nueva sesión PTY |
| `switchSession(id)` | Cambia a una sesión existente |
| `closeSession(id)` | Cierra una sesión |
| `getTerminalSessions()` | Lista sesiones activas |
| `writeToTerminal(id, data)` | Escribe datos en una sesión |
| `launchInteractiveCommand(cmd)` | Ejecuta comando interactivo |
| `runCommand(cmd)` | Comando simple (sin output streaming) |
| `runCommandAsync(id, cmd)` | Comando asíncrono con callback |

---

## ⌨️ Teclas especiales

La barra de herramientas incluye:

| Tecla | Función |
|:------|:--------|
| `ESC` | Escape |
| `TAB` | Tabulación |
| `Ctrl` | Control |
| `↑` / `↓` | Navegación |
| `Copiar` | Portapapeles |
| `Pegar` | Portapapeles |

---

## 🔍 Diagnóstico

Si no se puede abrir una sesión:

```
1. ¿Alpine instalado?           → isAlpineSetupComplete()
2. ¿Hay menos de 4 sesiones?    → getTerminalSessions()
3. Revisar logs de              → OpenClawTerminalActivity
4. ¿AARs presentes?             → android/app/libs/
```

---

## 📐 Reglas

| Regla | Descripción |
|:------|:------------|
| 🔢 **Límite de sesiones** | No exceder 4 sin cambiar UI y tests |
| 🚫 **No bloquear UI** | No bloquear el hilo principal con comandos largos |
| ⏱️ **Comandos largos** | Pasar por `ProcessSupervisor` |
| ✂️ **Logs con throttling** | Para no saturar UI ni disco |
| 🧹 **Limpiar al cerrar** | Las sesiones se limpian al cerrar la actividad |
| ✅ **Validar PRoot** | Verificar que PRoot esté activo antes de escribir |

---

## 📚 Documentos relacionados

- [🔌 API del bridge](puente.md)
- [🏗️ Arquitectura](arquitectura.md)
- [🔧 Troubleshooting](troubleshooting.md)
