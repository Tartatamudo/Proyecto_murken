# Design: Módulo Compras

## Context
Ver `proposal.md` y [openspec/specs/compras/spec.md](../../specs/compras/spec.md). La tabla `compras` ya existe en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/compras/AGENTS.md` y `frontend/src/modules/compras/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Orquestar en `CompraService` (`@Transactional`): `InsumoService` → guardar `Compra` → `KardexService` → `AlertaService`.
- Guardar `costo_unitario` (`NUMERIC(12,2)`) y `costo_total` (`NUMERIC(12,2)`) en cada compra.
- Garantizar idempotencia de rechazo al intentar anular una compra ya `ANULADA` (`409 Conflict`).

**Non-Goals:**
- Gestión de proveedores, facturas electrónicas, cuentas por pagar ni órdenes de compra.

## Decisions
- **Validación de costos**: aceptar ambos montos (`costoUnitario` y `costoTotal`) >= 0; en el frontend autocompletar `costoTotal = cantidad * costoUnitario` (o viceversa) permitiendo ajuste fino por redondeo.
- **Orden transaccional**: al anular, primero bloquear el insumo (`InsumoService.descontarStock` con `FOR UPDATE`), validar que la compra esté `ACTIVA` y tenga stock suficiente, luego actualizar estado a `ANULADA` y registrar `ANULACION_COMPRA` en Kardex.

## Risks / Trade-offs
- **Anulación tras consumo parcial**: si parte del insumo comprado ya se usó en Producción, la anulación se bloquea con `409` para proteger el invariante de stock `>= 0`.
