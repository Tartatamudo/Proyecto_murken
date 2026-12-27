# Spec Delta

## ADDED Requirements

### Requirement: Paginación acotada compatible en el historial de embarrilados
`GET /api/barriles/embarrilados` SHALL aceptar `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo un JSON array compatible y los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de embarrilados
- **WHEN** el cliente consulta `GET /api/barriles/embarrilados?page=0&size=2` existiendo más de 2 registros
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de hasta `2` elementos y los headers `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de paginación inválida en embarrilados
- **WHEN** el cliente solicita `GET /api/barriles/embarrilados?page=-1` o `size=0`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Consulta de stock por conjunto de cervezas y logging estructurado en Barriles
`BarrilService` SHALL permitir filtrar stock de barriles llenos por un conjunto de `cervezaIds` directamente en consulta SQL (manteniendo el aislamiento sin `JOIN` inter-módulo) y SHALL emitir logs estructurados `SLF4J` al embarrilar y anular embarrilados.

#### Scenario: Consulta de stock con filtro vacío de cervezas
- **WHEN** otro módulo consulta stock de barriles pasando una colección vacía de `cervezaIds`
- **THEN** `BarrilService` devuelve una lista vacía sin ejecutar escaneo completo de `barriles_stock`
