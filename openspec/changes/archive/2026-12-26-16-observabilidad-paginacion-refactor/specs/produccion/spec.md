# Spec Delta

## ADDED Requirements

### Requirement: Paginación acotada compatible en el historial de producciones
`GET /api/producciones` SHALL aceptar `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo un JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada del historial de producciones
- **WHEN** el cliente consulta `GET /api/producciones?page=0&size=2` existiendo más de 2 producciones
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page: 0`, `X-Size: 2`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de parámetros de paginación inválidos en producciones
- **WHEN** el cliente consulta `GET /api/producciones?size=101`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Carga en lote sin N+1 ni full-table scans en Producción
`ProduccionService.previsualizar()` SHALL obtener los insumos de la receta en una sola consulta en lote por IDs (sin invocar `obtenerPorId` en bucle), y `ProduccionService.listar()` SHALL cargar únicamente las recetas, cervezas e insumos referenciados por la página resultante.

#### Scenario: Previsualización de receta con múltiples insumos sin N+1
- **WHEN** el usuario consulta `GET /api/producciones/previsualizar/{recetaId}` para una receta con varios insumos
- **THEN** el servicio resuelve los saldos actuales mediante una única carga por lote y devuelve la misma evaluación de faltantes e inactividad

### Requirement: Logging estructurado en preparación y faltantes de Producción
`ProduccionService.preparar()` SHALL registrar con `SLF4J` un evento estructurado informativo al completar una producción y un evento de advertencia cuando se rechace por faltantes de insumos, sin alterar el rollback atómico ni filtrar datos sensibles.

#### Scenario: Registro de advertencia ante producción rechazada por faltantes
- **WHEN** `POST /api/producciones/preparar` falla por falta de uno o más insumos
- **THEN** el sistema responde HTTP `409 Conflict` con `faltantes[]`, no modifica stock ni Kardex y emite un log estructurado `WARN` con la receta y cantidad de faltantes
