# Spec Delta — `stock`

## ADDED Requirements

### Requirement: Filtros sincronizados y descarte out-of-order en Stock
`StockView.vue` SHALL sincronizar sus controles de filtro con `store.filters` al remontar, y `stock/store.ts` SHALL cancelar/descartar respuestas HTTP *out-of-order* mediante `AbortController` ante búsquedas rápidas.

#### Scenario: Búsqueda rápida no sobreescribe resultados recientes
- **WHEN** una respuesta anterior de `GET /api/stock` llega después de una consulta más reciente
- **THEN** el store cancela o ignora la respuesta obsoleta conservando el resultado actual
