# Spec Delta — `stock`

## ADDED Requirements

### Requirement: Propagación de soloActivos hacia barriles en Stock global
El endpoint `GET /api/stock` SHALL propagar el parámetro `soloActivos=true` también a la colección de barriles llenos, excluyendo barriles cuya cerveza esté inactiva.

#### Scenario: Consulta de stock global solo de activos
- **WHEN** el cliente solicita `GET /api/stock?soloActivos=true` y existe un barril de una cerveza inactiva
- **THEN** la respuesta omite dicho barril igual que omite la cerveza inactiva
