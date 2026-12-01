# Spec Delta — `ventas`

## ADDED Requirements

### Requirement: Validación matemática del precio total en ventas a granel y en barriles
Al registrar una venta (`POST /api/ventas`), el sistema SHALL validar que `precioTotal` coincida con `litros × precioUnitario` (para `tipoVenta = GRANEL`) o `cantidadBarriles × precioUnitario` (para `tipoVenta = BARRIL`), redondeado con `RoundingMode.HALF_UP` a 2 decimales dentro de una tolerancia máxima de `±0.01`.

#### Scenario: Rechazo de venta con precioTotal inconsistente
- **WHEN** el cliente envía `POST /api/ventas` con `tipoVenta = GRANEL`, `litros = 15.000`, `precioUnitario = 2500.00` y `precioTotal = 1.00`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail` informando el error sobre `precioTotal` sin descontar stock ni registrar en Kardex
