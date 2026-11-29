# Spec Delta — `barriles`

## ADDED Requirements

### Requirement: Consulta de stock de barriles llenos e historial de embarrilados
El sistema SHALL exponer `GET /api/barriles/stock` (filtrable por `cervezaId` y `capacidadLitros`) y `GET /api/barriles/embarrilados` (filtrable por `cervezaId`, `estado`, `desde`, `hasta`) ordenados cronológicamente.

#### Scenario: Creación automática de fila en barriles_stock al primer embarrilado
- **WHEN** se embarrila por primera vez una combinación `(cervezaId, capacidadLitros)` válida
- **THEN** el sistema crea el registro en `barriles_stock` con la cantidad resultante y devuelve HTTP `201 Created`

### Requirement: Vista de barriles llenos y formulario de embarrilado en UI
La vista `/barriles` SHALL mostrar los saldos actuales por cerveza y capacidad cerrada (`20`, `30`, `50 L`), calcular previamente litros requeridos frente al granel disponible y permitir embarrilar o anular registros activos con motivo.

#### Scenario: Anulación exitosa de embarrilado desde UI
- **WHEN** el usuario anula un embarrilado activo ingresando un motivo y hay barriles llenos suficientes
- **THEN** la aplicación actualiza a `ANULADO`, restaura los litros a granel y actualiza el listado de stock de barriles
