# Proposal: Módulo Insumos

## Why
El sistema necesita administrar las materias primas e insumos cerveceros con su unidad de medida y stock mínimo para habilitar posteriormente compras, recetas, producción y alertas automáticas.

## What Changes
- Implementar el módulo backend `com.murken.erp.insumos` sobre la tabla `insumos` ya definida en `V2__core_schema.sql`.
- Exponer la API REST `/api/insumos` (listado con filtros, detalle, creación, edición y cambio de estado activo/inactivo).
- Exponer `InsumoService` como API pública interna (`aumentarStock`, `descontarStock` con bloqueo `FOR UPDATE` y consultas) respetando el aislamiento modular.
- Implementar el módulo frontend `frontend/src/modules/insumos/` con vista CRUD en la ruta `/insumos`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `insumos` ya existe en `openspec/specs/insumos/spec.md`)*

### Modified Capabilities
- `insumos`: Implementar completamente los endpoints REST, el servicio interno transaccional con bloqueo pesimista y la interfaz de gestión CRUD en Vue 3.

## Impact
- **Backend**: paquete `backend/src/main/java/com/murken/erp/insumos/` y tests en `backend/src/test/java/com/murken/erp/insumos/`.
- **Frontend**: carpeta `frontend/src/modules/insumos/`, ruta `/insumos` en `src/router/index.ts` y enlace en `App.vue`.
- **Exclusiones confirmadas**: no incluye locales, bodegas, lotes ni edición manual de `stock_actual`.
