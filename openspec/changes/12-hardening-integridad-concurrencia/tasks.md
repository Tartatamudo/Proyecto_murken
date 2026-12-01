# Tasks — Hardening de Integridad Transaccional y Concurrencia (`12-hardening-integridad-concurrencia`)

## 1. Migración SQL y Bloqueo Pesimista de Catálogos (`alertas`, `insumos`, `cervezas`)

- [x] 1.1 Crear migración Flyway `backend/src/main/resources/db/migration/V3__hardening_alertas_check.sql` (sin modificar `V2__core_schema.sql`) recreando `chk_alertas_estado` con `activa_insumo_id IS NOT NULL` en la rama `estado = 'ACTIVA'`, verificando arranque y validación de esquema con `.\mvnw.cmd test`.
- [x] 1.2 Actualizar `InsumoService.actualizar` y `InsumoService.cambiarEstado` para adquirir `findByIdForUpdate(id)`, verificando con `InsumoServiceTest` e `InsumoControllerTest` la invocación del bloqueo y la conservación de `stockActual`.
- [x] 1.3 Actualizar `CervezaService.actualizar` y `CervezaService.cambiarEstado` para adquirir `findByIdForUpdate(id)`, verificando con `CervezaServiceTest` y `CervezaControllerTest` la invocación del bloqueo y la conservación de `stockLitros`.

## 2. Aislamiento `REPEATABLE_READ` y Validación de Totales Comerciales (`stock`, `dashboard`, `compras`, `ventas`)

- [x] 2.1 Configurar `@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)` en `StockService` y `DashboardService`, verificando que sus suites unitarias y `MockMvc` continúen pasando sin regresiones.
- [x] 2.2 Validar en `CompraService.registrar` que `costoTotal` coincida con `cantidad × costoUnitario` (`RoundingMode.HALF_UP` a 2 decimales, tolerancia `±0.01`), exponiendo HTTP `400 Bad Request` (`ProblemDetail` con `errors.costoTotal`) en `CompraExceptionHandler` y verificando rechazo y casos límite en `CompraServiceTest` y `CompraControllerTest`.
- [x] 2.3 Validar en `VentaService.registrar` que `precioTotal` coincida con `litros × precioUnitario` (`GRANEL`) o `cantidadBarriles × precioUnitario` (`BARRIL`) (`RoundingMode.HALF_UP` a 2 decimales, tolerancia `±0.01`), exponiendo HTTP `400 Bad Request` (`ProblemDetail` con `errors.precioTotal`) en `VentaExceptionHandler` y verificando rechazo y casos límite en `VentaServiceTest` y `VentaControllerTest`.

## 3. Suite de Concurrencia e Integridad Real en PostgreSQL 17

- [x] 3.1 Implementar suite de pruebas de integración real contra PostgreSQL 17 (BD de test aislada, `@Tag("postgres-integration")`) cubriendo rechazo SQL de alerta `ACTIVA` con `activa_insumo_id = NULL` y doble alerta activa, edición concurrente vs. movimiento de stock en `Insumo` y `Cerveza`, concurrencia en `ProduccionService.preparar`, `BarrilService.embarrilar`, `VentaService.registrar` y doble anulación simultánea, e instantánea `REPEATABLE_READ` en `StockService` y `DashboardService`, verificando paso completo contra PostgreSQL 17.

## 4. Verificación Integral y QA (Frontend sin cambios)

- [x] 4.1 Ejecutar `cd backend && .\mvnw.cmd test` (H2), la suite `@Tag("postgres-integration")` contra PostgreSQL 17 real, y `cd frontend && npm run type-check && npx vitest run && npm run build`, verificando cumplimiento completo de `openspec/changes/12-hardening-integridad-concurrencia/` y `AGENTS.md`.
