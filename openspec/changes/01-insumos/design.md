# Design: Módulo Insumos

## Context
Ver `proposal.md` y [openspec/specs/insumos/spec.md](../../specs/insumos/spec.md). La tabla `insumos` ya existe en `V2__core_schema.sql`. El módulo debe cumplir `backend/src/main/java/com/murken/erp/insumos/AGENTS.md` y `frontend/src/modules/insumos/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Aislar entidad JPA `Insumo`, `InsumoRepository` (interno), `InsumoService` (API pública del módulo), DTOs (`InsumoRequest`, `EstadoRequest`, `InsumoResponse`) y `InsumoController` (`/api/insumos`).
- Implementar `UnidadMedida` como enum cerrado (`kg`, `g`, `L`, `mL`, `unidad`) alineado al `CHECK` de BD.
- Proveer vista `/insumos` con listado, búsqueda, filtro de activos, modal/formulario de alta/edición e indicador visual de alerta.

**Non-Goals:**
- Edición manual de `stock_actual` desde CRUD.
- Partición por bodegas, locales o lotes.

## Decisions
- **Enum `UnidadMedida`**: mapear exactamente las cadenas `kg`, `g`, `L`, `mL`, `unidad` mediante `@Converter` o enum con serialización JSON exacta para mantener compatibilidad con el constraint SQL.
- **Desacoplamiento opcional de alertas**: definir un puerto/callback o invocar `AlertaService` (o evento de dominio síncrono dentro de la transacción) de forma que `01-insumos` pueda implementarse antes que `04-alertas` y conectarse limpiamente al llegar `04-alertas`.
- **Bloqueo `FOR UPDATE`**: exponer método `@Lock(LockModeType.PESSIMISTIC_WRITE)` en `InsumoRepository` usado únicamente dentro de `InsumoService`.

## Risks / Trade-offs
- **Orden de implementación antes de `04-alertas`**: mientras `04-alertas` no exista, el campo `enAlerta` se calcula en lectura (`stockActual <= stockMinimo`) y el enganche con `AlertaService.evaluarInsumo` se integra en `04-alertas`.
