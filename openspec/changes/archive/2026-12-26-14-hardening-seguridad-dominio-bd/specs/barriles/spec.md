# Spec Delta — `barriles`

## ADDED Requirements

### Requirement: Consulta individual de embarrilado y cota de cantidad
El módulo `barriles` SHALL exponer `GET /api/barriles/embarrilados/{id}` (alineado con el header `Location` de `POST /api/barriles/embarrilar`), acotar `cantidadBarriles` a `@Max(10000)` y registrar `created_by` y `anulado_por`.

#### Scenario: Consulta del embarrilado recién creado vía Location
- **WHEN** el cliente crea un embarrilado y realiza `GET /api/barriles/embarrilados/{id}`
- **THEN** el sistema responde HTTP `200 OK` con el detalle del embarrilado, o `404 Not Found` si no existe
