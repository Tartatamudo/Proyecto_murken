# Spec Canónica — `alertas`

## Purpose

Evalúa automáticamente el umbral de stock mínimo de cada insumo y expone los avisos activos e historial resuelto en `alertas_stock` para visibilidad inmediata dentro de la aplicación.

## Requirements

### Requirement: Activación y resolución automática de alertas por stock mínimo
El sistema MUST mantener a lo sumo una alerta `ACTIVA` por `insumo_id` (`activa_insumo_id`) cuando `stock_actual <= stock_minimo` y marcarla como `RESUELTA` en cuanto `stock_actual > stock_minimo`.

#### Scenario: Activación al llegar o bajar del stock mínimo
- **WHEN** el saldo de un insumo queda menor o igual a `stock_minimo`
- **THEN** el sistema crea una alerta `ACTIVA` si no existía o actualiza sus valores del momento

#### Scenario: Resolución automática al superar el stock mínimo
- **WHEN** una compra o cambio de mínimo deja `stock_actual > stock_minimo`
- **THEN** la alerta `ACTIVA` pasa a `RESUELTA` fijando `activa_insumo_id = NULL` y `resuelta_en`

### Requirement: Consulta de alertas y resumen global
El módulo `alertas` SHALL exponer `GET /api/alertas?estado=` (`ACTIVA`, `RESUELTA`, `TODAS`) y `GET /api/alertas/resumen` en modo solo lectura.

#### Scenario: Consulta del contador global de alertas activas
- **WHEN** el cliente consulta `GET /api/alertas/resumen`
- **THEN** el sistema responde HTTP `200 OK` con `{ totalActivas }`
