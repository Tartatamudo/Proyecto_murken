# Spec Canónica — `compras`

## Purpose

Registra las compras de insumos con cantidad, costo unitario y costo total en `compras`, aumentando el saldo global del insumo, registrando la entrada en Kardex y reevaluando alertas; soporta anulación con reversión atómica.

## Requirements

### Requirement: Registro atómico de compras de insumos
El sistema MUST permitir registrar una compra válida mediante `POST /api/compras` aumentando `insumos.stock_actual`, insertando una `ENTRADA` en `kardex_movimientos` (`origen_tipo = COMPRA`) y reevaluando la alerta del insumo dentro de la misma `@Transactional`.

#### Scenario: Compra exitosa aumenta stock y resuelve alerta
- **WHEN** el usuario registra `POST /api/compras` con `insumoId` activo, `cantidad > 0`, `costoUnitario >= 0` y `costoTotal >= 0`
- **THEN** el sistema responde HTTP `201 Created` con el `stockResultante` actualizado, movimiento `COMPRA` en Kardex y alerta reevaluada

### Requirement: Anulación de compra con protección contra saldo negativo
El sistema SHALL permitir anular una compra `ACTIVA` mediante `POST /api/compras/{id}/anular` con `motivo` obligatorio solo si `insumos.stock_actual >= compra.cantidad`, descontando el stock, registrando `SALIDA` (`ANULACION_COMPRA`) en Kardex y reevaluando alertas.

#### Scenario: Rechazo de anulación cuando el stock ya fue consumido
- **WHEN** se intenta anular una compra cuya `cantidad` supera el `stock_actual` disponible del insumo
- **THEN** el sistema responde HTTP `409 Conflict` sin modificar la compra, el stock ni el Kardex
