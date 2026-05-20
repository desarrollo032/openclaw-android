# 🧪 Testing

> Guía completa de pruebas para OpenClaw Android.

---

## 📋 Stack de testing

| Capa | Herramienta | Alcance |
|:-----|:------------|:--------|
| **Kotlin** | JUnit 5 + Mockito | Bridge, instalador, scripts, terminal, PRoot |
| **React** | Vitest + Testing Library | Componentes, hooks, bridge mocking |
| **E2E** | Playwright | Integración WebView (futuro) |

---

## 🧩 Tests Android (Kotlin)

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest
```

### Tests existentes

| Test | Archivo | Descripción |
|:-----|:--------|:------------|
| `AssetDetectorTest` | `test/.../AssetDetectorTest.kt` | Detección de assets |
| `InstallScriptTest` | `test/.../InstallScriptTest.kt` | Scripts de instalación |
| `OpenClawExtensionsTest` | `test/.../OpenClawExtensionsTest.kt` | Utilidades |
| `OpenClawInstallerTest` | `test/.../OpenClawInstallerTest.kt` | Instalador |
| `OpenClawProotExtractionTest` | `test/.../OpenClawProotExtractionTest.kt` | Extracción PRoot |
| `OpenClawTerminalActivityTest` | `test/.../OpenClawTerminalActivityTest.kt` | Terminal |
| `OpenClawTerminalManagerTest` | `test/.../OpenClawTerminalManagerTest.kt` | Gestión de sesiones |
| `OpenClawRuntimeLayoutTest` | `test/.../OpenClawRuntimeLayoutTest.kt` | Layout runtime |

---

## ⚛️ Tests React

```powershell
npm --prefix www test -- --run
npm --prefix www run lint
```

### Tests existentes

| Test | Archivo | Descripción |
|:-----|:--------|:------------|
| `App.test.tsx` | `test/App.test.tsx` | Renderizado de App |
| `bridge.test.ts` | `test/bridge.test.ts` | Llamadas al bridge |
| `androidBridge.test.ts` | `test/androidBridge.test.ts` | Helpers Android |
| `router.test.tsx` | `test/router.test.tsx` | Navegación |
| `useGatewayStatus.test.tsx` | `test/useGatewayStatus.test.tsx` | Hook del gateway |

---

## ✍️ Escribir tests

### Bridge mocking

```typescript
// test/setup.ts provee mocks completos de window.OpenClaw
import { vi } from 'vitest'

window.OpenClaw = {
  getSetupStatus: vi.fn(),
  startGateway: vi.fn(),
  // ... todos los métodos del bridge
}
```

### Test de hook

```typescript
import { renderHook } from '@testing-library/react'
import { useGatewayStatus } from '../hooks/useGatewayStatus'

it('returns status', () => {
  const { result } = renderHook(() => useGatewayStatus())
  expect(result.current.state).toBeDefined()
})
```

---

## 🎯 Cobertura deseada

| Área | Prioridad | Objetivo |
|:-----|:----------|:---------|
| Bridge methods | 🔴 Alta | Cada método nuevo debe tener test |
| Instalador | 🔴 Alta | Scripts, fases, errores |
| Gateway | 🟡 Media | Estados, reinicios, logs |
| Terminal | 🟡 Media | Sesiones, límites, escritura |
| Frontend | 🟡 Media | Hooks, componentes críticos |
| UI/Integración | 🟢 Baja | Flujos completos (Playwright) |

---

## 📚 Documentos relacionados

- [📐 Reglas críticas](referencia/reglas-criticas.md)
- [🎯 Revisión y optimización](referencia/revision.md)
- [🎨 Frontend](frontend.md)
