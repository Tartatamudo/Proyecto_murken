# Spec Delta — `stock`

## ADDED Requirements

### Requirement: Instantánea única en lectura consolidada del stock global
`StockService` SHALL ejecutar sus lecturas consolidadas bajo aislamiento transaccional `REPEATABLE_READ` de solo lectura para garantizar que insumos, cervezas a granel y barriles llenos respondan a una instantánea consistente cuando existan embarrilados, producciones o ventas concurrentes.

#### Scenario: Lectura consolidada durante un embarrilado simultáneo
- **WHEN** un cliente consulta `GET /api/stock` mientras otra transacción ejecuta y confirma un embarrilado desde cerveza a granel
- **THEN** los saldos de `cervezas[]` y `barriles[]` devueltos en la misma respuesta corresponden al mismo punto consistente (ambos previos o ambos posteriores al embarrilado)
