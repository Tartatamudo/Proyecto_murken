# Spec Canónica — `ventas`

## Purpose

Registra las ventas de cerveza en las dos modalidades permitidas (`GRANEL` en litros y `BARRIL` lleno de `20`, `30` o `50 L`) guardando precio unitario y precio total en `ventas`, descontando stock y soportando anulación atómica.

## Requirements

### Requirement: Registro atómico de ventas a granel y en barriles llenos
El sistema MUST permitir registrar ventas en `POST /api/ventas` soportando `tipoVenta = GRANEL` (descuenta `cervezas.stock_litros` y registra `SALIDA` de `CERVEZA`) y `tipoVenta = BARRIL` (descuenta `barriles_stock.cantidad_llenos` y registra `SALIDA` de `BARRIL`), guardando `precioUnitario` y `precioTotal` dentro de `@Transactional`.

#### Scenario: Rechazo de venta por saldo insuficiente
- **WHEN** los litros a granel o la cantidad de barriles llenos solicitados superan el stock disponible
- **THEN** el sistema responde HTTP `409 Conflict` con detalle de disponibilidad sin modificar stock ni Kardex

### Requirement: Anulación de venta con devolución de stock
El sistema SHALL permitir anular una venta `ACTIVA` mediante `POST /api/ventas/{id}/anular` con `motivo` obligatorio, devolviendo los litros a granel o los barriles llenos según `tipoVenta` y registrando `ENTRADA` (`ANULACION_VENTA`) en Kardex.

#### Scenario: Anulación exitosa de venta en barril
- **WHEN** se anula una venta `ACTIVA` de modalidad `BARRIL` con motivo válido
- **THEN** el sistema devuelve `cantidad_barriles` a `barriles_stock` y registra `ENTRADA` en `kardex_movimientos`
