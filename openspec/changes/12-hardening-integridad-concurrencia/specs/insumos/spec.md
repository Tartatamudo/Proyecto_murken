# Spec Delta — `insumos`

## ADDED Requirements

### Requirement: Exclusión mutua en edición y cambio de estado concurrente de insumos
El módulo `insumos` MUST adquirir bloqueo exclusivo (`FOR UPDATE`) sobre el registro del insumo al actualizar metadatos (`PUT /api/insumos/{id}`) o cambiar estado (`PATCH /api/insumos/{id}/estado`) para evitar sobrescribir `stock_actual` ante compras, anulaciones o producciones simultáneas.

#### Scenario: Edición concurrente de stock mínimo durante una compra simultánea
- **WHEN** una transacción actualiza `stockMinimo` vía `InsumoService.actualizar` mientras otra transacción ejecuta `InsumoService.aumentarStock` sobre el mismo insumo
- **THEN** las escrituras se serializan mediante bloqueo de fila, conservando el incremento exacto de `stockActual` consistente con Kardex y reevaluando la alerta con ambos cambios aplicados
