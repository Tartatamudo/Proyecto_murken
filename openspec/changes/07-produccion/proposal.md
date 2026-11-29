# Proposal: Módulo Producción

## Why
Es el núcleo operativo del ERP: permitir fabricar cerveza a granel con un clic en «Preparar» desde la receta, garantizando que jamás se muevan saldos parciales cuando falta algún insumo y mostrando exactamente cuánto falta.

## What Changes
- Implementar el módulo backend `com.murken.erp.produccion` sobre `producciones` y `produccion_insumos` de `V2__core_schema.sql`.
- Exponer `/api/producciones` (`GET`, `GET /{id}`, `GET /previsualizar/{recetaId}`, `POST /preparar`).
- Coordinar atómicamente `RecetaService`, `InsumoService` (bloqueo ordenado), `CervezaService`, `KardexService` y `AlertaService`.
- Implementar `frontend/src/modules/produccion/` con botón «Preparar» y tabla de faltantes en `/produccion`.

## Capabilities

### New Capabilities
- *(Ninguna — la capacidad `produccion` ya existe en `openspec/specs/produccion/spec.md`)*

### Modified Capabilities
- `produccion`: Implementar preparación atómica, previsualización de disponibilidad y UI de faltantes.

## Impact
- **Backend**: `backend/src/main/java/com/murken/erp/produccion/` y tests exhaustivos de atomicidad y concurrencia.
- **Frontend**: `frontend/src/modules/produccion/`, ruta `/produccion`, enlace en navegación y refresco de `useAlertasStore`.
- **Exclusiones confirmadas**: sin órdenes de producción ni lotes.
