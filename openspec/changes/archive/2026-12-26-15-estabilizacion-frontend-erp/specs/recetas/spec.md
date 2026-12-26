# Spec Delta — `recetas`

## ADDED Requirements

### Requirement: Guard de doble envío, toasts y A11y en Recetas
`RecetasView.vue` SHALL aplicar `if (store.saving) return` al inicio de cada submit, mostrar toasts consistentes en creación/edición/cambio de estado y proveer modal accesible (`Escape`, backdrop, foco) junto con `role="alert"`, `aria-invalid`/`aria-describedby` y `scope="col"`.

#### Scenario: Cierre accesible del modal de receta con Escape
- **WHEN** el modal de receta está abierto y el usuario presiona `Escape`
- **THEN** el modal se cierra y devuelve el foco al control que lo abrió
