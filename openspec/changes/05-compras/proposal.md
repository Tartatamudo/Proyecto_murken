# Proposal: Módulo Compras

## Why
El sistema necesita registrar los ingresos de materias primas con su costo unitario y total para alimentar el stock global de insumos, el Kardex y resolver alertas de reposición, permitiendo corregir errores mediante anulación controlada.

## What Changes
- Implementar el módulo backend `com.murken.erp.compras` sobre la tabla `compras` de `V2__core_schema.sql`.
- Exponer `/api/compras` (`GET`, `GET /{id}`, `POST`, `POST /{id}/anular`).
- Coordinar transaccionalmente `InsumoService`, `KardexService` y `AlertaService` sin acceder a sus repositorios.
- Implementar el módulo frontend `frontend/src/modules/compras/` con vista `/compras`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `compras` ya existe en `openspec/specs/compras/spec.md`)*

### Modified Capabilities
- `compras`: Implementar registro y anulación atómica de compras en backend y UI en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/compras/` y tests en `backend/src/test/java/com/murken/erp/compras/`.
- **Frontend**: `frontend/src/modules/compras/`, ruta `/compras`, enlace en navegación y refresco de `useAlertasStore`.
- **Exclusiones confirmadas**: sin bodegas, sucursales ni lotes.
