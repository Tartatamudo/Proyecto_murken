# Proposal: Módulo Kardex / Movimientos

## Why
Todas las operaciones que alteran inventario (compras, ventas, producción, embarrilados y sus anulaciones) necesitan un registro auditable único de entradas, salidas y saldo resultante.

## What Changes
- Implementar el módulo backend `com.murken.erp.kardex` sobre la tabla `kardex_movimientos` de `V2__core_schema.sql`.
- Exponer `KardexService` con métodos de registro interno para insumos, cervezas a granel y barriles llenos, más consulta de recientes para `dashboard`.
- Exponer el endpoint de solo lectura paginado `GET /api/kardex`.
- Implementar la vista frontend en `frontend/src/modules/kardex/` bajo `/kardex`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `kardex` ya existe en `openspec/specs/kardex/spec.md`)*

### Modified Capabilities
- `kardex`: Implementar persistencia inmutable, `KardexService`, endpoint paginado `GET /api/kardex` y vista filtrable en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/kardex/` y tests en `backend/src/test/java/com/murken/erp/kardex/`.
- **Frontend**: `frontend/src/modules/kardex/`, ruta `/kardex` y enlace en navegación.
- **Exclusiones confirmadas**: sin movimientos por bodega, sucursal, lote ni botellas.
