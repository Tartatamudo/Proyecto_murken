# Spec Delta

## ADDED Requirements

### Requirement: Paginación acotada compatible en el historial de compras
`GET /api/compras` SHALL aceptar los parámetros opcionales `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo el cuerpo como JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de compras con encabezados de paginación
- **WHEN** el cliente consulta `GET /api/compras?page=0&size=2` existiendo más de 2 compras registradas
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page: 0`, `X-Size: 2`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de parámetros de paginación fuera de rango en compras
- **WHEN** el cliente envía `GET /api/compras?page=-1` o `GET /api/compras?size=101`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Parseo centralizado de fechas y logging estructurado en Compras
`GET /api/compras` SHALL interpretar los filtros `desde` y `hasta` usando la utilidad compartida de fechas (ISO-8601 o `YYYY-MM-DD`), y `CompraService` SHALL registrar eventos estructurados `SLF4J` al registrar y anular compras sin incluir secretos ni datos sensibles.

#### Scenario: Filtro de fecha inválido en compras
- **WHEN** el cliente consulta `GET /api/compras?desde=fecha-invalida`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail` emitido por el manejador global
