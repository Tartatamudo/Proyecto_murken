# Spec Delta — `cervezas`

## ADDED Requirements

### Requirement: Guard de doble envío, toasts y A11y en Cervezas
`CervezasView.vue` SHALL aplicar `if (store.saving) return` al inicio de cada submit, mostrar toasts consistentes en creación/edición/cambio de estado y proveer modal accesible (`Escape`, backdrop, foco) junto con `role="alert"`, `aria-invalid`/`aria-describedby` y `scope="col"`.

#### Scenario: Doble clic en guardar cerveza no duplica la petición
- **WHEN** el formulario de cerveza se envía mientras `store.saving` es `true`
- **THEN** el handler aborta inmediatamente sin emitir una segunda petición HTTP
