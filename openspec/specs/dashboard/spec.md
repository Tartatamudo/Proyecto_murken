# Spec Canónica — `dashboard`

## Purpose

Consolida en la pantalla principal del ERP los avisos activos de stock mínimo, los saldos globales (insumos, cervezas a granel y barriles llenos) y las operaciones recientes registradas en Kardex.

## Requirements

### Requirement: Consolidación de avisos, saldos y operaciones recientes
El módulo `dashboard` SHALL exponer `GET /api/dashboard?limiteOperaciones=` agregando en modo solo lectura los datos provenientes de `AlertaService`, `StockService` y `KardexService`.

#### Scenario: Consulta del resumen operativo principal
- **WHEN** el cliente solicita `GET /api/dashboard?limiteOperaciones=10`
- **THEN** el sistema responde HTTP `200 OK` con `totalAlertasActivas`, `alertasActivas[]`, `saldos` (`insumos`, `cervezas`, `barriles`) y `operacionesRecientes[]`

### Requirement: Presentación operativa en ruta raíz
La aplicación SHALL mostrar en la ruta `/` (`DashboardView`) los avisos activos destacados, el resumen de saldos globales y las últimas operaciones del Kardex con enlaces directos a los 11 módulos permitidos.

#### Scenario: Visibilidad inmediata de alerta activa en el Dashboard
- **WHEN** existe al menos una alerta activa al cargar `/`
- **THEN** el Dashboard destaca el listado de insumos bajo mínimo junto a los saldos globales y movimientos recientes
