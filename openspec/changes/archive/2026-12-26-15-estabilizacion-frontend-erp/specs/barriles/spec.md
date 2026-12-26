# Spec Delta — `barriles`

## ADDED Requirements

### Requirement: Filtros sincronizados, guard saving y modal accesible en Barriles
`BarrilesView.vue` SHALL sincronizar sus refs de filtro con `store.filters` al remontar, aplicar `if (store.saving) return` en submits, reutilizar `CAPACIDADES_BARRIL` y usar el modal de anulación accesible compartido (`Escape`, backdrop, foco).

#### Scenario: Reutilización del modal de anulación con teclado
- **WHEN** el usuario abre el modal de anulación en `/barriles` y presiona `Escape`
- **THEN** el modal se cierra sin ejecutar la anulación
