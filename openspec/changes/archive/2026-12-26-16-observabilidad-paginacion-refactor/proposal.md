# Proposal

## Why

Tras integrar el hardening de seguridad, integridad y base de datos (Etapa 1) y la estabilización del frontend (Etapa 2) en `develop`, el backend aún mantiene duplicación transversal en el manejo de errores y parseo de fechas, listados históricos sin cota de paginación, consultas redundantes (N+1 y *full-table scans*), ausencia de logging estructurado en flujos críticos, una versión hardcodeada en `/api/health` y pruebas de integración PostgreSQL que dependen de una instancia externa manual. Esta Etapa 3 consolida la observabilidad, la paginación, el rendimiento y la reproducibilidad de pruebas con PostgreSQL 17 antes de pasar a operación continua.

## What Changes

- **Alcance cerrado y exclusiones**: este cambio opera exclusivamente sobre los 11 módulos permitidos de Murken ERP (`insumos`, `cervezas`, `compras`, `ventas`, `recetas`, `produccion`, `barriles`, `stock`, `kardex`, `alertas`, `dashboard`) y el paquete transversal `shared/` en `backend/` y `openspec/`. **No** introduce locales, sucursales, bodegas, múltiples almacenes, lotes, botellas, latas, barriles vacíos/serializados, préstamos a clientes, devoluciones de envases ni órdenes de producción.
- **Consolidación transversal de web y errores**:
  - Unificar el manejo transversal de errores en `shared/GlobalExceptionHandler` devolviendo `ProblemDetail` (RFC 7807) uniforme para `MethodArgumentNotValidException` (`400`), `HttpMessageNotReadableException` (`400`), `MethodArgumentTypeMismatchException` (`400`), `IllegalArgumentException` (`400`), `DataIntegrityViolationException` (`409`) y fallback `Exception.class` (`500`).
  - Eliminar los 4 `*ExceptionHandler` vacíos (`AlertaExceptionHandler`, `DashboardExceptionHandler`, `KardexExceptionHandler`, `StockExceptionHandler`) y depurar los 7 handlers de dominio restantes para no repetir handlers genéricos ni mapeos de excepciones ajenas al módulo (preservando el detalle específico de `UnidadMedida` y `CapacidadBarril`).
  - Centralizar `parsearFecha()` (duplicado en 5 controladores: `CompraController`, `VentaController`, `BarrilController`, `ProduccionController`, `KardexController`) en `shared/FechaFiltroParser`.
- **Paginación y rendimiento**:
  - Incorporar paginación acotada (`page=0`, `size=50`, máximo `100`) en `GET /api/compras`, `GET /api/ventas`, `GET /api/barriles/embarrilados`, `GET /api/producciones` y `GET /api/alertas`, manteniendo compatibilidad JSON array con el frontend actual y exponiendo metadatos mediante los headers `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages` (expuestos vía CORS en `CorsConfig`).
  - Eliminar el problema N+1 en `ProduccionService.previsualizar()` mediante carga en lote por IDs.
  - Eliminar *full-table scans* redundantes en `ProduccionService.listar()`, `KardexService` (`consultar()` y `listarRecientes()`), `AlertaService.listarPorEstado()` y `DashboardService.obtenerResumen()`.
  - Eliminar el `SELECT` con enriquecimiento descartado en `KardexService.registrarMovimiento()`.
  - Trasladar el filtro `q` en memoria a consulta SQL en `RecetaService.listar()` y `StockService.listarBarriles()` (usando consultas por `cervezaIds` sin `JOIN` inter-módulo).
- **Observabilidad, DI y PostgreSQL real con Testcontainers**:
  - Incorporar logging estructurado `SLF4J` en servicios críticos (registro y anulación de compras, ventas y embarrilados; preparación exitosa y fallida por faltantes en producción; creación y resolución de alertas; errores inesperados `500` en `GlobalExceptionHandler`), sin loguear secretos ni datos sensibles.
  - Reemplazar la versión hardcodeada `"0.0.1-SNAPSHOT"` en `HealthController` por `BuildProperties` (objetivo `build-info` en `spring-boot-maven-plugin`) con fallback configurable vía propiedad `${app.version:0.0.1-SNAPSHOT}`.
  - Blindar en `ModularArchitectureTest` (ArchUnit) la prohibición de `@Autowired` y `@PersistenceContext` en campos en todo `com.murken.erp..` (confirmando que `InsumoService` y `CervezaService` ya usan inyección por constructor).
  - Integrar **Testcontainers** (`postgres:17-alpine`) en `PostgresIntegrationSupport` con fallback a `PG_TEST_URL` externo para ejecutar `PostgresIntegridadConcurrenciaTest` y `PostgresRepeatableReadSnapshotTest` de forma reproducible en CI y local.

## Capabilities

### New Capabilities
*(Ninguna; solo se refinan y endurecen capacidades existentes dentro del alcance cerrado de 11 módulos.)*

### Modified Capabilities
- `compras`: paginación acotada (`page`, `size`, headers `X-*`) en `GET /api/compras`, parseo centralizado de fechas, logging estructurado de registro/anulación y manejo uniforme `ProblemDetail`.
- `ventas`: paginación acotada (`page`, `size`, headers `X-*`) en `GET /api/ventas`, parseo centralizado de fechas y logging estructurado de registro/anulación.
- `barriles`: paginación acotada (`page`, `size`, headers `X-*`) en `GET /api/barriles/embarrilados`, consulta de stock por conjunto de `cervezaIds`, parseo centralizado de fechas y logging estructurado de embarrilado/anulación.
- `produccion`: paginación acotada (`page`, `size`, headers `X-*`) en `GET /api/producciones`, carga en lote sin N+1 en `previsualizar()` y sin *full-table scans* en `listar()`, parseo centralizado de fechas y logging estructurado en éxito y faltantes.
- `alertas`: paginación acotada (`page`, `size`, headers `X-*`) en `GET /api/alertas`, carga acotada de insumos por IDs y logging estructurado en creación/resolución de alertas.
- `recetas`: filtro `q` ejecutado directamente en consulta SQL en `RecetaService.listar()`.
- `stock`: filtros `q` y `soloActivos` de `StockService.listarBarriles()` ejecutados en SQL vía `cervezaIds` sin `JOIN` inter-módulo.
- `kardex`: escritura en `registrarMovimiento()` sin `SELECT` ni *full-table scan* redundante, enriquecimiento acotado por IDs y parseo centralizado de fechas.
- `dashboard`: `obtenerResumen()` sin *full-table scans* redundantes, versión dinámica en `GET /api/health` y manejo transversal RFC 7807 (`400`/`409`/`500`) en `GlobalExceptionHandler`.

## Impact

- **Backend**: `backend/pom.xml`, `shared/` (`GlobalExceptionHandler`, `FechaFiltroParser`, `PaginacionUtils`, `CorsConfig`, `HealthController`), servicios/repositorios/controladores de los módulos indicados y eliminación de `*ExceptionHandler` duplicados/vacíos.
- **Tests**: `ModularArchitectureTest`, `HealthControllerTest`, `PostgresIntegrationSupport`, `PostgresIntegridadConcurrenciaTest`, `PostgresRepeatableReadSnapshotTest` y tests de controladores/servicios afectados por paginación y batch lookups.
- **Frontend**: sin cambios en Etapa 3; los 5 listados paginados conservan el cuerpo JSON array para compatibilidad total con los clientes actuales de Vue.
- **Dependencias**: `spring-boot-testcontainers` y `testcontainers-postgresql` en scope `test`; ejecución `build-info` en `spring-boot-maven-plugin`.
