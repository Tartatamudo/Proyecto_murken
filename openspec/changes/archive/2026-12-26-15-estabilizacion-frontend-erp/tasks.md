# Tasks — `15-estabilizacion-frontend-erp`

## 1. Hardening de `src/api/client.ts` y capa API
- [x] 1.1 Corregir orden `...init` antes de `headers`, manejo de `204`/cuerpo vacío/JSON inválido, `AbortController`/timeout y normalización de errores de red en `src/api/client.ts`.
- [x] 1.2 Tipar `ProblemDetail` (genérico / `faltantes`) y eliminar el cast en `produccion/store.ts`.
- [x] 1.3 Añadir guards `Number.isFinite` en `kardex/api.ts`, `URLSearchParams` en `alertas/api.ts` y soporte `signal?: AbortSignal` en `stock/api.ts` y `kardex/api.ts`.
- [x] 1.4 Agregar tests unitarios para `src/api/client.ts` y `modules/*/api.ts`.

## 2. Bugs de estado, fechas y UX
- [x] 2.1 Crear `src/utils/dateChile.ts` y reemplazar `.slice(0, 10)` en `compras/store.ts` (`matchesCurrentFilter`).
- [x] 2.2 Sincronizar filtros desde `store.filters` al remontar en `StockView`, `KardexView`, `ComprasView`, `VentasView`, `ProduccionView` y `BarrilesView`.
- [x] 2.3 Cancelar/descartar respuestas HTTP *out-of-order* con `AbortController` en `stock/store.ts` y `kardex/store.ts`.
- [x] 2.4 Agregar guard `if (store.saving) return` al inicio de todos los handlers de submit en `InsumosView`, `CervezasView`, `ComprasView`, `VentasView`, `RecetasView` y `BarrilesView`.
- [x] 2.5 Unificar contrato `Produccion` dejando únicamente `stockCervezaResultante`.
- [x] 2.6 Añadir `sincronizarDesdeDashboard` en `alertas/store.ts`, usarlo desde `dashboard/store.ts` y evitar contaminar `alertasStore.error` en `refrescarResumen()`.
- [x] 2.7 Invocar `useAlertasStore().refrescarResumen()` tras `toggleEstado()` en `insumos/store.ts`.
- [x] 2.8 Agregar `watch` sobre `route.query.recetaId` en `ProduccionView.vue` y limpiar `error.value = null` en `previsualizar`/`fetchHistorial`.
- [x] 2.9 Resolver cálculo bidireccional `costoTotal`/`precioTotal` antes de `cantidad` en `ComprasView`/`VentasView` y añadir toasts consistentes en `InsumosView`, `CervezasView` y `RecetasView`.

## 3. Limpieza, routing y desduplicación
- [x] 3.1 Eliminar `HomeView.vue`, `HomeView.spec.ts`, `stores/system.ts`, `api/health.ts` y helpers `get*` sin uso.
- [x] 3.2 Migrar las 11 rutas de `src/router/index.ts` a lazy loading y agregar ruta catch-all `404` (`NotFoundView.vue`).
- [x] 3.3 Corregir warnings de Vue Router en `AlertasView.spec.ts`.
- [x] 3.4 Extraer `src/utils/errors.ts`, `src/utils/numbers.ts` (`round2`, `getLitrosEquivalentes`), `src/constants/barriles.ts` (`CAPACIDADES_BARRIL`), `ErrorBanner.vue` y `ConfirmAnulacionModal.vue`.

## 4. Accesibilidad (A11y) y responsive
- [x] 4.1 Implementar cierre con `Escape`, clic en backdrop y manejo de foco en los 6 modales.
- [x] 4.2 Añadir `role="alert"` uniforme en banners de error, `aria-invalid`/`aria-describedby` en inputs con error y `scope="col"` en `<th>`.
- [x] 4.3 Corregir `:aria-expanded` en `AppTopbar.vue` (móvil vs escritorio) y ancho máximo de `ToastContainer.vue` en `<400px`.

## 5. Verificación y cierre OpenSpec
- [x] 5.1 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` (0 errores, 0 warnings de Vue Router).
- [x] 5.2 Sincronizar (`openspec-sync-specs`) y archivar (`openspec-archive-change`) el cambio `15-estabilizacion-frontend-erp`.
