# Proposal: Módulo Alertas

## Why
Los usuarios necesitan visualizar de inmediato en la aplicación qué insumos llegaron a su stock mínimo o cayeron por debajo de él, y que el aviso desaparezca automáticamente al reponer stock.

## What Changes
- Implementar el módulo backend `com.murken.erp.alertas` sobre `alertas_stock` de `V2__core_schema.sql`.
- Exponer `AlertaService` (`evaluarInsumo`, `listarActivas`, `contarActivas`) y conectar su invocación desde `insumos`.
- Exponer los endpoints de solo lectura `GET /api/alertas` y `GET /api/alertas/resumen`.
- Implementar `frontend/src/modules/alertas/` (`/alertas` + badge global en `App.vue`).

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `alertas` ya existe en `openspec/specs/alertas/spec.md`)*

### Modified Capabilities
- `alertas`: Implementar ciclo de vida automático de alertas, endpoints de consulta y badge global en Vue 3.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/alertas/` + integración con `InsumoService` y tests.
- **Frontend**: `frontend/src/modules/alertas/`, ruta `/alertas` y badge persistente en cabecera/navegación de `App.vue`.
- **Exclusiones confirmadas**: sin alertas por local, bodega ni lote.
