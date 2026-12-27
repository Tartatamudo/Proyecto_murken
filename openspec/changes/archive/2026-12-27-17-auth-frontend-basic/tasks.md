# Tasks

> Nota: `backend/` y `frontend/src/router/index.ts` **NO** se modifican en este cambio.

## 1. Frontend — Store de autenticación (`src/stores/auth.ts`)

- [x] 1.1 Crear `frontend/src/stores/auth.ts` con codificación Base64 UTF-8 (`TextEncoder` + `btoa`), estado reactivo (`username`, `isAuthenticated`, `authError`, `submitting`), persistencia temporal en `sessionStorage` (sin `localStorage` ni logs de contraseñas), `login(username, password)` validando contra `GET /api/alertas/resumen`, `logout()` y `handleUnauthorized()`.
- [x] 1.2 Crear `frontend/src/stores/__tests__/auth.spec.ts` verificando codificación UTF-8 (`ñ`/tildes), `login` exitoso, `login` rechazado con `401`, `logout()`, `handleUnauthorized()` e higiene de `sessionStorage`, y confirmar que pasa con `npx vitest run src/stores/__tests__/auth.spec.ts`.

## 2. Frontend — Cliente HTTP (`src/api/client.ts`) y conexión en `src/main.ts`

- [x] 2.1 Extender `frontend/src/api/client.ts` con handlers desacoplados de autenticación (`setAuthTokenProvider` / `setUnauthorizedHandler` / `resetAuthHandlers`), `skipUnauthorizedHandler?: boolean` en `ApiRequestOptions`, inyección automática de `Authorization: Basic <token>` (respetando un `Authorization` explícito en `init.headers` de forma case-insensitive) y manejo de `401 Unauthorized` lanzando `ApiError("Sesión no autorizada o credenciales inválidas.", 401, problem)`.
- [x] 2.2 Registrar los handlers de `useAuthStore()` en `frontend/src/main.ts` después de `app.use(createPinia())` para evitar acoplamiento circular.
- [x] 2.3 Ampliar `frontend/src/api/__tests__/client.spec.ts` cubriendo inyección de `Authorization: Basic ...`, respeto de override explícito en `init.headers`, disparo del callback en `401` y supresión con `skipUnauthorizedHandler`, y confirmar que pasa con `npx vitest run src/api/__tests__/client.spec.ts`.

## 3. Frontend — UI de acceso y cierre de sesión

- [x] 3.1 Crear `frontend/src/components/auth/LoginGate.vue` con `<label for>` + `id`, `autocomplete="username"` / `autocomplete="current-password"`, foco inicial en usuario, guard anti doble envío (`if (authStore.submitting) return`) y errores visibles con `role="alert"`.
- [x] 3.2 Actualizar `frontend/src/App.vue` para mostrar `LoginGate` cuando `!authStore.isAuthenticated` (sin añadir rutas al router) y reemplazar la llamada temprana a `alertasStore.refrescarResumen()` en `onMounted` por un `watch` inmediato sobre `authStore.isAuthenticated` que solo se dispara estando autenticado.
- [x] 3.3 Actualizar `frontend/src/components/AppTopbar.vue` para mostrar el usuario activo y un botón discreto «Cerrar sesión» cuando `authStore.isAuthenticated` sea `true`, invocando `authStore.logout()`.
- [x] 3.4 Crear `frontend/src/components/auth/__tests__/LoginGate.spec.ts` verificando accesibilidad básica (`label`, `autocomplete`, `role="alert"`), envío exitoso, manejo de error `401` y guard anti doble envío, y confirmar que pasa con `npx vitest run src/components/auth/__tests__/LoginGate.spec.ts`.

## 4. Verificación integral de Frontend

- [x] 4.1 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y confirmar 0 errores, 0 warnings y que todos los tests existentes (`AlertasView.spec.ts`, etc.) siguen pasando.

## Workflow follow-up

- Sincronizar delta specs con `openspec-sync-specs` y validar `openspec validate --specs`.
- Archivar el cambio con `openspec-archive-change`.
- Commit atómico en `feature/17-auth-frontend-basic` y merge `--no-ff` en `develop`.
