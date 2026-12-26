# Proposal: Módulo Ventas

## Why
El sistema necesita registrar salidas comerciales de cerveza tanto a granel (litros) como en barriles llenos (`20/30/50 L`) manteniendo precios unitarios y totales, trazabilidad en Kardex y reversión controlada mediante anulación.

## What Changes
- Implementar el módulo backend `com.murken.erp.ventas` sobre la tabla `ventas` de `V2__core_schema.sql`.
- Exponer `/api/ventas` (`GET`, `GET /{id}`, `POST`, `POST /{id}/anular`).
- Coordinar transaccionalmente `CervezaService` (`GRANEL`), `BarrilService` (`BARRIL`) y `KardexService`.
- Implementar `frontend/src/modules/ventas/` con vista `/ventas` para ambas modalidades y anulación.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `ventas` ya existe en `openspec/specs/ventas/spec.md`)*

### Modified Capabilities
- `ventas`: Implementar registro y anulación de ventas `GRANEL` y `BARRIL` en backend y UI en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/ventas/` y tests.
- **Frontend**: `frontend/src/modules/ventas/`, ruta `/ventas` y enlace en navegación.
- **Exclusiones confirmadas**: sin botellas, latas, locales, bodegas ni préstamos/devoluciones de envases vacíos.
