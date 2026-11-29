# Tasks — Módulo `insumos`

## 1. Backend (`com.murken.erp.insumos`)

- [ ] 1.1 Crear enum cerrado `UnidadMedida` (`kg`, `g`, `L`, `mL`, `unidad`) y entidad JPA `Insumo` mapeada a la tabla `insumos` de `V2__core_schema.sql`, verificando que `mvn test` pase validación de esquema Hibernate (`ddl-auto: validate`).
- [ ] 1.2 Crear `InsumoRepository` package-private/interno con consulta filtrable por `activo`/`nombre` y método de lectura con `LockModeType.PESSIMISTIC_WRITE`, verificando compilación sin exposición fuera del paquete.
- [ ] 1.3 Implementar `InsumoService` (`@Transactional`) con creación en saldo `0`, actualización de metadatos, cambio de estado y métodos públicos `aumentarStock`/`descontarStock`, verificando con tests unitarios que rechaza nombres duplicados y descuentos con saldo insuficiente.
- [ ] 1.4 Implementar `InsumoController` (`/api/insumos`: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `PATCH /{id}/estado`) y DTOs con Bean Validation, verificando con pruebas `MockMvc` (`201`, `200`, `400`, `404`, `409`).

## 2. Frontend (`frontend/src/modules/insumos`)

- [ ] 2.1 Crear tipos en `types.ts` y cliente API en `api.ts` usando `src/api/client.ts` para todos los endpoints de `/api/insumos`, verificando `npm run type-check` sin errores.
- [ ] 2.2 Crear store Pinia `useInsumosStore` en `store.ts` para listar, filtrar, crear, editar y cambiar estado de insumos manejando errores `ProblemDetail`, verificando pruebas unitarias del store.
- [ ] 2.3 Implementar `InsumosView.vue` (con buscador, filtro de activos, badge `enAlerta`, selector cerrado de `unidadMedida` y formulario sin edición de stock) y registrar ruta `/insumos` en `router/index.ts` y navegación en `App.vue`, verificando tests de componente en Vitest.

## 3. Verificación y QA

- [ ] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar que todas las pruebas de `insumos` y del proyecto pasan sin errores.
- [ ] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar aislamiento modular y ausencia de alcance excluido contra `openspec/specs/insumos/spec.md`.
