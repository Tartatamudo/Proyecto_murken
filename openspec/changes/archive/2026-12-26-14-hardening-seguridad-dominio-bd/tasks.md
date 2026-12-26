# Tasks — `14-hardening-seguridad-dominio-bd`

## 1. Base de datos y migración Flyway
- [x] 1.1 Crear `V4__integridad_indices_y_auditoria.sql` (sin editar `V1`–`V3`) con índices `UNIQUE (LOWER(nombre))`, 8 índices FK, `UNIQUE (produccion_id, insumo_id)`, `CHECK >= 0` en `alertas_stock`, `version` en `recetas` y columnas `created_by`/`anulado_por`.
- [x] 1.2 Agregar campos `version` (`@Version`) en `Receta` y campos de auditoría (`createdBy`, `anuladoPor`) en `Compra`, `Venta`, `Embarrilado` y `Produccion`.

## 2. Seguridad base, configuración y CORS
- [x] 2.1 Agregar `spring-boot-starter-security` y `spring-boot-starter-security-test` en `backend/pom.xml`.
- [x] 2.2 Crear `shared/SecurityConfig.java` (HTTP Basic stateless, `/api/health`, `/actuator/health` y `OPTIONS` públicos, `/api/**` autenticado) y `shared/CurrentActorProvider.java`.
- [x] 2.3 Eliminar fallback `murken_dev` de `application.yml`, crear `application-local.yml` y configurar credenciales de test en `src/test/resources/application.yml`.
- [x] 2.4 Corregir `shared/CorsConfig.java` (`.trim()` por origen y quitar `DELETE`) y mapear `DataIntegrityViolationException` a `409 Conflict` (`ProblemDetail`) en `shared/GlobalExceptionHandler.java`.

## 3. Concurrencia (TOCTOU), locks e inyección
- [x] 3.1 Reemplazar `@PersistenceContext` en campo por constructor injection de `EntityManager` en `InsumoService` y `CervezaService`.
- [x] 3.2 Usar `insumoService.obtenerBloqueado` + validación de `activo` dentro del lock en `CompraService.registrar`.
- [x] 3.3 Usar `cervezaService.obtenerBloqueada` + validación de `activo` dentro del lock en `VentaService.registrar` (`GRANEL` y `BARRIL`).
- [x] 3.4 Agregar `findByIdForUpdate` en `RecetaRepository`, usarlo en `RecetaService` y bloquear la receta en `ProduccionService.preparar`.

## 4. Bugs de dominio y limpieza
- [x] 4.1 Implementar SPI `InsumoEnUsoProvider` (adapters en `compras`, `recetas`, `kardex`) y bloquear cambio de `unidadMedida` en `InsumoService.actualizar` si `stockActual > 0` o está en uso.
- [x] 4.2 Validar `cerveza.activo()` e insumos activos en `RecetaService` y `ProduccionService.previsualizar()`/`preparar()`.
- [x] 4.3 Aplicar política de inactivos en `AlertaService`/`InsumoService.cambiarEstado` y propagar `soloActivos` a `listarBarriles` en `StockService.obtenerStockGlobal`.
- [x] 4.4 Rechazar `litros != null` cuando `tipoVenta == BARRIL` en `VentaService.validarRequestBasico()`.
- [x] 4.5 Agregar `GET /api/barriles/embarrilados/{id}` en `BarrilController` y `@Max(10000)` en `EmbarrilarRequest.cantidadBarriles` y `VentaRequest.cantidadBarriles`.
- [x] 4.6 Preservar snapshot original (`stock_actual_momento`, `stock_minimo_momento`) en `AlertaStock.resolver(...)`.
- [x] 4.7 Eliminar sobrecarga muerta `BarrilService.devolverBarrilesLlenos(Long, CapacidadBarril, int)` y simplificar `InsumoStockModificadoEvent`.

## 5. Aislamiento modular y ArchUnit
- [x] 5.1 Eliminar llamadas duplicadas a `alertaService.evaluarInsumo(...)` en `CompraService` y `ProduccionService`.
- [x] 5.2 Refactorizar `KardexQueryRepository` / `KardexService` para eliminar `LEFT JOIN` a `insumos`, `cervezas` y `barriles_stock` usando `InsumoService`, `CervezaService` y SPI `KardexBarrilLookup`.
- [x] 5.3 Agregar `archunit-junit5` en `backend/pom.xml` y crear `ModularArchitectureTest`.

## 6. Tests y verificación final
- [x] 6.1 Actualizar tests existentes para autenticación HTTP Basic y agregar tests nuevos: `ArchUnit`, seguridad/CORS, `409 Conflict` duplicados case-insensitive, `unidadMedida` inmutable, `previsualizar` con cerveza inactiva, `litros` en `BARRIL`, `@Max(10000)`, snapshot de alerta, `GET /api/barriles/embarrilados/{id}` y TOCTOU.
- [x] 6.2 Ejecutar `cd backend && .\mvnw.cmd test` (y `-Ppostgres-integration` si PostgreSQL 17 está disponible).
- [x] 6.3 Sincronizar (`openspec-sync-specs`) y archivar (`openspec-archive-change`) el cambio `14-hardening-seguridad-dominio-bd`.
