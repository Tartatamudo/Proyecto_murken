# Spec Delta — `kardex`

## ADDED Requirements

### Requirement: Filtros sincronizados, guards numéricos y cancelación out-of-order en Kardex
`kardex/api.ts` SHALL validar IDs numéricos con `Number.isFinite`, `KardexView.vue` SHALL sincronizar sus controles con `store.filters` al remontar, y `kardex/store.ts` SHALL cancelar/descartar respuestas *out-of-order* vía `AbortController`.

#### Scenario: IDs NaN son omitidos de la query de Kardex
- **WHEN** `fetchKardexPage` recibe `insumoId: NaN` o `cervezaId: Infinity`
- **THEN** el query string omite dichos parámetros inválidos
