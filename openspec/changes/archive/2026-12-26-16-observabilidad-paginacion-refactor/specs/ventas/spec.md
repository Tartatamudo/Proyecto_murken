# Spec Delta

## ADDED Requirements

### Requirement: Paginación acotada compatible en el historial de ventas
`GET /api/ventas` SHALL aceptar los parámetros opcionales `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo el cuerpo como JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de ventas con encabezados de paginación
- **WHEN** el cliente consulta `GET /api/ventas?page=0&size=2` existiendo más de 2 ventas registradas
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page: 0`, `X-Size: 2`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de tamaño de página excesivo en ventas
- **WHEN** el cliente envía `GET /api/ventas?size=200`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Parseo centralizado de fechas y logging estructurado en Ventas
`GET /api/ventas` SHALL interpretar `desde` y `hasta` mediante la utilidad compartida de fechas, y `VentaService` SHALL registrar eventos estructurados `SLF4J` al registrar ventas (`GRANEL` o `BARRIL`) y al anularlas, sin datos sensibles.

#### Scenario: Fecha inválida en filtro de ventas
- **WHEN** el cliente consulta `GET /api/ventas?hasta=no-es-fecha`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`
