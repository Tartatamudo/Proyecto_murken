# Tasks

## 1. Consolidación transversal web, errores y utilidades

- [x] 1.1 Ampliar `shared/GlobalExceptionHandler` para cubrir `MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `IllegalArgumentException`, `DataIntegrityViolationException` y fallback `Exception.class` (`500` con log `SLF4J`), verificando con tests unitarios/MockMvc que todos retornan `ProblemDetail` RFC 7807 sin filtrar stacktraces.
- [x] 1.2 Eliminar los 4 `*ExceptionHandler` vacíos (`AlertaExceptionHandler`, `DashboardExceptionHandler`, `KardexExceptionHandler`, `StockExceptionHandler`) y depurar los 7 handlers de dominio restantes quitando handlers genéricos duplicados (preservando el detalle específico de `UnidadMedida` y `CapacidadBarril`), verificando que los tests de controladores existentes siguen pasando.
- [x] 1.3 Crear `shared/FechaFiltroParser` y reemplazar la copia local de `parsearFecha()` en `CompraController`, `VentaController`, `BarrilController`, `ProduccionController` y `KardexController`, verificando con test unitario de `FechaFiltroParser` y tests MockMvc de fechas válidas/inválidas.
- [x] 1.4 Crear `shared/PaginacionUtils` (`DEFAULT_PAGE=0`, `DEFAULT_SIZE=50`, `MAX_SIZE=100`, validación y headers `X-Page`, `X-Size`, `X-Total-Count`, `X-Total-Pages`) y exponer esos headers en `shared/CorsConfig`, verificando con test unitario y `SecurityAndCorsTest`.

## 2. Paginación y rendimiento en backend

- [x] 2.1 Añadir métodos batch por IDs respetando aislamiento modular: `InsumoService.obtenerPorIds`, `CervezaService.obtenerPorIds`, `RecetaService.obtenerNombresPorIds`, `BarrilService.listarStockPorCervezas` y `KardexBarrilLookup.obtenerPorIds`, verificando con tests unitarios que colecciones vacías no ejecutan *full-table scan*.
- [x] 2.2 Paginar con `page`, `size` y headers `X-*` (manteniendo cuerpo JSON array compatible) los endpoints `GET /api/compras`, `GET /api/ventas`, `GET /api/barriles/embarrilados`, `GET /api/producciones` y `GET /api/alertas`, actualizando sus tests de servicio y controlador para cubrir paginación válida y `400` fuera de rango.
- [x] 2.3 Eliminar el N+1 en `ProduccionService.previsualizar()` y los *full-table scans* redundantes en `ProduccionService.listar()` (evitando `HHH90003004` al paginar), `AlertaService.listarPorEstado()`, `KardexService.consultar()`/`listarRecientes()` y `DashboardService.obtenerResumen()`, verificando con tests de servicio existentes y nuevos assertions de mocks/consultas.
- [x] 2.4 Eliminar el `SELECT` y enriquecimiento descartado en `KardexService.registrarMovimiento()`, verificando en `KardexServiceTest` que no se invoca `buscarPorId` ni se cargan catálogos al escribir.
- [x] 2.5 Trasladar el filtro `q` de memoria a SQL en `RecetaService.listar()` (`RecetaRepository`) y los filtros `q`/`soloActivos` de `StockService.listarBarriles()` a consulta SQL vía `cervezaIds`, verificando con `RecetaServiceTest`, `RecetaRepositoryTest` y `StockServiceTest`.

## 3. Observabilidad, DI y Testcontainers PostgreSQL 17

- [x] 3.1 Incorporar logging estructurado `SLF4J` (sin secretos ni datos sensibles) en `CompraService`, `VentaService`, `BarrilService`, `ProduccionService` (éxito y rechazo por faltantes) y `AlertaService` (creación y resolución), verificando que compila y pasa sus suites de servicio.
- [x] 3.2 Configurar el objetivo `build-info` de `spring-boot-maven-plugin` en `backend/pom.xml` y reemplazar `"0.0.1-SNAPSHOT"` en `HealthController` por `ObjectProvider<BuildProperties>` con fallback `${app.version:0.0.1-SNAPSHOT}`, verificando con `HealthControllerTest`.
- [x] 3.3 Añadir en `ModularArchitectureTest` una regla ArchUnit que prohíba `@Autowired` y `@PersistenceContext` en campos dentro de `com.murken.erp..`, verificando que pasa contra todo el backend actual (incluyendo `InsumoService` y `CervezaService`).
- [x] 3.4 Integrar dependencias Testcontainers (`spring-boot-testcontainers`, `testcontainers-postgresql`) en `backend/pom.xml` y actualizar `PostgresIntegrationSupport` para iniciar `postgres:17-alpine` cuando no exista `PG_TEST_URL` (manteniendo fallback externo y validación Flyway hasta `V5`), verificando compilación y ejecución del perfil `postgres-integration`.

## 4. Verificación integral (backend)

- [x] 4.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar que toda la suite unitaria, MockMvc, Flyway H2 y ArchUnit pasa en verde.
- [x] 4.2 Ejecutar `cd backend && .\mvnw.cmd test -Ppostgres-integration` (con Docker/Testcontainers o `PG_TEST_URL`) y reportar evidencia concreta de `PostgresIntegridadConcurrenciaTest` y `PostgresRepeatableReadSnapshotTest` (o el estado exacto del entorno si Docker/PostgreSQL no está disponible).

## Nota sobre frontend

- El frontend (`frontend/`) no requiere cambios en esta Etapa 3 porque los 5 endpoints paginados preservan el cuerpo JSON array y exponen los metadatos de paginación mediante headers `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

## Workflow follow-up

- Sincronizar los delta specs hacia `openspec/specs/*/spec.md` (`openspec-sync-specs`) y validar con `openspec validate --specs`.
- Archivar el cambio en `openspec/changes/archive/` (`openspec-archive-change`).
