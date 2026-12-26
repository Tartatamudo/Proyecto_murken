# Spec Delta — `produccion`

## ADDED Requirements

### Requirement: Coherencia de previsualización, bloqueo de receta e integridad en Producción
El sistema SHALL validar que receta, cerveza e insumos estén activos tanto en `previsualizar()` como en `preparar()`, bloquear la receta en preparación, imponer `UNIQUE (produccion_id, insumo_id)` en BD y registrar `created_by`.

#### Scenario: Previsualización de receta con cerveza inactiva
- **WHEN** el usuario previsualiza una receta activa cuya cerveza está inactiva
- **THEN** `puedePreparar` es `false`, coincidiendo con el rechazo de `POST /api/producciones/preparar`
