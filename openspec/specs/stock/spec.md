# Spec Canónica — `stock`

## Purpose

Expone en modo solo lectura el único stock global del sistema consolidando insumos, cervezas a granel en litros y barriles llenos (`20`, `30`, `50 L`) sin particiones por bodega o local.

## Requirements

### Requirement: Consulta unificada del stock global único
El módulo `stock` SHALL exponer `GET /api/stock`, `GET /api/stock/insumos`, `GET /api/stock/cervezas` y `GET /api/stock/barriles` leyendo los saldos reales mediante `InsumoService`, `CervezaService` y `BarrilService` sin crear tablas duplicadas.

#### Scenario: Consulta consolidada de los tres inventarios globales
- **WHEN** el cliente consulta `GET /api/stock`
- **THEN** el sistema responde HTTP `200 OK` con `insumos[]`, `cervezas[]` a granel y `barriles[]` llenos

### Requirement: Filtro de insumos en alerta en stock
El sistema SHALL permitir filtrar los insumos del stock global por `soloEnAlerta = true`, `soloActivos` y `q`.

#### Scenario: Filtrado de insumos bajo o en el mínimo
- **WHEN** el usuario consulta `GET /api/stock/insumos?soloEnAlerta=true`
- **THEN** el sistema devuelve únicamente insumos con `stockActual <= stockMinimo`
