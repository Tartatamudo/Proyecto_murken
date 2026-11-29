# Design: Módulo Dashboard

## Context
Ver `proposal.md` y [openspec/specs/dashboard/spec.md](../../specs/dashboard/spec.md). Cumple `backend/src/main/java/com/murken/erp/dashboard/AGENTS.md` y `frontend/src/modules/dashboard/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Responder toda la vista inicial en una sola llamada HTTP `GET /api/dashboard` ejecutada bajo `@Transactional(readOnly = true)`.
- Reemplazar la vista temporal `HomeView.vue` en `/` una vez que los módulos base estén implementados, conservando el indicador de conexión con el backend en `App.vue` o en el pie del Dashboard.

**Non-Goals:**
- Reportes financieros complejos, gráficos históricos por sucursal/bodega o KPIs fuera de avisos, saldos y operaciones recientes.

## Decisions
- **Módulo sin capa `domain`/`repository`**: `com.murken.erp.dashboard` contiene únicamente `service`, `dto` y `web`, dependiendo exclusivamente de `AlertaService`, `StockService` y `KardexService`.

## Risks / Trade-offs
- **Cota de `limiteOperaciones`**: acotar en servidor a máximo `50` para evitar respuestas pesadas en la pantalla principal.
