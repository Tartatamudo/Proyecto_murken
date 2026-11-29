# Spec Canónica — `kardex`

## Purpose

Registra y expone de forma inmutable todas las entradas y salidas de inventario (`INSUMO`, `CERVEZA` a granel y `BARRIL` lleno) generadas por compras, ventas, producción, embarrilados y sus anulaciones.

## Requirements

### Requirement: Bitácora inmutable de movimientos con referencia exclusiva
El sistema MUST registrar cada movimiento en `kardex_movimientos` con exactamente una referencia válida (`insumo_id`, `cerveza_id` o `barril_stock_id`), `tipo_movimiento` (`ENTRADA` | `SALIDA`), `origen_tipo` permitido y `saldo_resultante >= 0`, sin permitir edición ni eliminación.

#### Scenario: Registro de entrada y salida desde servicios internos
- **WHEN** un módulo transaccional invoca `KardexService` dentro de su transacción
- **THEN** se inserta el movimiento con `saldo_resultante` coherente y referencia exclusiva al ítem afectado

### Requirement: Consulta paginada y filtrable de movimientos
El módulo `kardex` SHALL exponer `GET /api/kardex` en modo solo lectura paginado y filtrable por `itemTipo`, `insumoId`, `cervezaId`, `capacidadBarrilLitros`, `tipoMovimiento`, `origenTipo` y rango de fechas.

#### Scenario: Consulta filtrada por origen y rango de fechas
- **WHEN** el usuario consulta `GET /api/kardex` aplicando filtros de tipo e intervalo temporal
- **THEN** el sistema responde HTTP `200 OK` con la página ordenada cronológicamente en orden descendente
