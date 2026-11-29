# Tasks — Módulo `dashboard`

## 1. Backend (`com.murken.erp.dashboard`)

- [ ] 1.1 Crear `DashboardResponse` DTO en `com.murken.erp.dashboard.dto` con `totalAlertasActivas`, `alertasActivas`, `saldos` y `operacionesRecientes`, verificando compilación Maven.
- [ ] 1.2 Implementar `DashboardService` (`@Transactional(readOnly = true)`) invocando `AlertaService`, `StockService` y `KardexService` con límite acotado (`1..50`), verificando aislamiento en tests unitarios.
- [ ] 1.3 Implementar `DashboardController` (`GET /api/dashboard`) y verificar estructura de respuesta y límite de operaciones con `MockMvc`.

## 2. Frontend (`frontend/src/modules/dashboard`)

- [ ] 2.1 Crear `types.ts` y `api.ts` para `GET /api/dashboard` vía `src/api/client.ts`, verificando `npm run type-check`.
- [ ] 2.2 Crear store Pinia `useDashboardStore` sincronizando también `useAlertasStore`, verificando tests unitarios del store.
- [ ] 2.3 Implementar `DashboardView.vue` (avisos activos, saldos globales de insumos/granel/barriles y operaciones recientes), asignarla a `/` en `router/index.ts` y mantener indicador de salud backend en `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [ ] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de toda la suite backend.
- [ ] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento integral de los 11 módulos contra `openspec/specs/dashboard/spec.md` y `AGENTS.md`.
