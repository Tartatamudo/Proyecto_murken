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

### Requirement: Instantánea única en lectura consolidada del stock global
`StockService` SHALL ejecutar sus lecturas consolidadas bajo aislamiento transaccional `REPEATABLE_READ` de solo lectura para garantizar que insumos, cervezas a granel y barriles llenos respondan a una instantánea consistente cuando existan embarrilados, producciones o ventas concurrentes.

#### Scenario: Lectura consolidada durante un embarrilado simultáneo
- **WHEN** un cliente consulta `GET /api/stock` mientras otra transacción ejecuta y confirma un embarrilado desde cerveza a granel
- **THEN** los saldos de `cervezas[]` y `barriles[]` devueltos en la misma respuesta corresponden al mismo punto consistente (ambos previos o ambos posteriores al embarrilado)

### Requirement: Búsqueda con debounce y carga estable sin parpadeo en Stock
La vista `/stock` SHALL aplicar un retardo (`debounce`) en el buscador unificado `q` y mantener visibles los resultados previos con indicador/skeleton sutil mientras actualiza datos, mostrando cantidades en formato numérico localizado legible (`es-CL`, decimales adaptativos y columnas `tabular-nums`) y badges uniformes en rojo para ítems `En alerta`.

#### Scenario: Escritura continua en el buscador de Stock sin parpadeo brusco
- **WHEN** el usuario escribe varios caracteres seguidos en el campo de búsqueda de `/stock`
- **THEN** la vista consolida la consulta tras una breve pausa de escritura evitando ráfagas innecesarias y evitando desmontar el contenido previo de forma abrupta

### Requirement: Filtros sincronizados y descarte out-of-order en Stock
`StockView.vue` SHALL sincronizar sus controles de filtro con `store.filters` al remontar, y `stock/store.ts` SHALL cancelar/descartar respuestas HTTP *out-of-order* mediante `AbortController` ante búsquedas rápidas.

#### Scenario: Búsqueda rápida no sobreescribe resultados recientes
- **WHEN** una respuesta anterior de `GET /api/stock` llega después de una consulta más reciente
- **THEN** el store cancela o ignora la respuesta obsoleta conservando el resultado actual

### Requirement: Propagación de soloActivos hacia barriles en Stock global
El endpoint `GET /api/stock` SHALL propagar el parámetro `soloActivos=true` también a la colección de barriles llenos, excluyendo barriles cuya cerveza esté inactiva.

#### Scenario: Consulta de stock global solo de activos
- **WHEN** el cliente solicita `GET /api/stock?soloActivos=true` y existe un barril de una cerveza inactiva
- **THEN** la respuesta omite dicho barril igual que omite la cerveza inactiva

### Requirement: Filtrado SQL de barriles en Stock sin JOIN inter-módulo
`StockService.listarBarriles(cervezaId, capacidadLitros, q, soloActivos)` SHALL resolver en SQL los filtros `q` y `soloActivos` obteniendo primero las cervezas coincidentes desde `CervezaService` y consultando `BarrilService` por ese conjunto de `cervezaIds`, evitando filtrado posterior en memoria y preservando el aislamiento modular.

#### Scenario: Consulta de stock de barriles con texto y soloActivos
- **WHEN** el cliente consulta `GET /api/stock/barriles?q=amber&soloActivos=true`
- **THEN** el sistema devuelve únicamente barriles de cervezas activas cuyo nombre coincide con `amber`, o lista vacía sin escanear `barriles_stock` si ninguna cerveza coincide
