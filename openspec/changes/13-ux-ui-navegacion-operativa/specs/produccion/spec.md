# Spec Delta — `produccion`

## ADDED Requirements

### Requirement: Flujo guiado de «Preparar», estado vacío accionable y feedback en Producción
La vista `/produccion` SHALL destacar el flujo secuencial de selección de receta, verificación previa de disponibilidad de insumos y botón primario «Preparar» con el rendimiento esperado, ofrecer enlace directo a `/recetas` cuando no existan recetas activas y notificar cocciones exitosas vía toast manteniendo el historial de preparaciones actualizado.

#### Scenario: Estado sin recetas activas disponibles para preparar
- **WHEN** no existen recetas activas cargadas en `/produccion`
- **THEN** la vista muestra una guía clara con enlace directo hacia `/recetas` para configurar una fórmula antes de producir
