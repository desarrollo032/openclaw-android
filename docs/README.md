# 📚 Documentación — OpenClaw Android

> App Android nativa que ejecuta **OpenClaw** dentro de un entorno **Alpine Linux** aislado con `proot`.
> Interfaz **React** empaquetada en WebView + bridge Kotlin nativo.

---

## ⚡ Inicio rápido

```powershell
cd android
npm --prefix www ci
.\gradlew.bat :app:buildWebUI
.\gradlew.bat :app:assembleDebug
```

[📖 Guía rápida →](guia-rapida.md)

---

## 📖 Documentación

### Fundamentos

| Documento | Descripción |
|:----------|:------------|
| [🚀 Guía rápida](guia-rapida.md) | Requisitos, build, tests y verificación |
| [🏗️ Arquitectura](arquitectura.md) | Capas del sistema, componentes y flujo de datos |
| [📦 Instalación](instalacion.md) | Proceso de instalación de Alpine, Node.js y plataformas |

### Componentes

| Documento | Descripción |
|:----------|:------------|
| [🔌 Puente (Bridge)](puente.md) | API de comunicación WebView ↔ Kotlin |
| [🌐 Gateway](gateway.md) | Servicio HTTP embebido en foreground service |
| [🖥️ Terminal](terminal.md) | Terminal PTY con sesiones múltiples |
| [🎨 Frontend](frontend.md) | UI React con Vite, TypeScript y Tailwind |

### Calidad y seguridad

| Documento | Descripción |
|:----------|:------------|
| [🎯 Uso](uso.md) | Cómo usar la app: gateway, terminal y configuración |

| Documento | Descripción |
|:----------|:------------|
| [🧪 Testing](testing.md) | Guía completa de pruebas unitarias |
| [🔒 Seguridad](seguridad.md) | Políticas y buenas prácticas de seguridad |
| [🔧 Troubleshooting](troubleshooting.md) | Problemas comunes y sus soluciones |

### Desarrollo

| Documento | Descripción |
|:----------|:------------|
| [🤝 Contribución](contribucion.md) | Cómo contribuir al proyecto |
| [📜 Historial de cambios](changelog.md) | Registro de versiones y cambios |

### Guías

| Documento | Descripción |
|:----------|:------------|
| [🔢 Alineación 16 KB](guias/alineacion-16kb.md) | Compatibilidad con Android 15+ |
| [📦 Versionado semántico](guias/versionado.md) | Política de versiones |

### Referencia técnica

| Documento | Descripción |
|:----------|:------------|
| [📐 Reglas críticas](referencia/reglas-criticas.md) | Invariantes del sistema |
| [🎯 Revisión y optimización](referencia/revision.md) | Deuda técnica y checklists |
| [🤖 Agentes de IA](referencia/agentes.md) | Agentes disponibles para desarrollo |

### Archivo

| Documento | Descripción |
|:----------|:------------|
| [🔬 Informe de investigación](research/informe-investigacion.md) | Reporte histórico de investigación técnica |

---

## 🧱 Stack tecnológico

| Capa | Tecnología | Propósito |
|:-----|:-----------|:----------|
| 📱 **Host** | Android 12+ (API 31) | Dispositivo anfitrión |
| 🐧 **Base OS** | Alpine Linux 3.23 | Entorno mínimo Linux |
| 🏗️ **Virtualización** | PRoot (estático ARM64) | Syscalls sin root |
| ⚡ **Runtime** | Node.js 22.x | Ejecución de plataformas |
| 🎨 **Frontend** | React 19 + Vite 7 + Tailwind 4 | UI nativa en WebView |
| 🔌 **Bridge** | Kotlin ↔ JS (`@JavascriptInterface`) | Comunicación nativa |
| 🖥️ **Terminal** | Termux AARs (PTY) | Hasta 4 sesiones simultáneas |
| 🌐 **Gateway** | HTTP embebido en foreground service | API REST + WebSocket |

---

## 📁 Estructura del proyecto

```
openclaw-android/
├── .github/workflows/   # CI/CD
├── docs/                # Documentación (estás aquí)
├── app/                 # Módulo Android/Kotlin
│   ├── src/main/        # Código fuente Kotlin
│   ├── src/test/        # Tests unitarios
│   └── libs/            # AARs de Termux
├── www/                 # UI React/Vite
│   └── src/             # Código fuente React
├── gradle/              # Wrapper Gradle
├── gradlew(.bat)
└── settings.gradle.kts
```

---

> 🔗 [Repositorio](https://github.com/user/openclaw-android) · [Licencia MIT](../LICENSE)
