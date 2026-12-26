# Proposal: Módulo Dashboard

## Why
El usuario necesita una pantalla principal operativa que muestre de un vistazo qué insumos requieren reposición, cuánto stock hay disponible y cuáles fueron las últimas operaciones realizadas.

## What Changes
- Implementar el módulo backend `com.murken.erp.dashboard` (solo lectura, sin tablas propias) consumiendo `AlertaService`, `StockService` y `KardexService`.
- Exponer `GET /api/dashboard`.
- Implementar `frontend/src/modules/dashboard/` y asignar la ruta raíz `/` a `DashboardView.vue` (reemplazando la vista temporal inicial, manteniendo visible el estado de salud del sistema en el layout o pie).

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `dashboard` ya existe en `openspec/specs/dashboard/spec.md`)*

### Modified Capabilities
- `dashboard`: Implementar endpoint consolidado `GET /api/dashboard` y vista principal en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/dashboard/` y tests.
- **Frontend**: `frontend/src/modules/dashboard/` y actualización de ruta `/` en `src/router/index.ts`.
- **Exclusiones confirmadas**: sin métricas por local, bodega, lote, botella ni órdenes de producción.
