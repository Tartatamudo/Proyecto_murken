# Spec Delta — `recetas`

## ADDED Requirements

### Requirement: Unicidad case-insensitive y control de concurrencia en recetas
La tabla `recetas` SHALL imponer un índice único sobre `LOWER(nombre)` y una columna `version` (`@Version`), y las modificaciones concurrentes SHALL protegerse con bloqueo optimista y pesimista (`findByIdForUpdate`).

#### Scenario: Actualización concurrente de la misma receta
- **WHEN** dos operaciones intentan modificar o preparar la misma receta en paralelo
- **THEN** se serializa el acceso sin *lost updates* ni estado inconsistente
