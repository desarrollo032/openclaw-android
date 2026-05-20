# 🎨 Frontend React

> El frontend vive en `www/` y se empaqueta como **assets locales** para WebView.
> Sin dependencia de red externa.

---

## 🧰 Stack

| Herramienta | Versión | Propósito |
|:------------|:--------|:----------|
| React | 19 | UI framework |
| Vite | 7 | Bundler y dev server |
| TypeScript | 5 | Tipado estático |
| Tailwind CSS | 4 | Estilos utilitarios |
| Lucide React | — | Iconos |
| Vitest | 2.1 | Tests unitarios |
| Testing Library | 16 | Tests de componentes |
| Playwright | 1.50 | Tests E2E |

---

## 📁 Estructura

```
www/src/
├── api/           Clientes HTTP (client, gateway, terminal)
├── components/    UI reutilizable (23 componentes)
├── hooks/         Estado compartido (4 hooks)
├── i18n/          Traducciones (es/en)
├── installer/     Tipos y hooks del instalador
├── lib/           Bridge, router, utilidades
├── screens/       Pantallas (16)
├── styles/        CSS global
├── test/          Tests y setup
└── utils/         Helpers Android/WebView
```

---

## 🔧 Build

```powershell
npm --prefix www ci
npm --prefix www run build
```

> Gradle ejecuta el build mediante `:app:buildWebUI` y copia `dist/` a `app/src/main/assets/www`.

---

## 🔌 Bridge

Usar helpers de `src/lib/bridge.ts` para comunicarse con `window.OpenClaw`:

```typescript
import { bridge } from '../lib/bridge'

const status = bridge.callJson<{ installed: boolean }>('getSetupStatus')
```

En tests, el bridge se mockea desde `src/test/setup.ts`.

---

## 🖥️ Pantallas

| Pantalla | Archivo | Propósito |
|:---------|:--------|:----------|
| **Dashboard** | `screens/Dashboard.tsx` | Página principal |
| **Setup** | `screens/Setup.tsx` | Wizard de instalación |
| **Chat** | `screens/Chat.tsx` | Chat con OpenClaw |
| **Terminal** | `screens/Terminal.tsx` | Terminal en WebView |
| **Logs** | `screens/Logs.tsx` | Visor de logs |
| **Memory** | `screens/Memory.tsx` | Memoria y contexto |
| **Skills** | `screens/Skills.tsx` | Habilidades |
| **Channels** | `screens/Channels.tsx` | Canales (estable/beta) |
| **Settings*** | `screens/Settings*.tsx` | 8 pantallas de configuración |

---

## 🧩 Componentes principales

| Componente | Propósito |
|:-----------|:----------|
| `GatewayStatus` | Estado del gateway |
| `GatewayLogViewer` | Visor de logs |
| `InstallationCard` | Estado de instalación |
| `GroupCard` | Grupo de instalación |
| `PhaseList` | Lista de fases |
| `PlatformSelector` | Selector de plataformas |
| `TerminalView` | Vista de terminal |
| `EnvironmentInstallCard` | Instalación de entorno |
| `LocaleProvider` | Proveedor de idioma |
| ... +14 más | |

---

## 🧪 Tests

```powershell
npm --prefix www test -- --run
npm --prefix www run lint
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
| 📦 **Build local** | Compatible con WebView local (sin CDN) |

---

## 📚 Documentos relacionados

- [🔌 API del bridge](puente.md)
- [🏗️ Arquitectura](arquitectura.md)
- [🧪 Testing](testing.md)
