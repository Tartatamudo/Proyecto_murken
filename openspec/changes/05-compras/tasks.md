# Tasks — Módulo `compras`

## 1. Backend (`com.murken.erp.compras`)

- [ ] 1.1 Crear enum `EstadoCompra` (`ACTIVA`, `ANULADA`) y entidad JPA `Compra` mapeada a `compras`, verificando validación Hibernate en `mvn test`.
- [ ] 1.2 Crear `CompraRepository` interno con consulta filtrable por `insumoId`, `estado` y rango de fechas ordenada por `(fecha DESC, id DESC)`, verificando aislamiento modular.
- [ ] 1.3 Implementar `CompraService` (`@Transactional`) integrando `InsumoService`, `KardexService` y `AlertaService` para alta y anulación con validación de saldo suficiente, verificando con tests unitarios la atomicidad y el rechazo `409`.
- [ ] 1.4 Implementar `CompraController` (`/api/compras`: `GET`, `GET /{id}`, `POST`, `POST /{id}/anular`) y DTOs validados, verificando flujos exitosos y errores `400`/`404`/`409` en `MockMvc`.

## 2. Frontend (`frontend/src/modules/compras`)

- [ ] 2.1 Crear `types.ts` y `api.ts` para `/api/compras` vía `src/api/client.ts`, verificando `npm run type-check`.
- [ ] 2.2 Crear store Pinia `useComprasStore` con registro, filtros, anulación y refresco de `useAlertasStore`, verificando tests unitarios del store.
- [ ] 2.3 Implementar `ComprasView.vue` (cálculo asistido `costoUnitario` ↔ `costoTotal`, historial filtrable y diálogo de anulación con motivo) y registrar ruta `/compras` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [ ] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `compras` y consistencia Stock ↔ Kardex ↔ Alertas.
- [ ] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/compras/spec.md`.
