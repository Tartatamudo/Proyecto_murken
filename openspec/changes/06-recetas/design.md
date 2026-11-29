# Design: Módulo Recetas

## Context
Ver `proposal.md` y [openspec/specs/recetas/spec.md](../../specs/recetas/spec.md). Las tablas `recetas` y `receta_insumos` ya existen en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/recetas/AGENTS.md` y `frontend/src/modules/recetas/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Modelar agregado `Receta` + `RecetaInsumo` con `orphanRemoval = true` y `CASCADE` en BD.
- Validar existencia de `cervezaId` y cada `insumoId` a través de `CervezaService` e `InsumoService`.
- Exponer `RecetaService.obtenerRecetaParaProduccion(recetaId)` devolviendo un DTO de solo lectura para desacoplar `produccion` de las entidades JPA de `recetas`.

**Non-Goals:**
- Escalar recetas automáticamente en pasos intermedios ni planificar órdenes de producción.

## Decisions
- **DTO de lectura hacia Producción**: `produccion` recibe un record inmutable con `recetaId`, `recetaNombre`, `cervezaId`, `litrosRendimiento`, `activa` e `insumos` en lugar de manipular la entidad `Receta`.

## Risks / Trade-offs
- **Edición de receta usada en producciones pasadas**: `produccion_insumos` guarda su propio snapshot, por lo que editar `receta_insumos` nunca altera el historial pasado.
