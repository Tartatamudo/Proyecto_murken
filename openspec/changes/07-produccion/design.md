# Design: Módulo Producción

## Context
Ver `proposal.md` y [openspec/specs/produccion/spec.md](../../specs/produccion/spec.md). Las tablas `producciones` y `produccion_insumos` ya existen en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/produccion/AGENTS.md` y `frontend/src/modules/produccion/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Garantizar atomicidad estricta y cero deadlocks al bloquear múltiples insumos concurrentemente.
- Devolver `ProblemDetail` estructurado en `409 Conflict` con la propiedad `faltantes[]` conteniendo todos los insumos insuficientes, no solo el primero.
- Persistir snapshot `produccion_insumos` y movimientos Kardex (`SALIDA` de cada insumo + `ENTRADA` de cerveza granel).

**Non-Goals:**
- Estados intermedios de orden de producción (planificada, en proceso, cerrada), mermas variables o lotes.

## Decisions
- **Orden determinístico de bloqueos**: ordenar los `insumoId` de la receta ascendentemente antes de invocar `InsumoService.obtenerBloqueado(id)` (`FOR UPDATE`) para eliminar deadlocks entre preparaciones simultáneas.
- **Validación completa antes de mutar**: recorrer toda la lista de insumos acumulando los faltantes; si la lista de faltantes no está vacía, lanzar `InsumosInsuficientesException` antes de ejecutar ningún descuento.

## Risks / Trade-offs
- **Excepción dentro de `@Transactional`**: al no mutar entidades antes de validar todos los insumos y lanzar `RuntimeException`, no habrá escrituras parciales ni necesidad de rollback manual.
