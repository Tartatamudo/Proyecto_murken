# Tasks — Módulo `alertas`

## 1. Backend (`com.murken.erp.alertas`)

- [x] 1.1 Crear enum `EstadoAlerta` (`ACTIVA`, `RESUELTA`) y entidad JPA `AlertaStock` mapeada a `alertas_stock` con `activa_insumo_id`, verificando validación Hibernate en `mvn test`.
- [x] 1.2 Implementar `AlertaRepository` interno para consultar por estado y localizar la alerta activa de un `insumoId`, verificando compatibilidad H2/PostgreSQL.
- [x] 1.3 Implementar `AlertaService` (`evaluarInsumo`, `listarPorEstado`, `listarActivas`, `contarActivas`) y conectar el listener/evaluación síncrona desde `insumos` dentro de la misma transacción, verificando activación en `<= mínimo`, idempotencia y resolución en `> mínimo`.
- [x] 1.4 Implementar `AlertaController` (`GET /api/alertas?estado=`, `GET /api/alertas/resumen`) y verificar respuestas `200` con `MockMvc`.

## 2. Frontend (`frontend/src/modules/alertas`)

- [x] 2.1 Crear `types.ts` y `api.ts` para `/api/alertas` y `/api/alertas/resumen` vía `src/api/client.ts`, verificando `npm run type-check`.
- [x] 2.2 Implementar store Pinia `useAlertasStore` (`alertas`, `totalActivas`, `cargarAlertas`, `refrescarResumen`) e integrar el badge global en `App.vue`, verificando tests del store.
- [x] 2.3 Implementar `AlertasView.vue` (filtro `ACTIVA` / `RESUELTA` / `TODAS` y tabla detalle) y registrar ruta `/alertas` en `router/index.ts`, verificando tests en Vitest.

## 3. Verificación y QA

- [x] 3.1 Ejecutar `cd backend && .\mvnw.cmd test` y confirmar paso completo de las pruebas de `alertas`.
- [x] 3.2 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y auditar cumplimiento de `openspec/specs/alertas/spec.md`.
