# Spec Delta — `alertas`

## ADDED Requirements

### Requirement: Servicio interno de evaluación transaccional de alertas
El módulo `alertas` SHALL exponer `AlertaService.evaluarInsumo(insumoId)` para ejecutarse dentro de las transacciones de `insumos`, `compras` y `produccion`, garantizando la unicidad de alerta `ACTIVA` por insumo.

#### Scenario: Reevaluación idempotente cuando ya existe alerta activa
- **WHEN** se invoca `evaluarInsumo` dos veces seguidas con `stock_actual <= stock_minimo`
- **THEN** persiste una única fila `ACTIVA` en `alertas_stock` sin violar la restricción única

### Requirement: Vista de alertas y badge global en frontend
El sistema SHALL mostrar un badge numérico con `totalActivas` en la navegación principal de Vue y permitir consultar alertas `ACTIVA`, `RESUELTA` y `TODAS` en `/alertas`.

#### Scenario: Actualización visual tras cambio en alertas activas
- **WHEN** el usuario navega a `/alertas` o refresca el resumen después de crear/editar un insumo
- **THEN** la aplicación muestra únicamente los avisos correspondientes al filtro seleccionado y actualiza el badge del menú
