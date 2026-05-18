# Frontend React

La UI se construye con **React 19 + Vite 7 + TypeScript + Tailwind 4** y se comunica con Android mediante el bridge `window.OpenClaw`.

---

## Índice

- [Estructura de `www/src/`](#estructura-de-wwwsrc)
- [Componentes nuevos del instalador modular](#componentes-nuevos-del-instalador-modular)
- [Wizard de Setup — 3 pasos](#wizard-de-setup--3-pasos)
- [Compilación y carga](#compilación-y-carga)
- [Uso del bridge](#uso-del-bridge)
- [Desarrollo local (sin Android)](#desarrollo-local-sin-android)
- [Temas y estilos](#temas-y-estilos)

---

## Estructura de `www/src/`

| Carpeta | Contenido |
| --- | --- |
| `components/` | Elementos reutilizables (botones, cards, layouts, GroupCard, PhaseList, LogViewer). |
| `screens/` | Páginas principales (`Setup`, `Dashboard`, `Chat`, `Memory`, `Settings`, `Skills`, `Logs`, `Terminal`). |
| `hooks/` | Lógica de estado y suscripción a eventos de Android (`useTerminal`, `useGatewayStatus`, `useInstallation`, `useLogs`). |
| `lib/` | Wrappers tipados del bridge, router y API HTTP. |
| `installer/` | Tipos compartidos del instalador modular (`types.ts`, `usePlatforms.ts`). |
| `i18n/` | Cadenas y selector de locale. |
| `utils/` | Utilidades varias. |
| `test/` | Tests de Vitest. |

---

## Componentes nuevos del instalador modular

### `GroupCard.tsx`

Tarjeta que representa un grupo de instalación con progreso en tiempo real:

```tsx
<GroupCard
  groupId="group1"
  title="Base (Alpine)"
  phases={phases}
  progress={75}
  status="installing"
  color="cyan"
/>
```

- Muestra la barra de progreso (`GroupProgressBar`).
- Lista las fases con iconos de estado (`PhaseList`).
- Colores distintos por grupo: cyan (Base), purple (Frameworks).

### `PhaseList.tsx`

Lista de fases de instalación con su estado visual:

- **Pendiente** — círculo gris vacío.
- **Activo** — spinner animado.
- **Completado** — checkmark verde.
- **Error** — equis roja.

### `GroupProgressBar.tsx`

Barra de progreso con gradiente animado y transiciones suaves.

### `LogViewer.tsx`

Visor de logs en vivo estilo terminal:

```tsx
<LogViewer
  logs={logEntries}
  maxHeight="300px"
  autoScroll
/>
```

- Muestra logs con timestamp y nivel.
- Auto-scroll al final.
- Soporte para líneas con nivel (info, warn, error, debug).

### `PlatformSelector.tsx`

Selector de plataformas del Grupo 3:

```tsx
<PlatformSelector
  platforms={availablePlatforms}
  selected={selectedPlatforms}
  onToggle={handleToggle}
  onConfirm={handleConfirm}
  onSkip={handleSkip}
/>
```

- Checkboxes para seleccionar plataformas.
- Botón de omitir (skip) con confirmación.
- Botón de instalar con contador de seleccionadas.

### `InstallationCard.tsx`

Refactorizada para mostrar solo el **Grupo 3 (Plataformas)** en el dashboard:

```tsx
<InstallationCard
  platforms={platforms}
  onInstall={handleInstall}
  onUninstall={handleUninstall}
/>
```

---

## Wizard de Setup — 3 pasos

La pantalla de Setup (`Setup.tsx`) implementa un wizard con 3 estados:

### Paso 1 — Instalación (Grupos 1 + 2)

```text
┌──────────────────────────────────┐
│  Instalación                     │
│                                  │
│  ┌──── Grupo 1: Base ──────────┐ │
│  │ ████████████░░░░ 75%        │ │
│  │ ✓ Alpine rootfs extraído    │ │
│  │ ◌ Sanity check...           │ │
│  └────────────────────────────┘ │
│  ┌──── Grupo 2: Frameworks ───┐ │
│  │ ████████░░░░░░░░ 50%       │ │
│  │ ✓ Node.js instalado        │ │
│  │ ◌ Instalando pnpm...       │ │
│  └────────────────────────────┘ │
│                                 │
│  ┌────────────────────────────┐ │
│  │ Logs en vivo               │ │
│  │ $ apk add nodejs npm       │ │
│  │ fetch https://...          │ │
│  │ (1) Installing nodejs...   │ │
│  └────────────────────────────┘ │
└──────────────────────────────────┘
```

### Paso 2 — Plataformas (Grupo 3)

```text
┌──────────────────────────────────┐
│  Selección de plataformas        │
│                                  │
│  ☑ openclaw-platform-chat       │
│  ☐ openclaw-platform-code       │
│  ☑ openclaw-platform-agent      │
│                                  │
│  [Omitir]     [Instalar (2)]    │
└──────────────────────────────────┘
```

### Paso 3 — Listo

```text
┌──────────────────────────────────┐
│  ✅ Instalación completada       │
│                                  │
│  Bases:     Grupo 1 ✓            │
│  Frameworks: Grupo 2 ✓           │
│  Plataformas: 2 instaladas       │
│                                  │
│  [Ir al Dashboard]               │
└──────────────────────────────────┘
```

### Tipos compartidos (`installer/types.ts`)

```typescript
export type GroupId = 'group1' | 'group2' | 'group3'
export type PhaseStateLabel = 'pending' | 'active' | 'completed' | 'error' | 'skipped'

export interface GroupStatus {
  groupId: GroupId
  label: string
  phases: PhaseInfo[]
  progress: number
  completed: boolean
  error?: string
}

export interface PhaseInfo {
  key: string
  label: string
  state: PhaseStateLabel
  completed: boolean
}

export interface InstallProgressEvent {
  groupId: GroupId
  phaseId: string
  state: PhaseStateLabel
  message: string
  percent: number
}
```

---

## Compilación y carga

1. **Build:** `npm run build` (o `pnpm build`) genera `dist/`.
2. **Sincronización:** la task Gradle `copyWebUIAssets` copia `dist/` a `android/app/src/main/assets/www/`.
3. **Carga en WebView:** se usa **`WebViewAssetLoader`** para interceptar peticiones y servir los archivos desde los assets locales como si fueran un dominio real (`https://appassets.androidplatform.net/assets/www/index.html`). Esto evita problemas de CORS y permite que React Router funcione.

---

## Uso del bridge

Se recomienda concentrar el acceso al bridge en `lib/bridge.ts`:

```typescript
import { bridge } from '../lib/bridge'

// Llamada simple
bridge.call('startGateway')

// Llamada que devuelve JSON
const info = bridge.callJson<{ versionName: string }>('getAppInfo')

// Estado de grupos
const groups = bridge.callJson('getAllGroupsStatus')

// Escuchar eventos nativos
const h = bridge.on('onInstallProgress', (p) => {
  console.log('progreso', p)
})
// ... más tarde
bridge.off('onInstallProgress', h)
```

El bridge está sincronizado al 100% con los métodos expuestos por `AndroidBridge.kt`. Ver [BRIDGE.md](./BRIDGE.md) para la lista completa.

---

## Desarrollo local (sin Android)

Puedes probar la UI en un navegador de escritorio:

1. `npm run dev` en `android/www/`.
2. El frontend detecta que `window.OpenClaw` no existe y activa **Mock Mode**.
3. Las respuestas del bridge se simulan para iterar sobre la UI sin necesidad de un dispositivo.

---

## Temas y estilos

- Tailwind 4 con **CSS variables** para soporte de modo oscuro/claro.
- El selector de tema se sincroniza con los recursos nativos de Android (`colors.xml`) para mantener consistencia visual.
- El tema inicial se intenta leer del sistema vía `bridge.call('getSystemTheme')` con fallback a `prefers-color-scheme`.
- Los componentes del instalador usan colores diferenciados: cyan (Base), purple (Frameworks), green (completado), red (error).
