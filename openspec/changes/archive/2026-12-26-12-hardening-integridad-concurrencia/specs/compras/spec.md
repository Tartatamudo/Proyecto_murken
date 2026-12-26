# Spec Delta — `compras`

## ADDED Requirements

### Requirement: Validación matemática del costo total en compras
Al registrar una compra (`POST /api/compras`), el sistema SHALL validar que `costoTotal` coincida con `cantidad × costoUnitario` redondeado con `RoundingMode.HALF_UP` a 2 decimales dentro de una tolerancia máxima de `±0.01`, rechazando discrepancias mayores sin alterar inventarios.

#### Scenario: Rechazo de compra con costoTotal inconsistente
- **WHEN** el cliente envía `POST /api/compras` con `cantidad = 10.000`, `costoUnitario = 1200.00` y `costoTotal = 1.00`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail` informando el error sobre `costoTotal` sin modificar stock ni Kardex
