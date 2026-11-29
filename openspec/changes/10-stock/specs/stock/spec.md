# Spec Delta — `stock`

## ADDED Requirements

### Requirement: Servicio interno agregado para Dashboard
El módulo `stock` SHALL exponer `StockService` (solo lectura) para que `dashboard` obtenga los saldos globales sin acceder directamente a múltiples módulos de catálogo.

#### Scenario: Obtención consolidada desde StockService
- **WHEN** `dashboard` solicita el resumen de saldos globales a `StockService`
- **THEN** recibe los listados vigentes de insumos, cervezas a granel y barriles llenos

### Requirement: Vista unificada de tres secciones en frontend
La vista `/stock` SHALL mostrar el stock global único separado en secciones claras para Insumos (con filtro «Solo en alerta»), Cervezas a granel (L) y Barriles llenos (`20/30/50 L`) con buscador unificado.

#### Scenario: Cambio entre pestañas o filtros en la vista de stock
- **WHEN** el usuario activa «Solo en alerta» en la vista `/stock`
- **THEN** la sección de insumos muestra únicamente los ítems con alerta activa
