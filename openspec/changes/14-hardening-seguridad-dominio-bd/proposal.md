# Proposal

## Why

La auditoría técnica del backend de **Murken ERP** detectó brechas críticas en integridad de base de datos, seguridad base, condiciones de carrera (TOCTOU), consistencia de reglas de dominio sobre entidades inactivas y aislamiento modular SQL/Java. Esta Etapa 1 endurece los 11 módulos existentes antes de seguir evolucionando el producto.

Se confirma explícitamente que este cambio opera exclusivamente dentro de los **11 módulos permitidos** (`insumos`, `cervezas`, `compras`, `ventas`, `recetas`, `produccion`, `barriles`, `stock`, `kardex`, `alertas`, `dashboard`) y **no introduce** locales/sucursales, bodegas, lotes, botellas/latas, barriles vacíos/préstamos/devoluciones ni órdenes de producción.

## What Changes

1. **Migración Flyway `V4__integridad_indices_y_auditoria.sql`** (sin modificar `V1`–`V3`; compatible con PostgreSQL 17 y H2 en modo PostgreSQL):
   - Índices únicos insensibles a mayúsculas/minúsculas `UNIQUE (LOWER(nombre))` en `insumos`, `cervezas` y `recetas`.
   - Índices en las 8 columnas FK sin índice: `compras.insumo_id`, `ventas.cerveza_id`, `ventas.barril_stock_id`, `embarrilados.cerveza_id`, `recetas.cerveza_id`, `producciones.receta_id`, `producciones.cerveza_id` y `alertas_stock.insumo_id`.
   - Restricción `UNIQUE (produccion_id, insumo_id)` en `produccion_insumos`.
   - Restricciones `CHECK (stock_actual_momento >= 0)` y `CHECK (stock_minimo_momento >= 0)` en `alertas_stock`.
   - Columna `version` en `recetas` para bloqueo optimista (`@Version`).
   - Columnas de trazabilidad de actor (`created_by`, `anulado_por`) en `compras`, `ventas` y `embarrilados`, y `created_by` en `producciones`.
2. **Seguridad base y CORS**:
   - **BREAKING**: Integrar Spring Security (HTTP Basic stateless) protegiendo `/api/**` y dejando `/api/health`, `/actuator/health` y peticiones `OPTIONS` públicos.
   - Eliminar el fallback de contraseña `murken_dev` en `application.yml` y mover los defaults de desarrollo local a `application-local.yml`.
   - Corregir `shared/CorsConfig.java`: aplicar `.trim()` a cada origen tras `split(",")` y retirar `DELETE` de los métodos permitidos al no existir endpoints `DELETE`.
3. **Cierre de condiciones de carrera (TOCTOU), locks e inyección**:
   - `CompraService.registrar`: adquirir lock mediante `insumoService.obtenerBloqueado(id)` y validar `activo` dentro del lock.
   - `VentaService.registrar`: bloquear `cerveza` y validar `activo` dentro del lock tanto en `GRANEL` como en `BARRIL`.
   - `Receta` / `RecetaService` / `ProduccionService`: agregar `@Version` y `findByIdForUpdate` para prevenir *lost updates* y preparación de recetas desactivadas o modificadas en vuelo.
   - Mapear `DataIntegrityViolationException` en `GlobalExceptionHandler` a `409 Conflict` (`ProblemDetail` RFC 7807).
   - Reemplazar `@PersistenceContext` en campo por constructor injection de `EntityManager` en `InsumoService` y `CervezaService`.
4. **Bugs de dominio y limpieza**:
   - Bloquear cambio de `unidadMedida` en `InsumoService.actualizar` si `stockActual > 0` o si el insumo tiene historial en `compras`, `recetas` o `kardex` (vía SPI `InsumoEnUsoProvider` sin ciclos).
   - Validar `cerveza.activo()` e insumos activos en `ProduccionService.previsualizar()` y `preparar()`, y en `RecetaService` al crear/actualizar.
   - Política consistente de inactivos: `InsumoService.cambiarEstado` resuelve alertas activas al desactivar y reevalúa al reactivar; `AlertaService` no crea alertas para insumos inactivos; `StockService.obtenerStockGlobal` propaga `soloActivos` a `listarBarriles`.
   - Rechazar `litros != null` cuando `tipoVenta == BARRIL` en `VentaService.validarRequestBasico()`.
   - Exponer `GET /api/barriles/embarrilados/{id}` en `BarrilController` para respaldar el header `Location` de `201 Created`.
   - Agregar `@Max(10000)` en `EmbarrilarRequest.cantidadBarriles` y `VentaRequest.cantidadBarriles`.
   - Preservar el snapshot original (`stock_actual_momento`, `stock_minimo_momento`) al resolver alertas en `AlertaStock.resolver(...)`.
   - Eliminar código muerto: sobrecarga no usada `BarrilService.devolverBarrilesLlenos(Long, CapacidadBarril, int)` y campos no utilizados en `InsumoStockModificadoEvent`.
5. **Aislamiento modular y `ArchUnit`**:
   - Eliminar llamadas duplicadas a `alertaService.evaluarInsumo(...)` en `CompraService` y `ProduccionService` (ya se disparan vía `InsumoStockModificadoEvent`).
   - Eliminar `LEFT JOIN` directo a `insumos`, `cervezas` y `barriles_stock` en `KardexQueryRepository`, consultando solo `kardex_movimientos` y enriqueciendo/filtrando vía `InsumoService`, `CervezaService` y SPI `KardexBarrilLookup` (implementado en `barriles`).
   - Agregar `archunit-junit5` y `ModularArchitectureTest` validando cero imports de repositorios/entidades internas entre módulos y cero dependencias circulares.

## Capabilities

### New Capabilities
<!-- Ninguna: este cambio endurece exclusivamente los 11 módulos existentes. -->

### Modified Capabilities
- `insumos`: unicidad case-insensitive en BD (`409 Conflict`), inmutabilidad de `unidadMedida` con stock o historial, y política de desactivación/reactivación frente a alertas.
- `cervezas`: unicidad case-insensitive en BD (`409 Conflict`).
- `recetas`: unicidad case-insensitive en BD, bloqueo optimista/pesimista y validación de cerveza e insumos activos.
- `compras`: validación de insumo activo dentro del lock pesimista, trazabilidad de actor (`created_by`, `anulado_por`) y evaluación de alertas exclusivamente vía evento.
- `ventas`: lock de cerveza y validación de `activo` en `GRANEL` y `BARRIL`, rechazo de `litros != null` en `BARRIL`, cota `@Max(10000)` en `cantidadBarriles` y trazabilidad de actor.
- `barriles`: endpoint `GET /api/barriles/embarrilados/{id}`, cota `@Max(10000)` en `cantidadBarriles` y trazabilidad de actor.
- `produccion`: bloqueo de receta en preparación, validación de cerveza e insumos activos en `previsualizar()` y `preparar()`, `UNIQUE (produccion_id, insumo_id)` y trazabilidad `created_by`.
- `alertas`: `CHECK >= 0` en valores de momento, preservación del snapshot original al resolver, resolución al desactivar insumo y exclusión de alertas nuevas para insumos inactivos.
- `stock`: propagación de `soloActivos` hacia el listado de barriles.
- `kardex`: aislamiento SQL estricto de `KardexQueryRepository` sin `LEFT JOIN` a tablas de otros módulos manteniendo contrato de filtros y paginación.
- `dashboard`: seguridad HTTP Basic en `/api/**` con `/api/health` público, CORS saneado sin `DELETE` y mapeo global de `DataIntegrityViolationException` a `409 Conflict`.

## Impact

- **Backend**: `pom.xml`, `application.yml`, `application-local.yml`, `src/test/resources/application.yml`, `V4__integridad_indices_y_auditoria.sql`, `shared/*`, y los 11 paquetes de módulos en `com.murken.erp.*`.
- **Tests**: nuevos tests de `ArchUnit`, seguridad HTTP/CORS, TOCTOU, duplicados case-insensitive (`409 Conflict`), inmutabilidad de `unidadMedida`, `previsualizar` con cerveza/insumo inactivo, `litros` en `BARRIL`, `@Max(10000)`, snapshot de alerta y `GET /api/barriles/embarrilados/{id}`.
- **Frontend**: sin modificaciones en esta etapa (el frontend deberá enviar credenciales al integrar autenticación posteriormente).
