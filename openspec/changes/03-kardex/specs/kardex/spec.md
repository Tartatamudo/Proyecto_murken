# Spec Delta — `kardex`

## ADDED Requirements

### Requirement: API interna de registro en Kardex para los 3 tipos de ítem
El módulo `kardex` SHALL exponer `KardexService` (`registrarEntradaInsumo`, `registrarSalidaInsumo`, `registrarEntradaCerveza`, `registrarSalidaCerveza`, `registrarEntradaBarril`, `registrarSalidaBarril` y `listarRecientes`) para ejecutarse dentro de las transacciones de otros módulos.

#### Scenario: Rechazo de registro con origen o referencia inválida
- **WHEN** se intenta registrar un movimiento con `cantidad <= 0` o más de un identificador de ítem
- **THEN** el sistema rechaza la operación sin persistir el movimiento

### Requirement: Vista paginada de movimientos en frontend
El sistema SHALL presentar en `/kardex` una tabla paginada con filtros por `itemTipo`, `tipoMovimiento`, `origenTipo` y rango de fechas, mostrando fecha, ítem, unidad, movimiento, origen, cantidad y saldo resultante.

#### Scenario: Cambio de filtro y paginación en Kardex
- **WHEN** el usuario selecciona `origenTipo = PRODUCCION` en la vista `/kardex`
- **THEN** la aplicación consulta `GET /api/kardex?origenTipo=PRODUCCION&page=0&size=25` y actualiza la tabla
