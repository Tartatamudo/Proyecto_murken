# Design: Módulo Kardex / Movimientos

## Context
Ver `proposal.md` y [openspec/specs/kardex/spec.md](../../specs/kardex/spec.md). La tabla `kardex_movimientos` ya existe en `V2__core_schema.sql`. Cumple `backend/src/main/java/com/murken/erp/kardex/AGENTS.md` y `frontend/src/modules/kardex/AGENTS.md`.

## Goals / Non-Goals

**Goals:**
- Garantizar bitácora append-only en `kardex_movimientos` con los 7 valores válidos de `origen_tipo` (`COMPRA`, `ANULACION_COMPRA`, `VENTA`, `ANULACION_VENTA`, `PRODUCCION`, `EMBARRILADO`, `ANULACION_EMBARRILADO`).
- Proyectar nombres legibles y unidades de `insumo`, `cerveza` o `barril_stock` (`barril` para barriles llenos) al listar `GET /api/kardex` sin romper el aislamiento de repositorios.
- Exponer `listarRecientes(int limite)` para reutilización directa en `dashboard`.

**Non-Goals:**
- Endpoints `POST`, `PUT`, `PATCH` o `DELETE` públicos sobre `/api/kardex`.

## Decisions
- **Proyección de lectura**: usar `Specification` o consulta JPA/JDBC de solo lectura dentro del módulo `kardex` para devolver `itemNombre` y `unidadMedida` sin provocar N+1 queries en la tabla paginada.
- **Propagación obligatoria de transacción**: los métodos `registrar*` de `KardexService` usan `@Transactional(propagation = Propagation.MANDATORY)` (o `REQUIRED`) para asegurar que cada movimiento se confirme o aborte junto con la operación de negocio.

## Risks / Trade-offs
- **Paginación consistente**: ordenar siempre por `(fecha DESC, id DESC)` para evitar saltos entre páginas cuando dos movimientos comparten marca temporal (ej. salida de granel + entrada de barril en embarrilado).
