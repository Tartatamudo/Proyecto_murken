# Tasks — Módulo `stock`

## 1. Backend (`com.murken.erp.stock`)

- [x] 1.1 Crear DTOs consolidados en `com.murken.erp.stock.dto` para insumos, cervezas a granel y barriles llenos, verificando compilación Maven.
- [x] 1.2 Implementar `StockService` (`@Transactional(readOnly = true)`) consultando únicamente `InsumoService`, `CervezaService` y `BarrilService`, verificando aislamiento mediante tests unitarios.
- [x] 1.3 Implementar `StockController` (`/api/stock`, `/api/stock/insumos`, `/api/stock/cervezas`, `/api/stock/barriles`) con soporte de filtros `soloEnAlerta`, `soloActivos`, `cervezaId`, `capacidadLitros` y `q`, verificando respuestas `200` en `MockMvc`.

## 2. Frontend (`frontend/src/modules/stock`)

- [x] 2.1 Crear `types.ts` y `api.ts` para `/api/stock` vía `src/api/client.ts`, verificando `npm run type-check`.
- [x] 2.2 Crear store Pinia `useStockStore` con filtros por alerta y búsqueda, verificando pruebas unitarias del store.
- [x] 2.3 Implementar `StockView.vue` (secciones de Insumos, Cervezas a granel y Barriles llenos `20/30/50 L`) y registrar ruta `/stock` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [x] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `stock`.
- [x] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/stock/spec.md`.
