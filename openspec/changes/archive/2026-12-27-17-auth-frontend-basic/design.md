# Design

## Context

El backend (`backend/src/main/java/com/murken/erp/shared/SecurityConfig.java`) ya exige autenticación HTTP Basic stateless en todo `/api/**`, dejando públicos `/api/health`, `/actuator/health`, `/error` y `OPTIONS`. El frontend aún carece de gestión de sesión, inyección del encabezado `Authorization` y reacción ante `401`. Ver `proposal.md` para la motivación y alcance.

Restricciones clave:
- No se modifica `backend/` ni la base de datos.
- No se agrega un módulo 12 ni rutas nuevas/ocultas en `frontend/src/router/index.ts`.
- Todas las llamadas HTTP siguen pasando exclusivamente por `frontend/src/api/client.ts` (regla de `frontend/AGENTS.md`).
- Sin `any`, sin `@ts-ignore`, sin `v-html`, sin `localStorage` persistente y sin logs de contraseñas.

## Goals / Non-Goals

**Goals:**
- Gestionar la sesión HTTP Basic en `src/stores/auth.ts` usando `sessionStorage` y codificación Base64 compatible con UTF-8.
- Desacoplar `src/api/client.ts` de Pinia mediante handlers configurables para adjuntar `Authorization: Basic <token>` y reaccionar a `401 Unauthorized`.
- Bloquear el shell operativo y la carga de alertas en `App.vue` con `src/components/auth/LoginGate.vue` hasta que exista sesión válida.
- Mostrar el usuario activo y botón discreto «Cerrar sesión» en `AppTopbar.vue`.
- Cubrir los flujos críticos con pruebas Vitest aisladas y sin warnings.

**Non-Goals:**
- Añadir OAuth2, JWT, refresh tokens, roles múltiples o gestión de usuarios en backend.
- Persistir credenciales entre cierres del navegador (`localStorage`).
- Agregar rutas `/login` o `/logout` en Vue Router.

## Decisions

### 1. Desacoplamiento `client.ts` ↔ `auth.ts` mediante hooks
- `src/api/client.ts` expone `configureAuthHandlers` (o `setAuthTokenProvider` + `setUnauthorizedHandler` + `resetAuthHandlers`) para que no importe Pinia ni genere dependencias circulares.
- `src/main.ts` registra los handlers conectados a `useAuthStore()` inmediatamente después de `app.use(pinia)`.
- Se añade la opción `skipUnauthorizedHandler?: boolean` a `ApiRequestOptions` para que `auth.login()` valide credenciales contra `GET /api/alertas/resumen` sin disparar recursivamente `handleUnauthorized()` si las credenciales enviadas son inválidas.
- **Alternativa descartada**: importar `useAuthStore()` directamente dentro de `client.ts`, porque acopla el cliente HTTP a Pinia y complica pruebas unitarias de `client.spec.ts`.

### 2. Codificación Base64 UTF-8 segura en `src/stores/auth.ts`
- Se implementa un helper `encodeBasicToken(username: string, password: string): string` usando `new TextEncoder().encode(`${username}:${password}`)` y convirtiendo cada byte a cadena binaria antes de `btoa(...)`.
- Evita el `InvalidCharacterError` de `btoa` cuando el usuario o la contraseña contienen `ñ`, tildes u otros caracteres UTF-8.
- El token y el usuario se guardan en `sessionStorage` bajo claves con prefijo `murken.auth.*`, con lectura/escritura protegida por `try/catch` para entornos sin almacenamiento disponible.

### 3. Validación de credenciales contra `GET /api/alertas/resumen`
- `/api/health` es público y no sirve para validar credenciales.
- `login(username, password)` valida enviando `GET /api/alertas/resumen` con `headers: { Authorization: \`Basic ${token}\` }` y `skipUnauthorizedHandler: true`.
- Solo si la respuesta es `2xx` se guarda el token en `sessionStorage`, se asigna `username`, se activa `isAuthenticated = true` y se limpia `authError`.
- Si falla con `401`, se mantiene `isAuthenticated = false`, no se guarda el token y se muestra `"Sesión no autorizada o credenciales inválidas."` (u otro mensaje seguro de error de red si falla la conexión).

### 4. Gate a nivel shell en `App.vue` sin nuevas rutas
- En `App.vue`, `v-if="!authStore.isAuthenticated"` renderiza `<LoginGate />`; `v-else` renderiza el shell completo (`AppTopbar`, `AppSidebar`, `RouterView`, `ToastContainer`).
- Se reemplaza el `onMounted(() => void alertasStore.refrescarResumen())` por un `watch(() => authStore.isAuthenticated, (authenticated) => { if (authenticated) void alertasStore.refrescarResumen() }, { immediate: true })` para evitar cualquier llamada `/api/alertas/resumen` antes de autenticarse y dispararla automáticamente al iniciar sesión o al recargar la pestaña con sesión existente.
- `LoginGate.vue` usa `<label for>` + `id`, `autocomplete="username"` / `autocomplete="current-password"`, foco inicial en el input de usuario en `onMounted`, guard `if (authStore.submitting) return` y contenedor de error con `role="alert"`.

### 5. Override case-insensitive de `Authorization` en `client.ts`
- Al combinar headers en `apiRequest`, se comprueba de forma insensible a mayúsculas/minúsculas si `normalizeHeaders(initHeaders)` ya incluye `authorization`.
- Si el llamador pasó su propio `Authorization`, se respeta; en caso contrario, si el proveedor devuelve un token no vacío, se adjunta `Authorization: Basic ${token}`.

### 6. Cierre de sesión en `AppTopbar.vue`
- `AppTopbar.vue` consume `useAuthStore()` y, cuando `authStore.isAuthenticated` es `true`, muestra de forma compacta el nombre de usuario activo y un botón discreto **«Cerrar sesión»** (icono `LogOut` de `lucide-vue-next`) que invoca `authStore.logout()`.
- `logout()` borra el token y usuario de `sessionStorage` y limpia `username`, `isAuthenticated` y `authError`.

## Risks / Trade-offs

- **Riesgo: Recarga de pestaña pierde credenciales si se cierra el navegador** → Es intencional por seguridad al usar `sessionStorage` en lugar de `localStorage` con HTTP Basic.
- **Riesgo: `handleUnauthorized()` se dispara varias veces por peticiones concurrentes con `401`** → `handleUnauthorized()` es idempotente: limpia `sessionStorage`, marca `isAuthenticated = false` y establece `authError = 'Sesión no autorizada o credenciales inválidas.'`.
- **Riesgo: Tests existentes que montan `AppTopbar.vue` sin configurar sesión** → El bloque de usuario/botón «Cerrar sesión» se condiciona a `authStore.isAuthenticated`, manteniendo compatibilidad con tests existentes y requiriendo Pinia en el setup habitual de Vitest.
