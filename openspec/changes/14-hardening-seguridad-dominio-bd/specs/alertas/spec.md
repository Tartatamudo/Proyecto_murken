# Spec Delta — `alertas`

## ADDED Requirements

### Requirement: Integridad numérica y preservación de snapshot en Alertas
La tabla `alertas_stock` SHALL exigir `CHECK (stock_actual_momento >= 0)` y `CHECK (stock_minimo_momento >= 0)`, no crear alertas para insumos inactivos y preservar el snapshot original al resolver una alerta.

#### Scenario: Resolución de alerta conserva valores del momento de apertura
- **WHEN** un insumo con alerta `ACTIVA` aumenta su stock por encima del mínimo
- **THEN** la alerta cambia a `RESUELTA` manteniendo intactos `stock_actual_momento` y `stock_minimo_momento` originales
