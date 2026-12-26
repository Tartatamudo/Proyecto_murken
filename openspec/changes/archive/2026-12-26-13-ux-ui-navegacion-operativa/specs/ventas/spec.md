# Spec Delta — `ventas`

## ADDED Requirements

### Requirement: Flujo operativo en dos columnas y confirmación toast en Ventas
La vista `/ventas` SHALL organizar el formulario de venta (`GRANEL` / `BARRIL`) e historial en disposición de dos columnas en pantallas amplias para facilitar la consulta simultánea, mostrar montos y litros en formato localizado `es-CL` (`tabular-nums`) y confirmar ventas o anulaciones mediante notificación toast sin desplazar el formulario.

#### Scenario: Registro exitoso en escritorio manteniendo historial visible
- **WHEN** el usuario registra o anula una venta en `/ventas`
- **THEN** el historial permanece inmediatamente visible junto al formulario y la confirmación aparece mediante notificación toast no intrusiva
