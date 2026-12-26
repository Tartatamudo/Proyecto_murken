# Tasks — Módulo `kardex`

## 1. Backend (`com.murken.erp.kardex`)

- [x] 1.1 Crear enums `ItemTipoKardex`, `TipoMovimientoKardex`, `OrigenMovimientoKardex` y entidad JPA inmutable `KardexMovimiento` mapeada a `kardex_movimientos`, verificando validación Hibernate en `mvn test`.
- [x] 1.2 Implementar `KardexRepository` interno con soporte de filtros dinámicos paginados ordenados por `(fecha DESC, id DESC)`, verificando consultas para `INSUMO`, `CERVEZA` y `BARRIL`.
- [x] 1.3 Implementar `KardexService` exponiendo `registrarEntradaInsumo`, `registrarSalidaInsumo`, `registrarEntradaCerveza`, `registrarSalidaCerveza`, `registrarEntradaBarril`, `registrarSalidaBarril` y `listarRecientes`, verificando mediante tests unitarios el constraint XOR y saldos resultantes.
- [x] 1.4 Implementar `KardexController` (`GET /api/kardex` paginado) y DTOs de respuesta, verificando filtros y paginación con `MockMvc`.

## 2. Frontend (`frontend/src/modules/kardex`)

- [x] 2.1 Crear `types.ts` y `api.ts` para consumir `GET /api/kardex` paginado vía `src/api/client.ts`, verificando `npm run type-check`.
- [x] 2.2 Crear store Pinia `useKardexStore` en `store.ts` gestionando filtros, página actual y carga, verificando pruebas unitarias del store.
- [x] 2.3 Implementar `KardexView.vue` (tabla paginada y barra de filtros por ítem, entrada/salida, origen y fechas) y registrar ruta `/kardex` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [x] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `kardex`.
- [x] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/kardex/spec.md`.
