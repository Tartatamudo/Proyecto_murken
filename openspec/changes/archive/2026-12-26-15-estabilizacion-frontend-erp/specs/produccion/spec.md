# Spec Delta — `produccion`

## ADDED Requirements

### Requirement: Contrato único, ProblemDetail tipado y navegación reactiva en Producción
El tipo `Produccion` SHALL usar únicamente `stockCervezaResultante`, `produccion/store.ts` SHALL consumir `ProblemDetail` tipado con `faltantes` sin casts y limpiar `error` al iniciar `previsualizar`/`fetchHistorial`, y `ProduccionView.vue` SHALL observar `route.query.recetaId` y sincronizar filtros al remontar.

#### Scenario: Cambio de query param recetaId estando ya en Producción
- **WHEN** el usuario navega a `/produccion?recetaId=<otroId>` sin desmontar la vista
- **THEN** `ProduccionView.vue` detecta el cambio mediante `watch` y ejecuta la previsualización de la nueva receta
