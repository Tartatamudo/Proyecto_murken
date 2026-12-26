# Proposal

## Why

La revisión del frontend de **Murken ERP** identificó bugs en el cliente HTTP (`headers` sobrescritos por `...init`, falta de manejo seguro de `204`/errores de red/`AbortController`), desincronización de filtros y fechas UTC vs hora local Chile (`America/Santiago`), mutaciones cruzadas entre stores Pinia, código muerto, rutas sin lazy loading ni `404`, duplicación de utilidades/modales y brechas de accesibilidad (A11y) y responsive.

Se confirma explícitamente que este cambio opera exclusivamente dentro de los **11 módulos permitidos** (`insumos`, `cervezas`, `compras`, `ventas`, `recetas`, `produccion`, `barriles`, `stock`, `kardex`, `alertas`, `dashboard`) y **no introduce** locales/sucursales, bodegas, lotes, botellas/latas, barriles vacíos/préstamos/devoluciones ni órdenes de producción.

## What Changes

1. **Hardening de `src/api/client.ts` y capa API**:
   - Corregir orden `...init` ANTES de `headers` para preservar `Accept` y `Content-Type`.
   - Manejar respuestas `204 No Content`, cuerpo vacío o JSON inválido sin lanzar `SyntaxError` crudo.
   - Soportar `AbortController`/timeout configurable y cancelación/descarte de respuestas *out-of-order* en filtros rápidos.
   - Normalizar errores de red (`TypeError: Failed to fetch`) a un `ApiError` legible en español.
   - Tipar `faltantes` (o genérico `ProblemDetail<TExtra>`) eliminando el cast en `produccion/store.ts`.
   - Unificar guards `Number.isFinite` en `kardex/api.ts` y uso de `URLSearchParams` en `alertas/api.ts`.
   - Agregar tests unitarios para `src/api/client.ts` y `modules/*/api.ts`.
2. **Bugs de estado, fechas y UX**:
   - Sincronizar filtros al remontar vista en `StockView`, `KardexView`, `ComprasView`, `VentasView`, `ProduccionView` y `BarrilesView`.
   - Corregir comparación de fechas en `compras/store.ts` (`matchesCurrentFilter`) usando fecha local `America/Santiago` (nunca `.slice(0, 10)` sobre ISO UTC).
   - Agregar guard `if (store.saving) return` al inicio de todos los handlers de submit en `InsumosView`, `CervezasView`, `ComprasView`, `VentasView`, `RecetasView` y `BarrilesView`.
   - Unificar el contrato `Produccion` dejando una sola propiedad (`stockCervezaResultante`) en lugar de 3 alias opcionales.
   - En `dashboard/store.ts`, reemplazar la mutación directa de `alertasStore.totalActivas` y `alertasStore.alertas` por una acción explícita (`sincronizarDesdeDashboard`) en `alertas/store.ts`; evitar que un fallo en `refrescarResumen()` contamine `alertasStore.error`.
   - En `insumos/store.ts`, invocar `useAlertasStore().refrescarResumen()` tras `toggleEstado()`.
   - En `ProduccionView.vue`, agregar `watch` sobre `route.query.recetaId` y limpiar `error.value = null` al iniciar `previsualizar` / `fetchHistorial`.
   - Resolver el cálculo bidireccional en `ComprasView`/`VentasView` cuando se ingresa `costoTotal`/`precioTotal` antes que `cantidad`, y añadir toasts consistentes en `InsumosView`, `CervezasView` y `RecetasView`.
3. **Limpieza, routing y desduplicación**:
   - Eliminar código muerto: `src/views/HomeView.vue`, `src/views/__tests__/HomeView.spec.ts`, `src/stores/system.ts`, `src/api/health.ts` y helpers `get*` sin uso.
   - En `src/router/index.ts`, añadir ruta catch-all `404` (`NotFoundView.vue`) y migrar las 11 vistas a importación dinámica (lazy loading).
   - Arreglar warnings de Vue Router en `AlertasView.spec.ts`.
   - Extraer helpers/componentes compartidos: `extractErrorMessage`/`applyError` (11 stores), `CAPACIDADES_BARRIL` (4 archivos), modal de anulación reutilizable (3 vistas), `round2`, `getLitrosEquivalentes` y banner de error (`role="alert"`).
4. **Accesibilidad (A11y) y responsive**:
   - Agregar cierre con tecla `Escape`, clic en backdrop y manejo básico de foco en los 6 modales.
   - Añadir `role="alert"` uniforme en banners de error, `aria-invalid`/`aria-describedby` en inputs con error y `scope="col"` en `<th>`.
   - Corregir `:aria-expanded` en `AppTopbar.vue` (en móvil no debe quedar siempre en `true`) y ancho máximo de `ToastContainer.vue` en `<400px`.

## Capabilities

### New Capabilities
<!-- Ninguna: este cambio estabiliza exclusivamente los 11 módulos existentes. -->

### Modified Capabilities
- `dashboard`: hardening de `src/api/client.ts`, lazy routes + catch-all `404`, acción explícita de sincronización hacia `alertas` y A11y global (`AppTopbar`, `ToastContainer`, modales).
- `alertas`: acción `sincronizarDesdeDashboard`, `refrescarResumen` sin contaminar `alertasStore.error` y `URLSearchParams` en `alertas/api.ts`.
- `insumos`: `refrescarResumen()` tras `toggleEstado()`, guard `if (store.saving) return`, toasts consistentes y A11y de modal/formulario.
- `cervezas`: guard `if (store.saving) return`, toasts consistentes y A11y de modal/formulario.
- `recetas`: guard `if (store.saving) return`, toasts consistentes y A11y de modal/formulario.
- `compras`: sincronización de filtros al remontar, fecha local `America/Santiago` en `matchesCurrentFilter`, guard `saving`, cálculo bidireccional `costoTotal`/`cantidad` y modal de anulación accesible.
- `ventas`: sincronización de filtros al remontar, guard `saving`, cálculo bidireccional `precioTotal`/`cantidad` y modal de anulación accesible.
- `barriles`: sincronización de filtros al remontar, guard `saving` y modal de anulación accesible.
- `produccion`: propiedad única `stockCervezaResultante`, `ProblemDetail` tipado con `faltantes`, `watch` en `route.query.recetaId`, limpieza de `error` en `previsualizar`/`fetchHistorial` y sincronización de filtros al remontar.
- `stock`: sincronización de filtros al remontar y descarte de respuestas *out-of-order* con `AbortController`.
- `kardex`: sincronización de filtros al remontar, guards `Number.isFinite` en `kardex/api.ts` y cancelación *out-of-order*.

## Impact

- **Frontend**: `src/api/client.ts`, `src/router/index.ts`, `src/components/*`, `src/utils/*`, `src/constants/*`, `src/views/NotFoundView.vue`, y los 11 módulos en `src/modules/*`.
- **Tests**: nuevos tests de `client.ts` y `modules/*/api.ts`, limpieza de warnings en `AlertasView.spec.ts` y ajustes en tests de stores/vistas.
- **Backend**: sin modificaciones en esta etapa.
