# Design: Módulo Cervezas

## Context
Ver `proposal.md` y [openspec/specs/cervezas/spec.md](../../specs/cervezas/spec.md). La tabla `cervezas` ya existe en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/cervezas/AGENTS.md` y `frontend/src/modules/cervezas/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Implementar entidad JPA `Cerveza`, `CervezaRepository` interno, `CervezaService` (API pública del módulo), DTOs y `CervezaController` (`/api/cervezas`).
- Garantizar bloqueo `PESSIMISTIC_WRITE` (`FOR UPDATE`) en `CervezaService` para operaciones concurrentes de `produccion`, `barriles` y `ventas`.
- Proveer vista `/cervezas` con buscador, filtro de activos y saldo actual en litros de solo lectura.

**Non-Goals:**
- Gestión de botellas, latas, barriles o precios fijos de catálogo.

## Decisions
- **Separación de presentaciones**: `cervezas` modela únicamente la cerveza líquida a granel en litros; los barriles llenos viven aislados en `barriles`.
- **Bloqueo pesimista**: `CervezaService.obtenerBloqueada(id)` evita condiciones de carrera entre producción, embarrilado y venta simultánea.

## Risks / Trade-offs
- **Normalización de nombres únicos**: validar duplicados ignorando espacios extremos (`trim`) para evitar cervezas duplicadas por formato.
