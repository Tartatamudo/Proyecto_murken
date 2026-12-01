# Spec Delta — `cervezas`

## ADDED Requirements

### Requirement: Exclusión mutua en edición y cambio de estado concurrente de cervezas
El módulo `cervezas` MUST adquirir bloqueo exclusivo (`FOR UPDATE`) sobre el registro de la cerveza al actualizar metadatos (`PUT /api/cervezas/{id}`) o cambiar estado (`PATCH /api/cervezas/{id}/estado`) para evitar sobrescribir `stock_litros` ante producciones, embarrilados o ventas simultáneas.

#### Scenario: Edición concurrente de estilo durante una venta a granel simultánea
- **WHEN** una transacción actualiza metadatos vía `CervezaService.actualizar` mientras otra transacción descuenta litros vía `CervezaService.descontarStockLitros` sobre la misma cerveza
- **THEN** las escrituras se serializan mediante bloqueo de fila, manteniendo `stockLitros` exactamente igual al saldo reflejado en Kardex
