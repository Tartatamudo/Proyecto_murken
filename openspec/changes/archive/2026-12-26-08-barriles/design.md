# Design: Módulo Barriles

## Context
Ver `proposal.md` y [openspec/specs/barriles/spec.md](../../specs/barriles/spec.md). Las tablas `barriles_stock` y `embarrilados` ya existen en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/barriles/AGENTS.md` y `frontend/src/modules/barriles/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Garantizar la transferencia atómica `cervezas.stock_litros` ↔ `barriles_stock.cantidad_llenos` usando `CervezaService` y bloqueo pesimista en `barriles_stock`.
- Generar exactamente dos movimientos en Kardex por operación (`SALIDA` + `ENTRADA`) con `origen_tipo` `EMBARRILADO` o `ANULACION_EMBARRILADO`.
- Exponer `BarrilService` para consumo transaccional desde `ventas`.

**Non-Goals:**
- Seguimiento unitario de envases vacíos, comodatos o limpieza.

## Decisions
- **Capacidades cerradas**: enum `CapacidadBarril` (`20`, `30`, `50` L) mapeado al entero `capacidad_litros` en BD para evitar capacidades arbitrarias.
- **Creación perezosa de `barriles_stock`**: si aún no existe la tupla `(cerveza_id, capacidad_litros)` al embarrilar, crearla en esa transacción; si otra petición concurrente intenta crearla a la vez, la restricción `UNIQUE` protege la unicidad.

## Risks / Trade-offs
- **Anulación tras venta**: validada con bloqueo `FOR UPDATE` sobre `barriles_stock` para responder `409 Conflict` si los barriles ya fueron vendidos.
