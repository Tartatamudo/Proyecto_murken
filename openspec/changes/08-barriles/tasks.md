# Tasks — Módulo `barriles`

## 1. Backend (`com.murken.erp.barriles`)

- [x] 1.1 Crear enums `CapacidadBarril` (`20`, `30`, `50`), `EstadoEmbarrilado` (`ACTIVO`, `ANULADO`) y entidades JPA `BarrilStock` y `Embarrilado`, verificando validación Hibernate en `mvn test`.
- [x] 1.2 Crear `BarrilStockRepository` (con `LockModeType.PESSIMISTIC_WRITE`) y `EmbarriladoRepository` internos con filtros por cerveza, estado y fechas, verificando aislamiento modular.
- [x] 1.3 Implementar `BarrilService` (`@Transactional`) integrando `CervezaService` y `KardexService` para embarrilar, anular embarrilado y exponer `descontarBarrilesLlenos`/`devolverBarrilesLlenos` hacia `ventas`, verificando atomicidad y rechazos `409` en tests unitarios.
- [x] 1.4 Implementar `BarrilController` (`/api/barriles`: `GET /stock`, `GET /embarrilados`, `POST /embarrilar`, `POST /embarrilados/{id}/anular`) y DTOs validados, verificando respuestas `201`, `200`, `400`, `404` y `409` en `MockMvc`.

## 2. Frontend (`frontend/src/modules/barriles`)

- [x] 2.1 Crear `types.ts` y `api.ts` para `/api/barriles` vía `src/api/client.ts`, verificando `npm run type-check`.
- [x] 2.2 Crear store Pinia `useBarrilesStore` para consultar stock de barriles llenos, embarrilar y anular manejando errores `409`, verificando tests unitarios.
- [x] 2.3 Implementar `BarrilesView.vue` (selector cerrado `20/30/50 L`, cálculo de litros requeridos vs. granel, tabla de stock y anulación con motivo) y registrar ruta `/barriles` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [x] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `barriles`.
- [x] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/barriles/spec.md`.
