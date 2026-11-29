# Proposal: Módulo Cervezas

## Why
El sistema necesita un catálogo de cervezas a granel medidas en litros para soportar recetas, producción, embarrilado y ventas sin mezclar formatos excluidos como botellas o latas.

## What Changes
- Implementar el módulo backend `com.murken.erp.cervezas` sobre la tabla `cervezas` de `V2__core_schema.sql`.
- Exponer `/api/cervezas` (listado filtrable, detalle, alta, edición y cambio de estado activo/inactivo).
- Exponer `CervezaService` como API pública interna (`aumentarStockLitros`, `descontarStockLitros` con bloqueo `FOR UPDATE` y consultas).
- Implementar el módulo frontend `frontend/src/modules/cervezas/` con la vista `/cervezas`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `cervezas` ya existe en `openspec/specs/cervezas/spec.md`)*

### Modified Capabilities
- `cervezas`: Implementar endpoints REST, servicio interno con bloqueo pesimista y vista CRUD en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/cervezas/` y tests en `backend/src/test/java/com/murken/erp/cervezas/`.
- **Frontend**: `frontend/src/modules/cervezas/`, ruta `/cervezas` y enlace en navegación.
- **Exclusiones confirmadas**: sin botellas, latas, locales, bodegas ni lotes.
