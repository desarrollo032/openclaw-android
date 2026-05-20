# 🖥️ Terminal PTY

> Terminal nativa para interactuar con **Alpine Linux** y **OpenClaw** desde la app. Basada en los AARs de Termux con hasta 4 sesiones simultáneas.

![Termux](https://img.shields.io/badge/Termux-AAR-000000?style=flat&logo=terminal)

---

## 🧩 Componentes

| Componente | Rol |
|:-----------|:----|
| `OpenClawTerminalActivity` 🖥️ | UI nativa de terminal |
| `OpenClawTerminalManager` 👥 | Registro de sesiones (máx 4) |
| `TerminalBridge` 🔌 | Acceso desde WebView |
| `terminal-emulator.aar` 📦 | Emulador de terminal |
| `terminal-view.aar` 📦 | Vista de terminal |

---

## 👥 Sesiones

| Propiedad | Valor |
|:----------|:------|
| **Máximo** | 4 sesiones |
| **Sesión activa** | Recibe escritura directa |
| **Crear/Cerrar** | Desde UI nativa o bridge |
| **Shell** | Alpine (si runtime listo) |

> 💡 Si el runtime no está listo, la UI informa el estado en vez de crear una sesión inválida.

---

## 🔌 Bridge

| Método | Descripción |
|:-------|:------------|
| `createSession()` | Nueva sesión PTY |
| `switchSession(id)` | Cambia a sesión |
| `closeSession(id)` | Cierra sesión |
| `getTerminalSessions()` | Lista sesiones activas |
| `writeToTerminal(id, data)` | Escribe datos |
| `launchInteractiveCommand(cmd)` | Comando interactivo |
| `runCommand(cmd)` | Comando simple |
| `runCommandAsync(id, cmd)` | Comando async con callback |

---

## ⌨️ Teclas y entrada

La UI incluye **barra de teclas especiales** para:

| Tecla | Función |
|:------|:--------|
| `ESC` ⎋ | Escape |
| `TAB` ⇥ | Tabulación |
| `Ctrl` ⌃ | Control |
| `↑` `↓` | Navegación |
| `Copiar` 📋 | Portapapeles |
| `Pegar` 📋 | Portapapeles |

---

## 🔍 Diagnóstico

Si no abre una sesión:

```
1️⃣ ¿Alpine instalado?         → isAlpineSetupComplete()
2️⃣ ¿< 4 sesiones abiertas?    → getTerminalSessions()
3️⃣ ¿Logs de TerminalActivity? → OpenClawLogger
4️⃣ ¿AARs presentes?           → android/app/libs/
```

---

## 📐 Reglas

| Regla | Descripción |
|:------|:------------|
| 🔢 **Límite de sesiones** | No exceder 4 sin cambiar UI y tests |
| 🚫 **No bloquear UI** | No bloquear el hilo principal con comandos |
| ⏱️ **Comandos largos** | Pasar por `ProcessSupervisor` |
| ✂️ **Logs con throttling** | Para no saturar UI ni disco |
| 🧹 **Limpiar al cerrar** | Sesiones se limpian al cerrar la actividad |
