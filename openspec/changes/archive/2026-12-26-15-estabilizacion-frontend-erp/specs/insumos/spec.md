# Spec Delta — `insumos`

## ADDED Requirements

### Requirement: Sincronización de alertas, guard de doble envío y A11y en Insumos
`insumos/store.ts` SHALL invocar `useAlertasStore().refrescarResumen()` tras `toggleEstado()`, y `InsumosView.vue` SHALL aplicar `if (store.saving) return` en submits, emitir toasts consistentes y garantizar modal accesible (`Escape`, backdrop, foco) con `role="alert"`, `aria-invalid`/`aria-describedby` y `scope="col"`.

#### Scenario: Desactivación de insumo refresca contador global de alertas
- **WHEN** el usuario cambia el estado de un insumo en `/insumos`
- **THEN** la aplicación refresca el resumen de alertas y muestra confirmación vía toast
