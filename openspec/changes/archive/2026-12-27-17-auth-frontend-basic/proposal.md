# Proposal

## Why

El backend en `backend/src/main/java/com/murken/erp/shared/SecurityConfig.java` protege todo `/api/**` mediante autenticación **HTTP Basic stateless** (`murken.security.username` / `murken.security.password` alimentados por `APP_AUTH_USER` / `APP_AUTH_PASSWORD`), dejando públicos únicamente `/api/health`, `/actuator/health`, `/error` y solicitudes `OPTIONS`. Actualmente `frontend/src/api/client.ts` no adjunta el encabezado `Authorization: Basic ...` ni reacciona ante respuestas `401 Unauthorized`, por lo que al levantar backend y frontend juntos todas las llamadas operativas `/api/**` fallan con `401`.

## What Changes

- **Gestión de sesión HTTP Basic en frontend (`src/stores/auth.ts`)**: store Pinia que mantiene `username`, `isAuthenticated`, `authError` y token Basic temporal únicamente en `sessionStorage` (sin credenciales hardcodeadas, sin `localStorage` persistente ni logs de contraseñas), con codificación Base64 compatible con UTF-8 (`TextEncoder`). Expone `login(username, password)` (validando contra `GET /api/alertas/resumen`), `logout()` y `handleUnauthorized()`.
- **Integración HTTP Basic y manejo de `401` en `src/api/client.ts`**: adjunta automáticamente `Authorization: Basic <token>` cuando existe sesión activa (respetando un encabezado `Authorization` explícito pasado por el llamador en `init.headers`) y notifica al handler `onUnauthorized` ante `401 Unauthorized`, lanzando un `ApiError` legible en español (`"Sesión no autorizada o credenciales inválidas."`).
- **Conexión desacoplada en `src/main.ts`**: registra los handlers de autenticación del store en `client.ts` tras inicializar Pinia, evitando acoplamiento circular y manteniendo los tests unitarios aislados.
- **Gate de acceso a nivel shell (`src/components/auth/LoginGate.vue` + `src/App.vue`)**: muestra una pantalla/overlay de inicio de sesión accesible cuando `!authStore.isAuthenticated`, sin añadir un módulo 12 ni rutas nuevas/ocultas en `src/router/index.ts`. Evita disparar `alertasStore.refrescarResumen()` antes de autenticarse y lo dispara automáticamente tras iniciar sesión.
- **Cierre de sesión en barra superior (`src/components/AppTopbar.vue`)**: muestra el usuario activo y un botón discreto **«Cerrar sesión»** que limpia la sesión y las credenciales temporales en `sessionStorage`.
- **Cobertura de pruebas Vitest**: nuevo `src/stores/__tests__/auth.spec.ts`, ampliación de `src/api/__tests__/client.spec.ts` y nuevo `src/components/auth/__tests__/LoginGate.spec.ts`.

### Alcance y exclusiones

Este cambio es transversal al shell/cliente HTTP de los **11 módulos permitidos** (documentado bajo la capacidad existente `dashboard`, siguiendo la misma convención que los cambios archivados 14 y 15). **NO** agrega un módulo 12, **NO** agrega rutas nuevas ni ocultas en `frontend/src/router/index.ts`, **NO** modifica lógica de negocio en `backend/` y **NO** introduce ningún elemento excluido (locales/sucursales, bodegas múltiples, lotes, botellas/latas, barriles vacíos/serializados/préstamos ni órdenes de producción).

## Capabilities

### New Capabilities

<!-- Ninguna: se mantiene el catálogo cerrado de capacidades de los 11 módulos permitidos. -->

### Modified Capabilities

- `dashboard`: añade requisitos de gestión de sesión HTTP Basic en frontend con codificación UTF-8, gate de acceso a nivel shell y cierre de sesión en barra superior, y amplía el requisito `Cliente HTTP endurecido, lazy routes y ruta 404` con inyección/override de `Authorization: Basic` y manejo de `401 Unauthorized`.

## Impact

- **Frontend (código)**: `frontend/src/stores/auth.ts` (nuevo), `frontend/src/api/client.ts`, `frontend/src/main.ts`, `frontend/src/components/auth/LoginGate.vue` (nuevo), `frontend/src/App.vue`, `frontend/src/components/AppTopbar.vue`.
- **Frontend (tests)**: `frontend/src/stores/__tests__/auth.spec.ts` (nuevo), `frontend/src/api/__tests__/client.spec.ts`, `frontend/src/components/auth/__tests__/LoginGate.spec.ts` (nuevo).
- **Backend / BD / Router**: sin cambios (`backend/` y `frontend/src/router/index.ts` permanecen intactos).
- **Dependencias**: sin nuevas dependencias externas.
