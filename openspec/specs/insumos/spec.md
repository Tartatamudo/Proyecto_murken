# Spec Canónica — `insumos`

## Purpose

Gestiona el catálogo maestro de materias primas e insumos cerveceros con su unidad de medida cerrada, stock mínimo configurable y saldo global único en la tabla `insumos`.

## Requirements

### Requirement: Saldo global único e inicialización de insumos
El sistema MUST mantener un único saldo global por insumo (`stock_actual`) inicializado en `0` y expresado únicamente en una unidad de medida cerrada (`kg`, `g`, `L`, `mL`, `unidad`).

#### Scenario: Insumo nace con stock cero
- **WHEN** se registra un nuevo insumo válido mediante `POST /api/insumos`
- **THEN** el insumo se persiste con `stock_actual = 0.000` y `activo = true`

### Requirement: Aislamiento modular y contratos REST de insumos
El módulo `insumos` SHALL exponer su catálogo únicamente mediante `/api/insumos` (`GET`, `POST`, `PUT`, `PATCH /estado`) y proveer `InsumoService` para que otros módulos actualicen saldos dentro de `@Transactional`.

#### Scenario: Rechazo de unidad de medida fuera de lista cerrada
- **WHEN** se intenta registrar o actualizar un insumo con una unidad distinta de `kg`, `g`, `L`, `mL` o `unidad`
- **THEN** el sistema responde HTTP `400 Bad Request` con detalle de validación en `ProblemDetail`
