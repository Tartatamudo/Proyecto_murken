# Spec Delta — `alertas`

## ADDED Requirements

### Requirement: Acción explícita de sincronización y refresco silencioso en Alertas
`alertas/store.ts` SHALL exponer `sincronizarDesdeDashboard` para actualizar `totalActivas` y `alertas`, SHALL evitar contaminar `alertasStore.error` si falla `refrescarResumen()`, y `alertas/api.ts` SHALL construir query params mediante `URLSearchParams`.

#### Scenario: Fallo de refrescarResumen no ensucia la vista de alertas
- **WHEN** `refrescarResumen()` falla por un error temporal de red
- **THEN** `alertasStore.error` permanece intacto sin mostrar un banner erróneo en `/alertas`
