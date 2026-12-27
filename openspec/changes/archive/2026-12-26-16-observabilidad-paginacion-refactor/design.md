# Design

## Context

Ver `proposal.md` para la motivación y el alcance. En el estado actual de `develop` (post Etapas 1 y 2):
- Existen 11 `*ExceptionHandler` locales por controlador además de `shared/GlobalExceptionHandler`, con duplicación de `MethodArgumentTypeMismatchException`, `HttpMessageNotReadableException` e `IllegalArgumentException`, y sin fallback `500`.
- `ModularArchitectureTest.modulesShouldBeFreeOfCycles()` prohíbe ciclos entre paquetes bajo `com.murken.erp`, por lo que `shared` **no** puede importar excepciones de dominio de los módulos.
- `parsearFecha(String, boolean)` está duplicado literalmente en 5 controladores (`CompraController`, `VentaController`, `BarrilController`, `ProduccionController`, `KardexController`).
- `GET /api/compras`, `GET /api/ventas`, `GET /api/barriles/embarrilados`, `GET /api/producciones` y `GET /api/alertas` devuelven listas sin cota y el frontend actual espera arreglos JSON (`Promise<T[]>`).
- `InsumoService` y `CervezaService` ya usan inyección por constructor para `EntityManager` (resuelto en Etapa 1), pero `ModularArchitectureTest` aún no prohíbe `@Autowired`/`@PersistenceContext` en campos.
- `PostgresIntegrationSupport` espera un PostgreSQL externo configurado vía `PG_TEST_URL` y todavía verifica hasta la migración `V3` (la última es `V5`).
- `HealthController` tiene `"0.0.1-SNAPSHOT"` hardcodeado.

## Goals / Non-Goals

**Goals:**
- Eliminar duplicación transversal en manejo de errores, parseo de fechas y paginación sin romper el aislamiento modular ni los contratos JSON consumidos por Vue.
- Acotar todos los listados históricos con `page`/`size` y metadatos en headers `X-*`.
- Eliminar N+1, *full-table scans* redundantes, consultas descartadas en escritura y filtros `q` en memoria.
- Añadir observabilidad `SLF4J` estructurada y versión dinámica en `/api/health`.
- Hacer reproducible la suite de integración PostgreSQL 17 mediante Testcontainers (con fallback a `PG_TEST_URL`).

**Non-Goals:**
- No se modifica `frontend/` en esta Etapa 3.
- No se alteran migraciones Flyway existentes (`V1`–`V5` permanecen inmutables) ni se requieren nuevas migraciones de esquema.
- No se introduce ninguna funcionalidad fuera de los 11 módulos cerrados.

## Decisions

### 1. Estrategia de unificación de `*ExceptionHandler` respetando ArchUnit
- **Decisión**: `shared/GlobalExceptionHandler` concentra los manejadores transversales:
  - `MethodArgumentNotValidException` → `400 ProblemDetail` con `errors` por campo.
  - `HttpMessageNotReadableException` → `400 ProblemDetail`.
  - `MethodArgumentTypeMismatchException` → `400 ProblemDetail`.
  - `IllegalArgumentException` → `400 ProblemDetail`.
  - `DataIntegrityViolationException` → `409 ProblemDetail`.
  - `Exception.class` (fallback) → `500 ProblemDetail` genérico con log `ERROR` en `SLF4J` sin filtrar stacktraces ni detalles sensibles.
- Se eliminan los 4 handlers que solo repetían mapeos genéricos (`AlertaExceptionHandler`, `DashboardExceptionHandler`, `KardexExceptionHandler`, `StockExceptionHandler`).
- Los 7 handlers restantes (`Barril`, `Cerveza`, `Compra`, `Insumo`, `Produccion`, `Receta`, `Venta`) conservan exclusivamente sus excepciones de dominio propias (y en `InsumoExceptionHandler`/`BarrilExceptionHandler` el detalle específico de deserialización para `UnidadMedida`/`CapacidadBarril`, delegando al resto en `GlobalExceptionHandler`).
- **Alternativa descartada**: mover todas las excepciones de dominio a `GlobalExceptionHandler`. Descartada porque crea ciclos de paquetes (`shared` → módulos → `shared`) y viola `ModularArchitectureTest`.

### 2. Utilidades compartidas en `shared/`
- `shared/FechaFiltroParser`: método estático `parsear(String valor, boolean finDeDia)` que acepta `YYYY-MM-DD` (normalizado a inicio/fin de día en UTC) o `OffsetDateTime` ISO-8601 y lanza `IllegalArgumentException` con mensaje uniforme.
- `shared/PaginacionUtils`: constantes `DEFAULT_PAGE = 0`, `DEFAULT_SIZE = 50`, `MAX_SIZE = 100`, validación `toPageable(int page, int size, Sort sort)` (lanza `IllegalArgumentException` → `400`), y helper `conHeadersPaginacion(Page<?> page, List<T> body)` que devuelve `ResponseEntity<List<T>>` con headers:
  - `X-Page`
  - `X-Size`
  - `X-Total-Count`
  - `X-Total-Pages`
- `shared/CorsConfig`: agregar `.exposedHeaders("X-Page", "X-Size", "X-Total-Count", "X-Total-Pages")` para que el navegador pueda leerlos en CORS.
- **Alternativa descartada**: cambiar el cuerpo JSON a `{ content, page, size, ... }`. Descartada para mantener compatibilidad inmediata con los clientes Vue actuales en Etapa 3 sin tocar `frontend/`.

### 3. Batch lookups inter-módulo y optimización SQL
- Se añaden métodos de consulta por lote (retornando `Map.of()` / `List.of()` si la colección viene vacía) preservando el aislamiento modular (cero `JOIN` SQL entre tablas de distintos módulos):
  - `InsumoService.obtenerPorIds(Collection<Long> ids)` → `Map<Long, InsumoResponse>`
  - `CervezaService.obtenerPorIds(Collection<Long> ids)` → `Map<Long, CervezaResponse>`
  - `RecetaService.obtenerNombresPorIds(Collection<Long> ids)` → `Map<Long, String>`
  - `BarrilService.listarStockPorCervezas(Collection<Long> cervezaIds, CapacidadBarril capacidad)` → `List<BarrilStockResponse>`
  - `KardexBarrilLookup.obtenerPorIds(Collection<Long> barrilStockIds)` → `Map<Long, KardexBarrilInfo>`
- **Producción**:
  - `previsualizar()` usa `insumoService.obtenerPorIds(...)` una sola vez (elimina N+1).
  - `listar()` pagina `producciones` usando `Pageable` y evita `HHH90003004` (paginación sobre `EntityGraph` de colección) paginando primero la entidad sin `JOIN FETCH` y cargando los ítems solo para los IDs de la página, resolviendo nombres con `obtenerNombresPorIds`/`obtenerPorIds`.
- **Recetas**: `RecetaService.listar(activa, cervezaId, q)` delega el filtro `q` a `RecetaRepository` (`ContainingIgnoreCase`), eliminando el filtrado en memoria y enriqueciendo solo con IDs referenciados.
- **Stock**: `StockService.listarBarriles(cervezaId, capacidadLitros, q, soloActivos)` consulta `CervezaService` con `soloActivos`/`q` para obtener los `cervezaIds` coincidentes y delega en `BarrilService.listarStockPorCervezas(...)` (sin filtro en memoria ni `JOIN` cruzado).
- **Kardex**:
  - `registrarMovimiento()` devuelve `respuestaBasica(guardado)` sin ejecutar `kardexQueryRepository.buscarPorId(...)` ni `enriquecer(...)` (elimina `SELECT` + *full-table scans* descartados).
  - `enriquecer()` usa `obtenerPorIds` en insumos, cervezas y barriles.
- **Dashboard**: `DashboardService.obtenerResumen()` mantiene `Isolation.REPEATABLE_READ` y reutiliza la instantánea cargada de saldos (`StockGlobalResponse`) o lookup por IDs para enriquecer alertas y movimientos recientes sin repetir escaneos completos de insumos/cervezas/barriles.

### 4. Observabilidad, versión dinámica y blindaje DI
- `SLF4J` en formato clave=valor (`evento=...`, IDs y métricas numéricas; nunca secretos, contraseñas ni payloads completos) en:
  - `CompraService` (`compra_registrada`, `compra_anulada`)
  - `VentaService` (`venta_registrada`, `venta_anulada`)
  - `BarrilService` (`embarrilado_registrado`, `embarrilado_anulado`)
  - `ProduccionService` (`produccion_completada`, `produccion_rechazada_faltantes`)
  - `AlertaService` (`alerta_creada`, `alerta_resuelta`)
  - `GlobalExceptionHandler` (errores `500` inesperados y `409` de integridad)
- `HealthController`: inyecta `ObjectProvider<BuildProperties>` (habilitado vía ejecución `build-info` en `spring-boot-maven-plugin`) con fallback a `@Value("${app.version:0.0.1-SNAPSHOT}")`.
- `ModularArchitectureTest`: añadir regla ArchUnit que falle si cualquier campo en `com.murken.erp..` lleva `@Autowired` o `@PersistenceContext`.

### 5. Integración reproducible con PostgreSQL 17 (Testcontainers)
- Añadir `spring-boot-testcontainers` y `testcontainers-postgresql` en `backend/pom.xml` (scope `test`).
- Actualizar `PostgresIntegrationSupport`:
  - Si `PG_TEST_URL` está definido (sistema o entorno), usarlo directamente (compatibilidad con CI con servicio PostgreSQL dedicado).
  - En caso contrario, iniciar un contenedor singleton `PostgreSQLContainer<>("postgres:17-alpine")` y registrar `spring.datasource.*` dinámicamente.
  - Actualizar verificación de Flyway en `@BeforeEach` para validar migraciones hasta `V5` (`version = '5'`).
- Mantener el perfil Maven `postgres-integration` (`-Ppostgres-integration`) para separar los tests rápidos H2 de los tests reales PostgreSQL 17.

## Risks / Trade-offs

- [Paginación sobre `Produccion` con relación `@OneToMany`] → Mitigación: paginar IDs / raíz `Produccion` sin `JOIN FETCH` en el `Page<Produccion>` y cargar `insumos` en una consulta posterior `WHERE id IN :ids` (evita `HHH90003004` y truncamiento en memoria).
- [Tests existentes de controladores que verifican handlers específicos de JSON] → Mitigación: conservar en `InsumoExceptionHandler` y `BarrilExceptionHandler` únicamente la detección de `UnidadMedida`/`CapacidadBarril`, manteniendo el `ProblemDetail` esperado por sus tests.
- [Docker ausente en algún entorno local para Testcontainers] → Mitigación: `PostgresIntegrationSupport` conserva el fallback a `PG_TEST_URL` externo y permanece bajo el grupo `postgres-integration` para no bloquear `.\mvnw.cmd test`.
- [Headers `X-*` en respuestas CORS desde el navegador] → Mitigación: exponer explícitamente los 4 headers en `CorsConfig`.
