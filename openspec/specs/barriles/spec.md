# Spec Canónica — `barriles`

## Purpose

Gestiona el stock global único de barriles llenos en capacidades cerradas (`20`, `30`, `50` L) y la operación atómica de embarrilado desde cerveza a granel (con anulación) en `barriles_stock` y `embarrilados`, excluyendo barriles vacíos, préstamos o botellas.

## Requirements

### Requirement: Embarrilado atómico desde cerveza a granel
El sistema MUST permitir embarrilar cerveza a granel en capacidades cerradas (`20`, `30`, `50` L) mediante `POST /api/barriles/embarrilar`, descontando `capacidadLitros * cantidadBarriles` de `cervezas.stock_litros`, sumando `cantidadBarriles` a `barriles_stock` y registrando ambos movimientos en Kardex dentro de `@Transactional`.

#### Scenario: Rechazo de embarrilado por litros insuficientes a granel
- **WHEN** los litros requeridos (`capacidadLitros * cantidadBarriles`) superan el `stock_litros` disponible de la cerveza
- **THEN** el sistema responde HTTP `409 Conflict` sin modificar ni la cerveza, ni los barriles llenos, ni el Kardex

### Requirement: Anulación de embarrilado y servicio interno para ventas
El módulo `barriles` SHALL permitir anular un embarrilado `ACTIVO` mediante `POST /api/barriles/embarrilados/{id}/anular` si `cantidad_llenos >= cantidad_barriles` (devolviendo litros a granel y registrando `ANULACION_EMBARRILADO` en Kardex), y exponer `BarrilService` para `ventas` y `stock`.

#### Scenario: Rechazo de anulación cuando los barriles ya fueron vendidos
- **WHEN** se intenta anular un embarrilado pero `barriles_stock.cantidad_llenos < embarrilado.cantidad_barriles`
- **THEN** el sistema responde HTTP `409 Conflict` protegiendo la integridad del stock
