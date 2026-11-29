# Design: Módulo Stock

## Context
Ver `proposal.md` y [openspec/specs/stock/spec.md](../../specs/stock/spec.md). Cumple `backend/src/main/java/com/murken/erp/stock/AGENTS.md` y `frontend/src/modules/stock/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Leer siempre la fuente real de verdad (`InsumoService`, `CervezaService`, `BarrilService`) evitando cualquier duplicación de saldos en BD.
- Usar `@Transactional(readOnly = true)` en `StockService`.
- Reutilizar la vista en `/stock` con filtros rápidos en cliente o query params del backend.

**Non-Goals:**
- Ajustes manuales de inventario (todo movimiento ocurre por Compras, Ventas, Producción o Embarrilado).

## Decisions
- **Módulo sin capa `domain`/`repository`**: `com.murken.erp.stock` contiene únicamente `service`, `dto` y `web`.

## Risks / Trade-offs
- **Consistencia de lectura**: al estar bajo `@Transactional(readOnly = true)`, la respuesta `GET /api/stock` refleja un instante consistente de los tres inventarios.
