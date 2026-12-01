# Spec Delta — `insumos`

## ADDED Requirements

### Requirement: Semántica uniforme de alertas y búsqueda con debounce en Insumos
La vista `/insumos` SHALL mostrar el badge `En alerta` con semántica roja consistente con `Stock`, `Alertas` y `Dashboard`, aplicar `debounce` en la búsqueda por nombre y formatear `stockActual` y `stockMinimo` con formato localizado legible (`es-CL`, `tabular-nums`).

#### Scenario: Insumo bajo mínimo con indicador visual consistente
- **WHEN** un insumo cumple `stockActual <= stockMinimo` en la tabla de `/insumos`
- **THEN** su badge `En alerta` se renderiza con estilo rojo uniforme en todo el sistema
