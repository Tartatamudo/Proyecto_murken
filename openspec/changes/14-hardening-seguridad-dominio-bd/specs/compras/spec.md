# Spec Delta — `compras`

## ADDED Requirements

### Requirement: Bloqueo atómico de insumo y validación de estado en Compras
Al registrar una compra, el sistema SHALL bloquear el insumo (`PESSIMISTIC_WRITE`) y validar `activo == true` dentro del mismo bloqueo, registrando además `created_by` y `anulado_por` al anular.

#### Scenario: Desactivación concurrente del insumo al registrar compra
- **WHEN** una compra intenta registrarse mientras otra transacción desactiva el insumo
- **THEN** si el insumo queda inactivo antes de adquirir el lock, la compra es rechazada sin alterar stock ni Kardex

### Requirement: Evaluación de alertas desacoplada por evento en Compras
El módulo `compras` SHALL delegar la evaluación de alertas exclusivamente al evento `InsumoStockModificadoEvent` sin invocar manualmente `AlertaService.evaluarInsumo` de forma duplicada.

#### Scenario: Registro de compra dispara una única evaluación de alerta
- **WHEN** se confirma o anula una compra
- **THEN** el cambio de stock del insumo dispara una sola evaluación de alerta vía evento dentro de la transacción
