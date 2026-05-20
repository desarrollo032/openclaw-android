# 🤖 Agents

> Guía de los agentes de IA disponibles para el desarrollo y soporte de OpenClaw Android.

---

## 📋 Agentes disponibles

| Agente | Propósito |
|:-------|:----------|
| **Buffy** 🧠 | Asistente principal. Orquesta tareas complejas y delega en sub-agentes |
| **file-picker** 📁 | Encuentra archivos relevantes en el código por nombre o contexto |
| **code-searcher** 🔍 | Busca patrones en el código con ripgrep |
| **researcher-web** 🌐 | Navega la web para investigar |
| **researcher-docs** 📘 | Lee documentación técnica de librerías/frameworks |
| **basher** 💻 | Ejecuta comandos de terminal y resume salida |
| **code-reviewer-deepseek-flash** 👁️ | Revisa cambios de código y da feedback |
| **browser-use** 🖥️ | Automatiza navegador Chrome para pruebas visuales |
| **thinker-gpt** 🧠 | Razonamiento profundo (requiere conexión ChatGPT) |
| **context-pruner** ✂️ | Administra el contexto de la conversación |

---

## 🧠 Buffy (asistente principal)

Buffy es el agente orquestador que:
- Coordina sub-agentes especializados
- Lee archivos y edita código
- Decide qué herramientas usar según la tarea
- Mantiene coherencia con las convenciones del proyecto

> 💡 Buffy spawns agents via `spawn_agents` tool cuando necesita capacidades específicas.

---

## ⚙️ Reglas para agentes

- **Leer antes de editar**: Siempre leer contexto y archivos relevantes antes de modificar
- **Calidad > velocidad**: Pocos agentes bien informados > muchos agentes apresurados
- **Idempotencia**: Los cambios deben ser seguros para repetir
- **Documentar**: Todo cambio en interfaz pública debe documentarse

---

## 🔗 Referencias

- [Código de Conducta](CODE_OF_CONDUCT.md)
- [Testing](TESTING.md)
- [Troubleshooting](troubleshooting.md)
