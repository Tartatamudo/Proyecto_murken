# Proposal: Hardening de Integridad Transaccional, Concurrencia y Validación Comercial

## Why

La auditoría técnica integral realizada sobre los 11 módulos del ERP detectó riesgos puntuales de integridad bajo concurrencia real en PostgreSQL 17: sobrescritura de saldos al editar o cambiar estado de catálogos sin bloqueo pesimista, una restricción `CHECK` en `alertas_stock` que no exige explícitamente `activa_insumo_id IS NOT NULL` cuando `estado = 'ACTIVA'`, lecturas consolidadas de `Stock` y `Dashboard` sin aislamiento de instantánea única (`REPEATABLE READ`), ausencia de validación backend para totales comerciales en `Compras` y `Ventas`, y falta de pruebas de concurrencia ejecutadas directamente contra PostgreSQL 17.

Resolver estos cinco puntos ahora asegura la consistencia exacta entre los saldos globales (`insumos`, `cervezas`, `barriles_stock`), la bitácora inmutable de `Kardex` y las alertas activas incluso ante transacciones simultáneas reales.

## What Changes

- **Bloqueo pesimista en edición y cambio de estado de catálogos (`insumos` y `cervezas`)**: `InsumoService.actualizar`, `InsumoService.cambiarEstado`, `CervezaService.actualizar` y `CervezaService.cambiarEstado` adquirirán bloqueo `FOR UPDATE` (`findByIdForUpdate`) antes de modificar metadatos o estado, evitando la pérdida de actualizaciones concurrentes de stock.
- **Endurecimiento SQL de unicidad de alertas activas (`alertas`)**: agregar una nueva migración Flyway `V3__hardening_alertas_check.sql` (sin alterar `V2__core_schema.sql`) que recree `chk_alertas_estado` exigiendo explícitamente `activa_insumo_id IS NOT NULL` junto a `activa_insumo_id = insumo_id` en la rama `estado = 'ACTIVA'`.
- **Consistencia de instantánea única (`stock` y `dashboard`)**: anotar `StockService` y `DashboardService` con `@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)` para que una sola consulta consolidada refleje una instantánea MVCC consistente entre inventarios, alertas y Kardex.
- **Validación backend de totales comerciales (`compras` y `ventas`)**: exigir que `costoTotal` en `POST /api/compras` y `precioTotal` en `POST /api/ventas` coincidan con `cantidad × precio/costo unitario` redondeado con `RoundingMode.HALF_UP` a 2 decimales y tolerancia máxima de `±0.01`, devolviendo HTTP `400 Bad Request` (`ProblemDetail`) cuando difieran.
- **Suite de pruebas de concurrencia e integridad en PostgreSQL 17**: incorporar pruebas deterministas con transacciones concurrentes reales sobre PostgreSQL 17 (perfil/bandera dedicada, manteniendo ejecutable la suite rápida en H2) que verifiquen catálogos concurrentes, restricción `chk_alertas_estado`, preparación en bloque, embarrilado, ventas, doble anulación y lectura `REPEATABLE_READ`.
- **Confirmación de alcance cerrado**: este cambio opera exclusivamente sobre los módulos permitidos `insumos`, `cervezas`, `alertas`, `compras`, `ventas`, `stock` y `dashboard` (junto con `produccion`, `barriles` y `kardex` en las pruebas integrales de concurrencia) y **no** introduce locales/sucursales, bodegas múltiples, lotes, botellas, latas, barriles vacíos, préstamos, devoluciones ni órdenes de producción.

## Capabilities

### New Capabilities

- *(Ninguna — todas las capacidades afectadas ya existen bajo `openspec/specs/`)*

### Modified Capabilities

- `insumos`: Coordinar `actualizar` y `cambiarEstado` con bloqueo pesimista `FOR UPDATE` sobre `insumos` para impedir pérdida de stock ante operaciones concurrentes.
- `cervezas`: Coordinar `actualizar` y `cambiarEstado` con bloqueo pesimista `FOR UPDATE` sobre `cervezas` para impedir pérdida de litros ante operaciones concurrentes.
- `alertas`: Exigir explícitamente `activa_insumo_id IS NOT NULL` en el constraint SQL `chk_alertas_estado` para garantizar en base de datos la unicidad de alerta `ACTIVA` por insumo.
- `compras`: Validar en servidor que `costoTotal` corresponda a `cantidad × costoUnitario` (`HALF_UP`, tolerancia `±0.01`) al registrar compras.
- `ventas`: Validar en servidor que `precioTotal` corresponda a `litros × precioUnitario` (`GRANEL`) o `cantidadBarriles × precioUnitario` (`BARRIL`) (`HALF_UP`, tolerancia `±0.01`) al registrar ventas.
- `stock`: Garantizar lectura en instantánea única (`Isolation.REPEATABLE_READ`) al consolidar insumos, cervezas a granel y barriles llenos.
- `dashboard`: Garantizar lectura en instantánea única (`Isolation.REPEATABLE_READ`) al consolidar alertas activas, saldos globales y operaciones recientes.

## Impact

- **Backend**: `com.murken.erp.insumos.service`, `com.murken.erp.cervezas.service`, `com.murken.erp.compras.{service,web}`, `com.murken.erp.ventas.{service,web}`, `com.murken.erp.stock.service`, `com.murken.erp.dashboard.service`.
- **Migraciones Flyway**: nueva migración `backend/src/main/resources/db/migration/V3__hardening_alertas_check.sql` (sin modificar `V1__init.sql` ni `V2__core_schema.sql`).
- **Tests**: ampliación de unit/MockMvc tests existentes y nueva suite de concurrencia real en PostgreSQL 17 (`backend/src/test/java/com/murken/erp/`).
- **Frontend**: sin cambios en UI (los formularios de `Compras` y `Ventas` ya asisten el cálculo `cantidad × unitario`).
