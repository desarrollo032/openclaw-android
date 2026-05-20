# 🧪 Testing

> Guía de pruebas para OpenClaw Android.

![Vitest](https://img.shields.io/badge/Vitest-2.1-6E9F18?style=flat&logo=vitest)
![Testing Library](https://img.shields.io/badge/Testing%20Library-16-FF3333?style=flat)
![Playwright](https://img.shields.io/badge/Playwright-1.50-45BA4B?style=flat&logo=playwright)
![JUnit](https://img.shields.io/badge/JUnit-5-25A162?style=flat)

---

## 📋 Stack de testing

| Capa | Herramienta | Alcance |
|:-----|:------------|:--------|
| **Kotlin** 🧩 | JUnit 5 + Mockito | Bridge, instalador, scripts, terminal, proot |
| **React** ⚛️ | Vitest + Testing Library | Componentes, hooks, bridge mocking |
| **E2E** 🎭 | Playwright | Integración WebView (futuro) |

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
npm --prefix android/www test -- --run
npm --prefix android/www run lint
```

### Tests existentes

| Test | Archivo | Descripción |
|:-----|:--------|:------------|
| `App.test.tsx` | `test/App.test.tsx` | Renderizado de App |
| `bridge.test.ts` | `test/bridge.test.ts` | Bridge calls |
| `androidBridge.test.ts` | `test/androidBridge.test.ts` | Android bridge helpers |
| `router.test.tsx` | `test/router.test.tsx` | Navegación |
| `useGatewayStatus.test.tsx` | `test/useGatewayStatus.test.tsx` | Gateway hook |

---

## 🧪 Escribir tests

### Bridge mocking

```typescript
// test/setup.ts provee mocks completos de window.OpenClaw
import { vi } from 'vitest';

window.OpenClaw = {
  getSetupStatus: vi.fn(),
  startGateway: vi.fn(),
  // ... todos los métodos del bridge
};
```

### Test de hook

```typescript
import { renderHook } from '@testing-library/react';
import { useGatewayStatus } from '../hooks/useGatewayStatus';

it('returns status', () => {
  const { result } = renderHook(() => useGatewayStatus());
  expect(result.current.state).toBeDefined();
});
```

---

## 📐 Coverage deseado

| Área | Objetivo | Prioridad |
|:-----|:---------|:----------|
| Bridge methods | 🔴 Alta | Cada método nuevo debe tener test |
| Instalador | 🔴 Alta | Scripts, fases, errores |
| Gateway | 🟡 Media | Estados, reinicios, logs |
| Terminal | 🟡 Media | Sesiones, límites, escritura |
| Frontend | 🟡 Media | Hooks, componentes críticos |
| UI/Integration | 🟢 Baja | Flujos completos (Playwright) |
