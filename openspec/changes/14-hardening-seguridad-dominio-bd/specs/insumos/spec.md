# Spec Delta — `insumos`

## ADDED Requirements

### Requirement: Unicidad case-insensitive en BD para nombres de insumos
La tabla `insumos` SHALL imponer un índice único sobre `LOWER(nombre)`, y las colisiones concurrentes de unicidad SHALL responder HTTP `409 Conflict` en formato `ProblemDetail`.

#### Scenario: Alta concurrente con distinto uso de mayúsculas
- **WHEN** dos solicitudes intentan registrar simultáneamente `"Malta Pale"` y `"malta pale"`
- **THEN** solo una persiste y la otra recibe HTTP `409 Conflict` con `ProblemDetail`

### Requirement: Inmutabilidad de unidad de medida con stock o historial
El servicio de insumos SHALL rechazar el cambio de `unidadMedida` en `actualizar` cuando el insumo tenga `stockActual > 0` o referencias en compras, recetas o movimientos de Kardex.

#### Scenario: Intento de cambio de unidad en insumo ya utilizado
- **WHEN** el usuario intenta cambiar `unidadMedida` de un insumo con stock positivo o historial operativo
- **THEN** el sistema rechaza la operación con HTTP `409 Conflict` sin modificar la unidad

### Requirement: Política de alertas al desactivar o reactivar un insumo
Al desactivar un insumo, el sistema SHALL resolver su alerta activa preservando el snapshot original; al reactivarlo, SHALL reevaluar su condición de stock mínimo.

#### Scenario: Desactivación de insumo en alerta activa
- **WHEN** se desactiva un insumo que mantiene una alerta `ACTIVA`
- **THEN** la alerta pasa a `RESUELTA` conservando su snapshot original de creación
