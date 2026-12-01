# Spec Delta — `stock`

## ADDED Requirements

### Requirement: Búsqueda con debounce y carga estable sin parpadeo en Stock
La vista `/stock` SHALL aplicar un retardo (`debounce`) en el buscador unificado `q` y mantener visibles los resultados previos con indicador/skeleton sutil mientras actualiza datos, mostrando cantidades en formato numérico localizado legible (`es-CL`, decimales adaptativos y columnas `tabular-nums`) y badges uniformes en rojo para ítems `En alerta`.

#### Scenario: Escritura continua en el buscador de Stock sin parpadeo brusco
- **WHEN** el usuario escribe varios caracteres seguidos en el campo de búsqueda de `/stock`
- **THEN** la vista consolida la consulta tras una breve pausa de escritura evitando ráfagas innecesarias y evitando desmontar el contenido previo de forma abrupta
