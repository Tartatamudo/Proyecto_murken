# Spec Delta — `dashboard`

## ADDED Requirements

### Requirement: Instantánea única en lectura consolidada del Dashboard
`DashboardService` SHALL ejecutar la consolidación de alertas activas, saldos globales y operaciones recientes bajo aislamiento transaccional `REPEATABLE_READ` de solo lectura para mantener coherencia entre contadores, saldos y movimientos del Kardex frente a escrituras concurrentes.

#### Scenario: Coherencia entre saldos y operaciones recientes bajo concurrencia
- **WHEN** se consulta `GET /api/dashboard` de forma concurrente con una compra, producción, embarrilado o venta que confirma durante la lectura
- **THEN** `alertasActivas`, `saldos` y `operacionesRecientes` reflejan exactamente la misma instantánea confirmada de base de datos
