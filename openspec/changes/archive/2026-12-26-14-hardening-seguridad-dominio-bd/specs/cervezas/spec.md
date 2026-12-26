# Spec Delta — `cervezas`

## ADDED Requirements

### Requirement: Unicidad case-insensitive en BD para nombres de cervezas
La tabla `cervezas` SHALL imponer un índice único sobre `LOWER(nombre)`, y cualquier colisión concurrente SHALL responder HTTP `409 Conflict` en formato `ProblemDetail`.

#### Scenario: Alta concurrente de cerveza con nombre duplicado case-insensitive
- **WHEN** dos solicitudes intentan crear `"Amber Ale"` y `"amber ale"` simultáneamente
- **THEN** la restricción única impide el duplicado y la solicitud en conflicto recibe HTTP `409 Conflict`
