# Frontend React

El frontend vive en `android/www` y se empaqueta como assets locales para WebView.

## Stack

- React 19.
- Vite 7.
- TypeScript 5.
- Tailwind CSS 4.
- Lucide React.
- Vitest, Testing Library y Playwright.

## Estructura

```text
android/www/src/
├── api/          # clientes API
├── components/   # componentes reutilizables
├── hooks/        # estado compartido
├── i18n/         # traducciones
├── installer/    # tipos y hooks del setup
├── lib/          # bridge, router y utilidades
├── screens/      # pantallas
├── styles/       # CSS global
├── test/         # tests y setup
└── utils/        # helpers Android/WebView
```

## Build

```powershell
npm --prefix android/www ci
npm --prefix android/www run build
```

Gradle ejecuta el build con:

```powershell
cd android
.\gradlew.bat :app:buildWebUI
```

## Bridge

Usa helpers de `src/lib/bridge.ts` para hablar con `window.OpenClaw`. En tests, mockea el bridge desde `src/test`.

## Pantallas principales

- `Dashboard`
- `Setup`
- `Chat`
- `Terminal`
- `Logs`
- `Memory`
- `Skills`
- `Channels`
- `Settings*`

## Instalador

Componentes relevantes:

- `InstallationCard`
- `GroupCard`
- `PhaseList`
- `GroupProgressBar`
- `PlatformSelector`
- `LogViewer`

## Tests

```powershell
npm --prefix android/www test -- --run
npm --prefix android/www run lint
```

## Reglas

- No acceder a `window.OpenClaw` directamente desde pantallas si existe helper.
- Mantener textos traducibles en `i18n/locales`.
- Evitar estado duplicado entre bridge y UI.
- Probar hooks que escuchan eventos nativos.
- No depender de red externa para cargar la app dentro del WebView.
