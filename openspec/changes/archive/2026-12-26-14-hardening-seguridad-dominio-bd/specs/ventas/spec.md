# Spec Delta — `ventas`

## ADDED Requirements

### Requirement: Bloqueo de cerveza y validación de estado en Ventas
Al registrar una venta `GRANEL` o `BARRIL`, el sistema SHALL bloquear la cerveza (`PESSIMISTIC_WRITE`) y validar `activo == true` dentro del lock, registrando `created_by` y `anulado_por`.

#### Scenario: Venta de barril sobre cerveza desactivada concurrentemente
- **WHEN** una venta `BARRIL` coincide con la desactivación de su cerveza
- **THEN** el sistema rechaza la venta dentro del lock sin descontar barriles ni registrar Kardex

### Requirement: Validación estricta de litros y tope de barriles en Ventas
Cuando `tipoVenta` sea `BARRIL`, el sistema SHALL rechazar `litros != null` con HTTP `400 Bad Request` y SHALL acotar `cantidadBarriles` a un máximo de `10000`.

#### Scenario: Venta en modalidad BARRIL con litros explícitos
- **WHEN** el cliente envía una venta `BARRIL` incluyendo `litros: 50`
- **THEN** el sistema responde HTTP `400 Bad Request` indicando que `litros` solo aplica a `GRANEL`
