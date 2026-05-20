# Frontend React

El frontend vive en `android/www` y se empaqueta como assets locales para WebView.

## Stack

- React 19 · Vite 7 · TypeScript 5 · Tailwind CSS 4 · Lucide React
- Vitest · Testing Library · Playwright

## Estructura

```
android/www/src/
├── api/          # Clientes HTTP
├── components/   # UI reutilizable
├── hooks/        # Estado compartido
├── i18n/         # Traducciones
├── installer/    # Tipos y hooks del setup
├── lib/          # Bridge, router, utilidades
├── screens/      # Pantallas
├── styles/       # CSS global
├── test/         # Tests
└── utils/        # Helpers Android/WebView
```

## Build

```powershell
npm --prefix android/www ci
npm --prefix android/www run build
```

Gradle ejecuta el build mediante `:app:buildWebUI` y copia la salida a `android/app/src/main/assets/www`.

## Bridge

Usar helpers de `src/lib/bridge.ts` para comunicarse con `window.OpenClaw`. En tests, mockear el bridge desde `src/test/setup.ts`.

## Pantallas

| Pantalla | Ruta |
|---|---|
| Dashboard | `screens/Dashboard.tsx` |
| Setup | `screens/Setup.tsx` |
| Chat | `screens/Chat.tsx` |
| Terminal | `screens/Terminal.tsx` |
| Logs | `screens/Logs.tsx` |
| Memory | `screens/Memory.tsx` |
| Skills | `screens/Skills.tsx` |
| Channels | `screens/Channels.tsx` |
| Settings | `screens/Settings*.tsx` |

## Tests

```powershell
npm --prefix android/www test -- --run
npm --prefix android/www run lint
```

## Reglas

- No acceder a `window.OpenClaw` directamente si existe helper
- Textos traducibles en `i18n/locales/`
- Evitar estado duplicado entre bridge y UI
- Probar hooks que escuchan eventos nativos
- No depender de red externa para carga en WebView
