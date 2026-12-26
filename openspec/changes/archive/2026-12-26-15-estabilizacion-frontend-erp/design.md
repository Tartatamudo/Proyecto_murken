# Design — `15-estabilizacion-frontend-erp`

## 1. Hardening de `src/api/client.ts` y capa API

- `ProblemDetail<TExtra extends Record<string, unknown> = Record<string, unknown>>`:
  - Campos base: `title?`, `status?`, `detail?`, `errors?`, `faltantes?: FaltanteProblemItem[]` (o tipo genérico parametrizable desde `produccion/store.ts`, evitando `as { faltantes?: ... }`).
- `ApiRequestOptions extends RequestInit`: añadir `timeoutMs?: number`.
- Orden correcto en `fetch`:
  ```ts
  const { headers: initHeaders, signal: externalSignal, timeoutMs, ...restInit } = init ?? {}
  // ... combiner AbortController para timeout + externalSignal
  fetch(`/api${normalizedPath}`, {
    ...restInit,
    signal: controller.signal,
    headers: {
      Accept: 'application/json',
      ...(restInit.body ? { 'Content-Type': 'application/json' } : {}),
      ...initHeaders,
    },
  })
  ```
- Respuestas:
  - Si `response.status === 204` o `response.status === 205`, devolver `undefined as T`.
  - Leer `const text = await response.text()`. Si `!text.trim()`, no invocar `JSON.parse`. Si `isJson`, parsear en `try/catch` (si falla, no lanzar `SyntaxError` crudo; en `!response.ok` construir `ApiError` con `status`, en `ok` devolver `undefined as T`).
- Errores de red:
  - Si `error` es `DOMException` con `name === 'AbortError'`, re-lanzarlo (o si fue por timeout propio, lanzar `ApiError` legible `"La solicitud tardó demasiado. Intenta nuevamente."` con status `0`).
  - Si `error` es `TypeError` (fallo de red / `Failed to fetch`), lanzar `ApiError('No fue posible conectar con el servidor. Verifica tu conexión.', 0)`.
- `kardex/api.ts`: validar `insumoId`, `cervezaId`, `capacidadBarrilLitros` con `Number.isFinite(...)` y aceptar `signal?: AbortSignal`.
- `alertas/api.ts`: usar `URLSearchParams` en `listAlertas`.
- `stock/api.ts`: aceptar `signal?: AbortSignal`.

## 2. Estado, fechas `America/Santiago` y UX

- `src/utils/dateChile.ts`:
  - `toLocalDateKey(isoOrDate: string | Date): string` usando `new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Santiago', year: 'numeric', month: '2-digit', day: '2-digit' }).format(date)`.
  - Reemplazar `compra.fecha.slice(0, 10)` en `compras/store.ts` por `toLocalDateKey(compra.fecha)`.
- Sincronización de filtros al remontar vista: en `StockView`, `KardexView`, `ComprasView`, `VentasView`, `ProduccionView` y `BarrilesView`, inicializar los `ref` locales a partir de `store.filters`.
- `if (store.saving) return` al inicio de handlers de submit en `InsumosView`, `CervezasView`, `ComprasView`, `VentasView`, `RecetasView` y `BarrilesView`.
- `produccion/types.ts`: conservar únicamente `stockCervezaResultante?: number` en `Produccion` (eliminar `stockResultanteCerveza` y `stockResultante`).
- `alertas/store.ts`:
  - Exponer `sincronizarDesdeDashboard(total: number, activas: AlertaStock[])`.
  - En `refrescarResumen()`, no sobrescribir `error.value` ante fallos de red en segundo plano.
- `dashboard/store.ts`: llamar `useAlertasStore().sincronizarDesdeDashboard(data.totalAlertasActivas, data.alertasActivas)`.
- `insumos/store.ts`: tras `toggleEstado()`, llamar `void useAlertasStore().refrescarResumen()`.
- `produccion/store.ts`: limpiar `error.value = null` al iniciar `previsualizar()` y `fetchHistorial()`.
- `ProduccionView.vue`: `watch(() => route.query.recetaId, ...)`.
- `ComprasView.vue` y `VentasView.vue`: cálculo bidireccional completo cuando se ingresa `costoTotal`/`precioTotal` antes de `cantidad` (mantener bandera de último campo editado o recalcular `costoUnitario`/`precioUnitario` al completarse `cantidad`).
- Toasts consistentes en `InsumosView`, `CervezasView` y `RecetasView` usando `useToastStore`.

## 3. Limpieza, routing y desduplicación

- Eliminar archivos muertos:
  - `src/views/HomeView.vue`
  - `src/views/__tests__/HomeView.spec.ts`
  - `src/stores/system.ts`
  - `src/api/health.ts`
  - Helpers `get*` sin uso comprobado en `modules/*/api.ts`.
- `src/router/index.ts`:
  - Lazy loading `() => import(...)` para las 11 vistas.
  - Ruta catch-all `{ path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue'), meta: { title: 'Página no encontrada', group: 'Resumen' } }`.
- `AlertasView.spec.ts`: corregir warnings de Vue Router en el setup del router de test.
- Extracciones compartidas:
  - `src/utils/errors.ts`: `extractErrorMessage` y `applyStoreError` reutilizados por los 11 stores.
  - `src/constants/barriles.ts`: `CAPACIDADES_BARRIL = [20, 30, 50] as const`.
  - `src/utils/numbers.ts`: `round2` y `getLitrosEquivalentes`.
  - `src/components/ErrorBanner.vue`: banner con `role="alert"`.
  - `src/components/ConfirmAnulacionModal.vue`: modal reutilizable de anulación para `ComprasView`, `VentasView` y `BarrilesView`.

## 4. Accesibilidad (A11y) y responsive

- Composable/lógica de modal (`Escape`, clic en backdrop, enfoque inicial al abrir y restauración de foco al cerrar) aplicado a los 6 modales (`InsumosView`, `CervezasView`, `RecetasView`, y `ConfirmAnulacionModal` usado en `ComprasView`, `VentasView` y `BarrilesView`).
- `role="alert"` uniforme en `ErrorBanner.vue` y banners de error.
- `aria-invalid` y `aria-describedby` en inputs con error de validación.
- `scope="col"` en `<th>` de las tablas de datos.
- `AppTopbar.vue`: trackear `isMobile` (`matchMedia` / `window.innerWidth < 1024`) o separar `:aria-expanded` correctamente para que en móvil sea `mobileMenuOpen` y en escritorio `!sidebarCollapsed`.
- `ToastContainer.vue`: cambiar `w-full max-w-sm` con `right-4` por `left-4 right-4 sm:left-auto sm:w-full sm:max-w-sm` para pantallas `<400px`.
