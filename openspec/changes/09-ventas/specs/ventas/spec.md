# Spec Delta — `ventas`

## ADDED Requirements

### Requirement: Consulta filtrable y consistencia de modalidad en ventas
El sistema SHALL permitir consultar ventas por `cervezaId`, `tipoVenta`, `estado` y fechas mediante `GET /api/ventas` y `GET /api/ventas/{id}`, validando en `POST /api/ventas` que `BARRIL` use capacidad en `{20, 30, 50}` y calcule `litros = capacidadBarrilLitros * cantidadBarriles`.

#### Scenario: Rechazo de venta ya anulada
- **WHEN** se invoca `POST /api/ventas/{id}/anular` sobre una venta cuyo `estado` ya es `ANULADA`
- **THEN** el sistema responde HTTP `409 Conflict` sin volver a devolver stock

### Requirement: Formulario dual (granel / barriles) e historial en frontend
La vista `/ventas` SHALL ofrecer selector de modalidad (`GRANEL` | `BARRIL`), cálculo asistido de `precioUnitario` ↔ `precioTotal`, errores claros ante `409` y botón de anulación con motivo.

#### Scenario: Cambio de modalidad entre granel y barriles en formulario
- **WHEN** el usuario selecciona modalidad `BARRIL` en `/ventas`
- **THEN** el formulario solicita capacidad (`20 / 30 / 50 L`) y cantidad de barriles en lugar de litros libres
