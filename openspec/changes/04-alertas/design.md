# Design: Módulo Alertas

## Context
Ver `proposal.md` y [openspec/specs/alertas/spec.md](../../specs/alertas/spec.md). La tabla `alertas_stock` usa `activa_insumo_id BIGINT UNIQUE` + `CHECK` en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/alertas/AGENTS.md` y `frontend/src/modules/alertas/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Garantizar ciclo de vida 100 % automático (ningún endpoint permite crear o cerrar alertas manualmente).
- Evitar dependencia circular entre `insumos` y `alertas` al conectar `evaluarInsumo(insumoId)`.
- Exponer `useAlertasStore` en Pinia compartido para que `App.vue` muestre siempre el contador actualizado.

**Non-Goals:**
- Notificaciones por correo/push externas; las alertas viven dentro de la aplicación.

## Decisions
- **Prevención de dependencia circular**: `InsumoService` publica un evento Spring síncrono (`InsumoStockModificadoEvent`) escuchado por `@EventListener` dentro de la misma transacción en `alertas`, o bien `alertas` depende de un puerto de lectura en `insumos` sin que `insumos` importe `alertas` directamente. Usar `@TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)` o `@EventListener` síncrono dentro de la transacción mantiene el aislamiento limpio y rollback conjunto.

## Risks / Trade-offs
- **Insumo inactivo**: evaluar si los insumos desactivados mantienen alertas previas o se resuelven/filtran; respetar la regla base `stock_actual <= stock_minimo` y exponer claramente en UI el estado del insumo.
