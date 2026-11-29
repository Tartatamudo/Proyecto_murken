# Proposal: Módulo Barriles

## Why
El sistema necesita controlar el stock global de barriles llenos en presentaciones de `20 L`, `30 L` y `50 L`, convirtiendo cerveza a granel en barriles llenos de manera atómica y reversible ante errores de carga.

## What Changes
- Implementar el módulo backend `com.murken.erp.barriles` sobre `barriles_stock` y `embarrilados` de `V2__core_schema.sql`.
- Exponer `/api/barriles` (`GET /stock`, `GET /embarrilados`, `POST /embarrilar`, `POST /embarrilados/{id}/anular`).
- Exponer `BarrilService` (`descontarBarrilesLlenos`, `devolverBarrilesLlenos`, lectura de stock) para `ventas` y `stock`.
- Implementar `frontend/src/modules/barriles/` con vista `/barriles`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `barriles` ya existe en `openspec/specs/barriles/spec.md`)*

### Modified Capabilities
- `barriles`: Implementar stock de barriles llenos, embarrilado atómico con anulación y UI en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/barriles/` y tests.
- **Frontend**: `frontend/src/modules/barriles/`, ruta `/barriles` y enlace en navegación.
- **Exclusiones confirmadas**: sin barriles vacíos, códigos individuales, préstamos a clientes, devoluciones ni botellas/latas.
