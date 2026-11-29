# Tasks — Módulo `ventas`

## 1. Backend (`com.murken.erp.ventas`)

- [ ] 1.1 Crear enums `TipoVenta` (`GRANEL`, `BARRIL`), `EstadoVenta` (`ACTIVA`, `ANULADA`) y entidad JPA `Venta` mapeada a `ventas`, verificando validación Hibernate en `mvn test`.
- [ ] 1.2 Crear `VentaRepository` interno con filtros por `cervezaId`, `tipoVenta`, `estado` y fechas ordenado por `(fecha DESC, id DESC)`, verificando aislamiento modular.
- [ ] 1.3 Implementar `VentaService` (`@Transactional`) integrando `CervezaService`, `BarrilService` y `KardexService` para alta y anulación en ambas modalidades, verificando con tests unitarios el rechazo `409` por saldo insuficiente y las devoluciones al anular.
- [ ] 1.4 Implementar `VentaController` (`/api/ventas`: `GET`, `GET /{id}`, `POST`, `POST /{id}/anular`) y DTOs validados, verificando flujos `GRANEL` y `BARRIL` en `MockMvc`.

## 2. Frontend (`frontend/src/modules/ventas`)

- [ ] 2.1 Crear `types.ts` y `api.ts` para `/api/ventas` vía `src/api/client.ts`, verificando `npm run type-check`.
- [ ] 2.2 Crear store Pinia `useVentasStore` con registro, filtros, anulación y captura de `409`, verificando tests unitarios del store.
- [ ] 2.3 Implementar `VentasView.vue` (selector `GRANEL` / `BARRIL`, capacidad cerrada `20/30/50 L`, cálculo asistido `precioUnitario` ↔ `precioTotal`, historial y anulación) y registrar ruta `/ventas` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [ ] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `ventas`.
- [ ] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/ventas/spec.md`.
