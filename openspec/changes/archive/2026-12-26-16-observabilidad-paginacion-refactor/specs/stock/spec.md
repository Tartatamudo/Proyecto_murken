# Spec Delta

## ADDED Requirements

### Requirement: Filtrado SQL de barriles en Stock sin JOIN inter-módulo
`StockService.listarBarriles(cervezaId, capacidadLitros, q, soloActivos)` SHALL resolver en SQL los filtros `q` y `soloActivos` obteniendo primero las cervezas coincidentes desde `CervezaService` y consultando `BarrilService` por ese conjunto de `cervezaIds`, evitando filtrado posterior en memoria y preservando el aislamiento modular.

#### Scenario: Consulta de stock de barriles con texto y soloActivos
- **WHEN** el cliente consulta `GET /api/stock/barriles?q=amber&soloActivos=true`
- **THEN** el sistema devuelve únicamente barriles de cervezas activas cuyo nombre coincide con `amber`, o lista vacía sin escanear `barriles_stock` si ninguna cerveza coincide
