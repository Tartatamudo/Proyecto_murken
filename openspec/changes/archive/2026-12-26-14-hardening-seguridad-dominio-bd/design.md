# Design — `14-hardening-seguridad-dominio-bd`

## 1. Migración Flyway `V4__integridad_indices_y_auditoria.sql`

Sin modificar `V1__init.sql`, `V2__core_schema.sql` ni `V3__hardening_alertas_check.sql`. Compatible con PostgreSQL 17 y H2 (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`):

```sql
-- Unicidad case-insensitive en catálogos (compatible con PostgreSQL 17 y H2 2.5)
ALTER TABLE insumos ADD COLUMN nombre_normalizado VARCHAR(120) GENERATED ALWAYS AS (LOWER(nombre)) STORED;
ALTER TABLE insumos ADD CONSTRAINT uq_insumos_nombre_lower UNIQUE (nombre_normalizado);
ALTER TABLE cervezas ADD COLUMN nombre_normalizado VARCHAR(120) GENERATED ALWAYS AS (LOWER(nombre)) STORED;
ALTER TABLE cervezas ADD CONSTRAINT uq_cervezas_nombre_lower UNIQUE (nombre_normalizado);
ALTER TABLE recetas ADD COLUMN nombre_normalizado VARCHAR(120) GENERATED ALWAYS AS (LOWER(nombre)) STORED;
ALTER TABLE recetas ADD CONSTRAINT uq_recetas_nombre_lower UNIQUE (nombre_normalizado);

-- Índices en columnas FK sin índice
CREATE INDEX idx_compras_insumo_id ON compras (insumo_id);
CREATE INDEX idx_ventas_cerveza_id ON ventas (cerveza_id);
CREATE INDEX idx_ventas_barril_stock_id ON ventas (barril_stock_id);
CREATE INDEX idx_embarrilados_cerveza_id ON embarrilados (cerveza_id);
CREATE INDEX idx_recetas_cerveza_id ON recetas (cerveza_id);
CREATE INDEX idx_producciones_receta_id ON producciones (receta_id);
CREATE INDEX idx_producciones_cerveza_id ON producciones (cerveza_id);
CREATE INDEX idx_alertas_stock_insumo_id ON alertas_stock (insumo_id);

-- Unicidad de ingredientes por producción
ALTER TABLE produccion_insumos
    ADD CONSTRAINT uq_produccion_insumos UNIQUE (produccion_id, insumo_id);

-- Checks de no-negatividad en snapshot de alertas
ALTER TABLE alertas_stock
    ADD CONSTRAINT chk_alertas_stock_actual_no_negativo CHECK (stock_actual_momento >= 0);
ALTER TABLE alertas_stock
    ADD CONSTRAINT chk_alertas_stock_minimo_no_negativo CHECK (stock_minimo_momento >= 0);

-- Control de concurrencia optimista en recetas
ALTER TABLE recetas
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- Trazabilidad de actor en tablas operativas
ALTER TABLE compras ADD COLUMN created_by VARCHAR(100);
ALTER TABLE compras ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE ventas ADD COLUMN created_by VARCHAR(100);
ALTER TABLE ventas ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE embarrilados ADD COLUMN created_by VARCHAR(100);
ALTER TABLE embarrilados ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE producciones ADD COLUMN created_by VARCHAR(100);
```

## 2. Seguridad base, configuración y CORS

- Dependencia: `spring-boot-starter-security` (+ `spring-boot-starter-security-test` en `test`).
- `shared/SecurityConfig.java`:
  - `SecurityFilterChain` con `csrf.disable()`, `cors(Customizer.withDefaults())`, `SessionCreationPolicy.STATELESS`, `httpBasic(Customizer.withDefaults())`.
  - Permite sin autenticación: `OPTIONS /**`, `/api/health`, `/actuator/health`, `/error`.
  - Requiere autenticación para `/api/**` y cualquier otra ruta protegida.
  - `UserDetailsService` usando `${APP_AUTH_USER}` y `${APP_AUTH_PASSWORD}` con `BCryptPasswordEncoder`.
- `shared/CurrentActorProvider.java`: resuelve el usuario autenticado desde `SecurityContextHolder` (fallback `"system"` si no hay autenticación en pruebas unitarias directas de servicio).
- `application.yml`: eliminar default `murken_dev` de `spring.datasource.password: ${DB_PASSWORD}` y declarar credenciales de API vía `${APP_AUTH_USER}` / `${APP_AUTH_PASSWORD}` (sin secreto hardcodeado).
- `application-local.yml`: defaults convenientes solo para perfil `local`.
- `src/test/resources/application.yml`: credenciales de test explícitas para H2 y MockMvc/Spring Security.
- `shared/CorsConfig.java`: aplicar `Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toArray(String[]::new)` y dejar `allowedMethods("GET", "POST", "PUT", "PATCH", "OPTIONS")` (sin `DELETE`).
- `shared/GlobalExceptionHandler.java`: agregar `@ExceptionHandler(DataIntegrityViolationException.class)` → `409 Conflict` (`ProblemDetail`).

## 3. Concurrencia (TOCTOU) y Constructor Injection

- `InsumoService` y `CervezaService`: inyectar `EntityManager` por constructor (eliminar `@PersistenceContext` en campo).
- `CompraService.registrar`: reemplazar `insumoService.obtenerPorId` por `insumoService.obtenerBloqueado(request.insumoId())` y validar `activo` dentro del lock.
- `VentaService.registrar`: llamar `cervezaService.obtenerBloqueada(request.cervezaId())` y validar `activo` dentro del lock para `GRANEL` y `BARRIL`.
- `Receta`: agregar `@Version private Long version;`.
- `RecetaRepository`: agregar `@Lock(LockModeType.PESSIMISTIC_WRITE) findByIdForUpdate(Long id)`.
- `RecetaService`: usar `findByIdForUpdate` en `actualizar` y `cambiarEstado`, y exponer `obtenerRecetaParaProduccionBloqueada(Long recetaId)` para `ProduccionService.preparar`.
- `ProduccionService.preparar`: bloquear receta antes de bloquear cerveza e insumos (orden de locks: `receta` → `cerveza` → `insumos` ordenados ascendentemente por ID).

## 4. Bugs de dominio y SPIs sin ciclos

Para mantener un grafo de dependencias estrictamente acíclico (verificado por `ArchUnit`):

- **SPI `InsumoEnUsoProvider`** (en `com.murken.erp.insumos.service`):
  - Método: `boolean estaEnUso(Long insumoId);`
  - Implementado como `@Component` en `compras` (`CompraRepository.existsByInsumoId`), `recetas` (`RecetaRepository.existsByInsumos_InsumoId`) y `kardex` (`KardexRepository.existsByInsumoId`).
  - `InsumoService` recibe `List<InsumoEnUsoProvider>` (inyección de colección opcional/vacía en tests unitarios) y bloquea el cambio de `unidadMedida` con `IllegalStateException` (`409 Conflict`) si `stockActual > 0` o algún provider reporta uso.
- **SPI `KardexBarrilLookup`** (en `com.murken.erp.kardex.service`):
  - Record `KardexBarrilInfo(Long barrilStockId, Long cervezaId, String cervezaNombre, Integer capacidadLitros)`.
  - Métodos: `Map<Long, KardexBarrilInfo> obtenerTodos();` y `List<Long> buscarBarrilStockIds(Long cervezaId, Integer capacidadLitros);`.
  - Implementado por `BarrilService` (o adapter `@Component` en `barriles.service`).
  - `KardexQueryRepository` consulta **únicamente** `kardex_movimientos`; `KardexService` resuelve filtros `cervezaId`/`capacidadBarrilLitros` y enriquece `itemNombre`/`unidadMedida` usando `InsumoService`, `CervezaService` y `KardexBarrilLookup`.
  - Verificación de ciclos: `kardex` no depende de `barriles`, ni `insumos` de `compras`/`recetas`/`kardex` en imports de paquete. (Ojo: `slices().freeOfCycles()` de ArchUnit evalúa imports reales: los adapters que implementan `InsumoEnUsoProvider` viven en `compras`/`recetas`/`kardex` → dependen de `insumos`, nunca al revés; el adapter que implementa `KardexBarrilLookup` vive en `barriles` → depende de `kardex`, nunca al revés. El grafo sigue siendo DAG 100% acíclico).
- **Otros ajustes de dominio**:
  - `AlertaStock.resolver(...)`: deja de sobrescribir `stockActualMomento` y `stockMinimoMomento` (mantiene el snapshot original de creación).
  - `AlertaService.evaluarInsumo`: si `!insumo.activo()`, no crea alerta nueva; si existe una activa, la resuelve preservando snapshot.
  - `InsumoService.cambiarEstado`: publicar `InsumoStockModificadoEvent(insumo.getId())` para resolver alerta al desactivar y reevaluar al reactivar.
  - `InsumoStockModificadoEvent`: simplificar a `record InsumoStockModificadoEvent(Long insumoId)` eliminando campos no usados.
  - `CompraService` y `ProduccionService`: eliminar llamadas duplicadas a `alertaService.evaluarInsumo(...)`.
  - `StockService.obtenerStockGlobal`: propagar `soloActivos` a `listarBarriles` filtrando contra las cervezas activas.
  - `RecetaService.crear` / `actualizar`: validar que la cerveza y los insumos estén activos.
  - `ProduccionService.previsualizar()` y `preparar()`: validar `cerveza.activo()` e insumos activos (`puedePreparar = receta.activa() && cerveza.activo() && insumosActivos && faltantes.isEmpty()`).
  - `VentaService.validarRequestBasico()`: rechazar `request.litros() != null` cuando `tipoVenta == TipoVenta.BARRIL`.
  - `EmbarrilarRequest` y `VentaRequest`: agregar `@Max(10000)` en `cantidadBarriles`.
  - `BarrilController`: agregar `GET /api/barriles/embarrilados/{id}` y `BarrilService.obtenerEmbarriladoPorId(Long id)`.
  - `BarrilService`: eliminar sobrecarga muerta `devolverBarrilesLlenos(Long cervezaId, CapacidadBarril, int)`.

## 5. `ArchUnit`

- Dependencia de test: `com.tngtech.archunit:archunit-junit5:1.3.0` (compatible con Java 25/JUnit 5; verificar resolución al aplicar).
- `src/test/java/com/murken/erp/ModularArchitectureTest.java`:
  - Ningún módulo accede a `..repository..` de otro módulo.
  - Ningún módulo accede a entidades `@Entity` de otro módulo (permitiendo excepciones/enums/eventos públicos de `..domain..` si aplica).
  - Cero dependencias circulares entre los 11 módulos (`slices().matching("com.murken.erp.(*)..").should().beFreeOfCycles()`).
