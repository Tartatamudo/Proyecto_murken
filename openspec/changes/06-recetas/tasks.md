# Tasks — Módulo `recetas`

## 1. Backend (`com.murken.erp.recetas`)

- [ ] 1.1 Crear entidades JPA `Receta` y `RecetaInsumo` mapeadas a `recetas` y `receta_insumos`, verificando validación Hibernate en `mvn test`.
- [ ] 1.2 Crear `RecetaRepository` interno con carga optimizada de ingredientes (`@EntityGraph` o join fetch) para evitar consultas N+1, verificando pruebas de repositorio.
- [ ] 1.3 Implementar `RecetaService` (`@Transactional`) validando cerveza/insumos vía servicios públicos, rechazando listas vacías o duplicadas y exponiendo `obtenerRecetaParaProduccion`, verificando con tests unitarios.
- [ ] 1.4 Implementar `RecetaController` (`/api/recetas`: `GET`, `GET /{id}`, `POST`, `PUT`, `PATCH /{id}/estado`) y DTOs validados, verificando respuestas `201`, `200`, `400`, `404` y `409` en `MockMvc`.

## 2. Frontend (`frontend/src/modules/recetas`)

- [ ] 2.1 Crear `types.ts` y `api.ts` para `/api/recetas` vía `src/api/client.ts`, verificando `npm run type-check`.
- [ ] 2.2 Crear store Pinia `useRecetasStore` con alta, edición, cambio de estado y filtros, verificando pruebas unitarias del store.
- [ ] 2.3 Implementar `RecetasView.vue` (editor dinámico sin insumos duplicados, detalle de ingredientes y enlace a `/produccion`) y registrar ruta `/recetas` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [ ] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `recetas`.
- [ ] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/recetas/spec.md`.
