# Design: Hardening de Integridad Transaccional, Concurrencia y Validación Comercial

## Context

Ver `proposal.md` para la motivación de los cinco puntos de endurecimiento y los delta specs asociados. El ERP ya cumple funcionalmente los 11 módulos permitidos en H2, pero requiere blindaje contra condiciones de carrera reales en PostgreSQL 17, cierre formal de un resquicio `NULL` en SQL y validación aritmética backend en compras y ventas.

## Goals / Non-Goals

**Goals:**
- Eliminar el riesgo de *lost update* al editar metadatos o estados en `insumos` y `cervezas` mediante `findByIdForUpdate(id)`.
- Endurecer `chk_alertas_estado` con una migración Flyway aditiva (`V3__hardening_alertas_check.sql`) sin tocar `V2__core_schema.sql`.
- Asegurar instantánea MVCC única en `StockService` y `DashboardService` usando `Isolation.REPEATABLE_READ`.
- Validar en `CompraService` y `VentaService` que `total ≈ cantidad × unitario` (`HALF_UP` a 2 decimales, tolerancia `±0.01`), entregando errores `400 ProblemDetail` con detalle por campo.
- Incorporar una suite de pruebas de concurrencia e integridad real sobre PostgreSQL 17.

**Non-Goals:**
- No agregar columnas `@Version` ni cambiar contratos REST existentes de respuesta exitosa.
- No introducir descuentos ni totales manuales arbitrarios en Compras/Ventas (se mantiene la regla aprobada `total = cantidad × unitario`).
- No alterar los 9 módulos restantes fuera del scope de este cambio ni introducir entidades/funcionalidades excluidas.

## Decisions

1. **Bloqueo pesimista `FOR UPDATE` en catálogos en vez de `@Version` optimista**:
   - *Racional*: todos los movimientos de stock en `InsumoService` y `CervezaService` ya adquieren `LockModeType.PESSIMISTIC_WRITE` (`findByIdForUpdate`). Reutilizar exactamente el mismo bloqueo en `actualizar` y `cambiarEstado` serializa edición y movimiento de stock sin requerir nueva columna de versión ni exponer `409 OptimisticLock` extra para ediciones administrativas.
   - *Alternativa descartada*: agregar `@Version` en `Insumo` y `Cerveza`, lo cual provocaría rechazos innecesarios cuando un usuario edita el nombre o mínimo mientras ocurre una compra.

2. **Migración Flyway `V3__hardening_alertas_check.sql` en lugar de editar `V2__core_schema.sql`**:
   - *Racional*: `V2__core_schema.sql` ya fue aplicada en la base de datos viva (`murken_erp`); modificarla rompería el checksum de Flyway. `V3` ejecuta `ALTER TABLE alertas_stock DROP CONSTRAINT chk_alertas_estado;` y vuelve a crearla exigiendo `estado = 'ACTIVA' AND activa_insumo_id IS NOT NULL AND activa_insumo_id = insumo_id AND resuelta_en IS NULL`.

3. **Aislamiento `Isolation.REPEATABLE_READ` en lecturas consolidadas**:
   - *Racional*: en PostgreSQL 17, `REPEATABLE READ` con `readOnly = true` abre un único snapshot MVCC al inicio de la primera sentencia SQL y no adquiere bloqueos de escritura, garantizando coherencia entre `alertasActivas`, `saldos` (`insumos`, `cervezas`, `barriles`) y `operacionesRecientes` con costo despreciable.
   - *Nota de propagación*: `StockService` y `DashboardService` tienen `@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)`. En Spring + Hibernate/PostgreSQL, una vez iniciada la transacción `REPEATABLE_READ` en el servicio raíz, los servicios internos invocados participan en la misma transacción `REQUIRED` conservando el mismo snapshot.

4. **Validación aritmética de totales comerciales (`±0.01`, `HALF_UP`)**:
   - En `CompraService.registrar`: `expected = request.cantidad().multiply(request.costoUnitario()).setScale(2, RoundingMode.HALF_UP)`. Se compara `request.costoTotal().setScale(2, RoundingMode.HALF_UP).subtract(expected).abs().compareTo(new BigDecimal("0.01")) <= 0`. Si falla, se lanza una excepción de validación mapeada a HTTP `400 Bad Request` (`ProblemDetail` con propiedad `errors: { costoTotal: ... }`) en `CompraExceptionHandler`.
   - En `VentaService.registrar`:
     - `GRANEL`: `expected = request.litros().setScale(3, RoundingMode.HALF_UP).multiply(request.precioUnitario()).setScale(2, RoundingMode.HALF_UP)`.
     - `BARRIL`: `expected = BigDecimal.valueOf(request.cantidadBarriles()).multiply(request.precioUnitario()).setScale(2, RoundingMode.HALF_UP)`.
     - Misma tolerancia `±0.01` y respuesta HTTP `400 Bad Request` (`ProblemDetail` con `errors: { precioTotal: ... }`) en `VentaExceptionHandler`.

5. **Estrategia de pruebas en PostgreSQL 17 real sin romper ejecución en H2**:
   - Las pruebas unitarias y `MockMvc` existentes continúan corriendo rápido en H2 con `.\mvnw.cmd test`.
   - Las pruebas de concurrencia real en PostgreSQL 17 se etiquetan con `@Tag("postgres-integration")` (o condición dedicada con conexión configurable vía `PG_TEST_URL`/`PG_TEST_USER`/`PG_TEST_PASSWORD`, por defecto apuntando a una BD de test aislada `murken_erp_test` en `localhost:5432` para nunca borrar datos de desarrollo en `murken_erp`), y se ejecutan explícitamente contra el contenedor Docker PostgreSQL 17 para verificar `FOR UPDATE`, `chk_alertas_estado`, `REPEATABLE READ` y doble anulación/consumo simultáneo con `ExecutorService` + `CountDownLatch`.

## Risks / Trade-offs

- **Posibles tests existentes en `Compra*Test` o `Venta*Test` con totales arbitrarios** → Al implementar la validación de `costoTotal`/`precioTotal`, revisar y ajustar cualquier payload de prueba existente cuyo total no corresponda a `cantidad × unitario` para que siga las reglas reales del negocio, añadiendo además tests explícitos de rechazo `400`.
- **Diferencia entre H2 y PostgreSQL en `ALTER TABLE ... DROP CONSTRAINT` o `REPEATABLE READ`** → Validar `V3__hardening_alertas_check.sql` tanto en H2 (`mvn test`) como en PostgreSQL 17 real (Docker) antes de aprobar el cambio.
