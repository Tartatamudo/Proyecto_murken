# Tasks — Módulo `cervezas`

## 1. Backend (`com.murken.erp.cervezas`)

- [ ] 1.1 Crear entidad JPA `Cerveza` mapeada a `cervezas` de `V2__core_schema.sql`, verificando que `mvn test` pasa `ddl-auto: validate`.
- [ ] 1.2 Crear `CervezaRepository` interno con búsqueda filtrable por `activo`/`nombre` y lectura con `LockModeType.PESSIMISTIC_WRITE`, verificando aislamiento del paquete.
- [ ] 1.3 Implementar `CervezaService` (`@Transactional`) con alta en `0.000` litros, edición, cambio de estado y métodos públicos `aumentarStockLitros`/`descontarStockLitros`, verificando mediante tests unitarios el rechazo por nombre duplicado y saldo insuficiente.
- [ ] 1.4 Implementar `CervezaController` (`/api/cervezas`: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `PATCH /{id}/estado`) y DTOs validados, verificando respuestas `201`, `200`, `400`, `404` y `409` con `MockMvc`.

## 2. Frontend (`frontend/src/modules/cervezas`)

- [ ] 2.1 Crear `types.ts` y `api.ts` consumiendo `/api/cervezas` vía `src/api/client.ts`, verificando `npm run type-check`.
- [ ] 2.2 Crear store Pinia `useCervezasStore` en `store.ts` con manejo de errores `ProblemDetail` (`409` nombre duplicado), verificando pruebas unitarias del store.
- [ ] 2.3 Implementar `CervezasView.vue` (listado, buscador, filtro de activos, saldo a granel de solo lectura y formulario alta/edición) y registrar ruta `/cervezas` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [ ] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas del módulo.
- [ ] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/cervezas/spec.md`.
