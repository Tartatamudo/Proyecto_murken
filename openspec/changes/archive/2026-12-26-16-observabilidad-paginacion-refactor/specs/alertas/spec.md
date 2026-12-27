# Spec Delta

## ADDED Requirements

### Requirement: Paginación acotada compatible en el listado de alertas
`GET /api/alertas` SHALL aceptar `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`) además de `estado`, devolviendo un JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de alertas
- **WHEN** el cliente consulta `GET /api/alertas?estado=TODAS&page=0&size=2` existiendo más de 2 alertas
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page: 0`, `X-Size: 2`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de paginación fuera de rango en alertas
- **WHEN** el cliente consulta `GET /api/alertas?page=-1` o `GET /api/alertas?size=101`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Carga acotada de insumos y logging estructurado en Alertas
`AlertaService` SHALL enriquecer las alertas consultando únicamente los insumos referenciados por la página o listado activo (sin *full-table scan*), y SHALL emitir logs estructurados `SLF4J` al crear una alerta `ACTIVA` o resolverla a `RESUELTA`.

#### Scenario: Transición de alerta registrada en logs
- **WHEN** la evaluación de un insumo crea o resuelve una alerta en `alertas_stock`
- **THEN** `AlertaService` registra un evento estructurado `SLF4J` con `alertaId` e `insumoId` manteniendo la invariante `activa_insumo_id`
