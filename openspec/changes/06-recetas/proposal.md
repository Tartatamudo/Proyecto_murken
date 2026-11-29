# Proposal: Módulo Recetas

## Why
Para automatizar la producción con un solo clic en «Preparar», el sistema necesita definir cada receta con su cerveza objetivo, rendimiento en litros y cantidades exactas de insumos.

## What Changes
- Implementar el módulo backend `com.murken.erp.recetas` sobre `recetas` y `receta_insumos` de `V2__core_schema.sql`.
- Exponer `/api/recetas` (`GET`, `GET /{id}`, `POST`, `PUT`, `PATCH /{id}/estado`) y `RecetaService` para `produccion`.
- Implementar `frontend/src/modules/recetas/` con editor dinámico de ingredientes en `/recetas`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `recetas` ya existe en `openspec/specs/recetas/spec.md`)*

### Modified Capabilities
- `recetas`: Implementar gestión completa de recetas e ingredientes y exposición interna hacia Producción.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/recetas/` y tests.
- **Frontend**: `frontend/src/modules/recetas/`, ruta `/recetas` y enlace en navegación.
- **Exclusiones confirmadas**: sin versiones por lote ni órdenes de producción.
