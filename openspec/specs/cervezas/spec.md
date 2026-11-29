# Spec Canónica — `cervezas`

## Purpose

Gestiona el catálogo maestro de cervezas a granel medidas en litros y su saldo global único en la tabla `cervezas`, excluyendo botellas, latas u otros formatos de envasado.

## Requirements

### Requirement: Saldo global a granel e inicialización en cero
El sistema MUST mantener un único saldo global a granel en litros (`stock_litros`) por cada cerveza, inicializado en `0.000` al momento de su creación y sin permitir valores negativos.

#### Scenario: Cerveza nace con stock cero litros
- **WHEN** se registra una nueva cerveza válida mediante `POST /api/cervezas`
- **THEN** la cerveza se persiste con `stock_litros = 0.000` y `activo = true`

### Requirement: Aislamiento modular y contratos REST de cervezas
El módulo `cervezas` SHALL exponer su catálogo únicamente por `/api/cervezas` (`GET`, `POST`, `PUT`, `PATCH /estado`) y proveer `CervezaService` para actualizar litros dentro de `@Transactional`.

#### Scenario: Prohibición de editar litros manualmente en CRUD
- **WHEN** se actualiza una cerveza mediante `PUT /api/cervezas/{id}`
- **THEN** el sistema actualiza `nombre` y `estilo` manteniendo intacto `stock_litros`
