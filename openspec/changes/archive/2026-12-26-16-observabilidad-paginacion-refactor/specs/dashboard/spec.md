# Spec Delta

## ADDED Requirements

### Requirement: Consolidación del Dashboard sin lecturas redundantes de catálogos
`DashboardService.obtenerResumen()` SHALL evitar *full-table scans* redundantes al componer `alertasActivas`, `saldos` y `operacionesRecientes`, manteniendo el aislamiento transaccional `REPEATABLE_READ` de solo lectura y la misma estructura de respuesta.

#### Scenario: Resumen consistente del Dashboard reutilizando saldos ya cargados
- **WHEN** el cliente consulta `GET /api/dashboard?limiteOperaciones=10`
- **THEN** el sistema devuelve `totalAlertasActivas`, `alertasActivas`, `saldos` y `operacionesRecientes` bajo una instantánea consistente sin consultar repetidamente las tablas completas de insumos, cervezas y barriles

### Requirement: Versión dinámica en health check y manejo global RFC 7807
`GET /api/health` SHALL reportar la versión de compilación desde `BuildProperties` (con fallback configurable `${app.version}`) sin hardcodear la versión en código, y `GlobalExceptionHandler` SHALL responder en formato `ProblemDetail` RFC 7807 para errores transversales incluyendo fallback `500 Internal Server Error` sin exponer stacktraces ni secretos.

#### Scenario: Respuesta de salud con versión configurada o de compilación
- **WHEN** el cliente consulta `GET /api/health`
- **THEN** la respuesta incluye el campo `version` proveniente de `BuildProperties` o de la propiedad `app.version`

#### Scenario: Error inesperado traducido a ProblemDetail 500
- **WHEN** ocurre una excepción no controlada en un controlador REST
- **THEN** `GlobalExceptionHandler` registra el error en `SLF4J` y responde HTTP `500 Internal Server Error` en formato `ProblemDetail` sin filtrar detalles internos ni credenciales
