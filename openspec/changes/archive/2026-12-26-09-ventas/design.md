# Design: Módulo Ventas

## Context
Ver `proposal.md` y [openspec/specs/ventas/spec.md](../../specs/ventas/spec.md). La tabla `ventas` ya existe en `V2__core_schema.sql` con `chk_ventas_tipo_campos` y `chk_ventas_estado_anulacion`. Cumple `backend/src/main/java/com/murken/erp/ventas/AGENTS.md` y `frontend/src/modules/ventas/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Despachar limpiamente las dos modalidades permitidas (`GRANEL` → `CervezaService`; `BARRIL` → `BarrilService`) dentro de `@Transactional`.
- Registrar en Kardex el ítem exacto vendido (`CERVEZA` en litros o `BARRIL` en unidades) y su movimiento inverso al anular.
- Respetar al 100 % la restricción SQL `chk_ventas_tipo_campos`.

**Non-Goals:**
- Ventas en botellas/latas, facturación tributaria, cuentas por cobrar o control de barriles vacíos devueltos.

## Decisions
- **Cálculo de litros en modalidad `BARRIL`**: el backend calcula autoritativamente `litros = capacidadBarrilLitros * cantidadBarriles` para garantizar consistencia frente al cliente.
- **Saldo en Kardex para `BARRIL`**: en ventas de barril se registra `item_tipo = BARRIL` con `cantidad = cantidadBarriles` y `saldo_resultante = cantidadLlenos` tras la operación.

## Risks / Trade-offs
- **Concurrencia entre embarrilado/venta/anulación**: todas las mutaciones de saldo usan bloqueo `FOR UPDATE` en `CervezaService` y `BarrilService`.
