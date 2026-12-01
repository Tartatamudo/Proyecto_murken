# Tasks — Módulo `produccion`

## 1. Backend (`com.murken.erp.produccion`)

- [x] 1.1 Crear entidades JPA `Produccion` y `ProduccionInsumo` mapeadas a `producciones` y `produccion_insumos`, verificando validación Hibernate en `mvn test`.
- [x] 1.2 Crear `ProduccionRepository` interno con filtros por `recetaId`, `cervezaId` y fechas ordenado por `(fecha DESC, id DESC)`, verificando aislamiento modular.
- [x] 1.3 Implementar `InsumosInsuficientesException` (capturada en `GlobalExceptionHandler` o handler local como HTTP `409` con `faltantes[]`) y `ProduccionService` (`@Transactional`) con bloqueo ordenado por `insumoId`, validación en bloque, descuento de insumos, suma de litros a granel, Kardex y alertas, verificando mediante tests que ningún saldo ni Kardex cambia si falta cualquier insumo.
- [x] 1.4 Implementar `ProduccionController` (`/api/producciones`: `GET`, `GET /{id}`, `GET /previsualizar/{recetaId}`, `POST /preparar`), verificando flujos `201`, `200`, `404` y `409` con lista exacta de faltantes en `MockMvc`.

## 2. Frontend (`frontend/src/modules/produccion`)

- [x] 2.1 Crear `types.ts` y `api.ts` para `/api/producciones` vía `src/api/client.ts`, verificando `npm run type-check`.
- [x] 2.2 Crear store Pinia `useProduccionStore` con previsualización, acción `preparar`, captura de `faltantes[]` desde `ApiError` y refresco de `useAlertasStore`, verificando tests unitarios.
- [x] 2.3 Implementar `ProduccionView.vue` (recetas activas, botón «Preparar», tabla de faltantes en `409` e historial de preparaciones) y registrar ruta `/produccion` en `router/index.ts` y `App.vue`, verificando tests en Vitest.

## 3. Verificación y QA

- [x] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de todas las pruebas de atomicidad de `produccion`.
- [x] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/produccion/spec.md`.
