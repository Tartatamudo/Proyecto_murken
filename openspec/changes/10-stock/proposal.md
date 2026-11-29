# Proposal: Módulo Stock

## Why
El usuario necesita consultar en un solo lugar el inventario global real de insumos, cervezas a granel (litros) y barriles llenos (`20/30/50 L`).

## What Changes
- Implementar el módulo backend de solo lectura `com.murken.erp.stock` agregando datos desde `InsumoService`, `CervezaService` y `BarrilService`.
- Exponer `/api/stock`, `/api/stock/insumos`, `/api/stock/cervezas`, `/api/stock/barriles` y `StockService` para `dashboard`.
- Implementar `frontend/src/modules/stock/` con vista `/stock`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `stock` ya existe en `openspec/specs/stock/spec.md`)*

### Modified Capabilities
- `stock`: Implementar endpoints de consulta global unificada y vista `/stock` en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/stock/` (sin tablas ni repositorios propios) y tests.
- **Frontend**: `frontend/src/modules/stock/`, ruta `/stock` y enlace en navegación.
- **Exclusiones confirmadas**: sin filtros ni saldos por local, bodega o lote.
