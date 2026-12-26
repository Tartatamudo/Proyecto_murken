# Spec Delta — `compras`

## ADDED Requirements

### Requirement: Fechas locales Chile, filtros sincronizados y cálculo bidireccional en Compras
`compras/store.ts` SHALL evaluar `matchesCurrentFilter` usando fecha local `America/Santiago` (nunca `.slice(0, 10)` sobre UTC), `ComprasView.vue` SHALL sincronizar sus filtros con `store.filters` al remontar, aplicar `if (store.saving) return`, resolver cálculo bidireccional al ingresar `costoTotal` antes que `cantidad` y usar el modal de anulación accesible compartido.

#### Scenario: Compra tardía en UTC comparada contra filtro local Chile
- **WHEN** una compra tiene timestamp UTC del día siguiente pero corresponde al día actual en `America/Santiago`
- **THEN** `matchesCurrentFilter` la clasifica con su fecha local en `America/Santiago`
