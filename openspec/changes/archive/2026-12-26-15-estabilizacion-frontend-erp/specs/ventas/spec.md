# Spec Delta — `ventas`

## ADDED Requirements

### Requirement: Filtros sincronizados, guard saving y cálculo bidireccional en Ventas
`VentasView.vue` SHALL sincronizar sus refs de filtro con `store.filters` al remontar, aplicar `if (store.saving) return` en submits, resolver cálculo bidireccional al ingresar `precioTotal` antes que `cantidad` y usar el modal de anulación accesible compartido.

#### Scenario: Remontar Ventas preserva los controles alineados al store
- **WHEN** el usuario aplica filtros, navega a otra vista y vuelve a `/ventas`
- **THEN** los controles de filtro muestran exactamente el estado activo de `store.filters`
