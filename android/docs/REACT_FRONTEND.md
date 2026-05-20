# 🎨 Frontend React

> El frontend vive en `android/www` y se empaqueta como **assets locales** para WebView. Sin dependencia de red externa.

![React](https://img.shields.io/badge/React-19-61DAFB?style=flat&logo=react)
![Vite](https://img.shields.io/badge/Vite-7-646CFF?style=flat&logo=vite)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?style=flat&logo=typescript)
![Tailwind](https://img.shields.io/badge/Tailwind-4-06B6D4?style=flat&logo=tailwindcss)
![Vitest](https://img.shields.io/badge/Vitest-2.1-6E9F18?style=flat&logo=vitest)

---

## 🧰 Stack

| Herramienta | Versión | Propósito |
|:------------|:--------|:----------|
| **React** ⚛️ | 19 | UI framework |
| **Vite** ⚡ | 7 | Bundler |
| **TypeScript** 📘 | 5 | Tipado |
| **Tailwind CSS** 🎨 | 4 | Estilos |
| **Lucide React** 🎯 | — | Iconos |
| **Vitest** 🧪 | — | Tests unitarios |
| **Testing Library** 🧪 | — | Tests de componentes |
| **Playwright** 🎭 | — | Tests E2E |

---

## 📁 Estructura

```
android/www/src/
├── api/          📡  Clientes HTTP (client, gateway, terminal)
├── components/  🧩  UI reutilizable (23 componentes)
├── hooks/       🪝  Estado compartido (4 hooks)
├── i18n/        🌍  Traducciones (es/en)
├── installer/   📦  Tipos y hooks del setup
├── lib/         🔌  Bridge, router, utilidades
├── screens/     🖥️  Pantallas (16)
├── styles/      🎨  CSS global
├── test/        🧪  Tests y setup
└── utils/       🛠️  Helpers Android/WebView
```

---

## 🔧 Build

```powershell
npm --prefix android/www ci
npm --prefix android/www run build
```

> 💡 Gradle ejecuta el build mediante `:app:buildWebUI` y copia `dist/` a `android/app/src/main/assets/www`.

---

## 🔌 Bridge

Usar helpers de `src/lib/bridge.ts` para comunicarse con `window.OpenClaw`. En tests, mockear el bridge desde `src/test/setup.ts`.

```typescript
import { bridge } from '../lib/bridge';

const status = bridge.callJson<{ installed: boolean }>('getSetupStatus');
```

---

## 🖥️ Pantallas

| Pantalla | Archivo | Propósito |
|:---------|:--------|:----------|
| **Dashboard** 🏠 | `screens/Dashboard.tsx` | Página principal |
| **Setup** 📦 | `screens/Setup.tsx` | Wizard de instalación |
| **Chat** 💬 | `screens/Chat.tsx` | Chat con OpenClaw |
| **Terminal** 🖥️ | `screens/Terminal.tsx` | Terminal WebView |
| **Logs** 📋 | `screens/Logs.tsx` | Visor de logs |
| **Memory** 🧠 | `screens/Memory.tsx` | Memoria/contexto |
| **Skills** 🛠️ | `screens/Skills.tsx` | Habilidades |
| **Channels** 📡 | `screens/Channels.tsx` | Canales |
| **Settings** ⚙️ | `screens/Settings*.tsx` | 8 pantallas de configuración |

---

## 🧩 Componentes principales

| Componente | Propósito |
|:-----------|:----------|
| `GatewayStatus` 🌐 | Estado del gateway |
| `GatewayLogViewer` 📋 | Visor de logs |
| `InstallationCard` 📦 | Estado de instalación |
| `GroupCard` 🧱 | Grupo de instalación |
| `PhaseList` 📊 | Lista de fases |
| `PlatformSelector` 🧩 | Selector de plataformas |
| `TerminalView` 🖥️ | Vista de terminal |
| `EnvironmentInstallCard` 🏗️ | Instalación de entorno |
| `LocaleProvider` 🌍 | Proveedor de idioma |
| ... y 14 más | |

---

## 🧪 Tests

```powershell
npm --prefix android/www test -- --run
npm --prefix android/www run lint
```

---

## 📐 Reglas

| Regla | Descripción |
|:------|:------------|
| 🔌 **Helpers de bridge** | No acceder a `window.OpenClaw` directamente |
| 🌍 **Traducciones** | Textos en `i18n/locales/` |
| 🚫 **Sin estado duplicado** | Entre bridge y UI |
| 🧪 **Hooks con eventos** | Probar hooks que escuchan eventos nativos |
| 📡 **Sin red externa** | No depender de red para carga en WebView |
