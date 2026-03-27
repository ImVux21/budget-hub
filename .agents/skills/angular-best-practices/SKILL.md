# Angular Best Practices (v19+)

## Core Philosophy
- **Signals-first Reactivity**: Use `signal()`, `computed()`, `effect()`, `linkedSignal()`, `resource()`.
- **Standalone components by default**: No NgModules.
- **Zoneless execution**: Use `provideExperimentalZonelessChangeDetection()` for performance.
- **Declarative patterns**: Use `resource()` and `httpResource()` for data fetching over `Observable` when appropriate.

## Component Design
- **Signal-based inputs/outputs**: Use `input()`, `output()`, `model()`.
- **Control Flow (@if, @for, @switch)**: Standard built-in control flow over `ngIf/ngFor`.
- **Deferrable Views (@defer)**: Strategic lazy loading for weightier components.
- **Content Projection**: Use `<ng-content>` or `@Component({ selectors: '...' })`.

## Data Management & HTTP
- **resource()**: Use for managing data-fetching state automatically.
- **HttpClient**: Use `provideHttpClient(withFetch())`.
- **Interceptors**: Use functional interceptors.

## Performance & Optimization
- **OnPush Change Detection**: Default to `OnPush` for all components.
- **Hydration**: Use `provideClientHydration()` for SSR/SSG.
- **Route providers**: Load providers only when the route is active.
