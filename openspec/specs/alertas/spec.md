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

### Requirement: Garantía estricta de no-nulidad en restricción SQL de alertas activas
El esquema de base de datos de `alertas_stock` MUST exigir explícitamente `activa_insumo_id IS NOT NULL` cuando `estado = 'ACTIVA'`, además de `activa_insumo_id = insumo_id` y restricción `UNIQUE(activa_insumo_id)`, cerrando cualquier resquicio de lógica trivaluada SQL con valores nulos.

#### Scenario: Rechazo directo en PostgreSQL de alerta ACTIVA con activa_insumo_id nulo
- **WHEN** se intenta insertar en `alertas_stock` una fila con `estado = 'ACTIVA'` y `activa_insumo_id = NULL`
- **THEN** la base de datos rechaza la inserción por violación del constraint `chk_alertas_estado`

### Requirement: Acción explícita de sincronización y refresco silencioso en Alertas
`alertas/store.ts` SHALL exponer `sincronizarDesdeDashboard` para actualizar `totalActivas` y `alertas`, SHALL evitar contaminar `alertasStore.error` si falla `refrescarResumen()`, y `alertas/api.ts` SHALL construir query params mediante `URLSearchParams`.

#### Scenario: Fallo de refrescarResumen no ensucia la vista de alertas
- **WHEN** `refrescarResumen()` falla por un error temporal de red
- **THEN** `alertasStore.error` permanece intacto sin mostrar un banner erróneo en `/alertas`

### Requirement: Integridad numérica y preservación de snapshot en Alertas
La tabla `alertas_stock` SHALL exigir `CHECK (stock_actual_momento >= 0)` y `CHECK (stock_minimo_momento >= 0)`, no crear alertas para insumos inactivos y preservar el snapshot original al resolver una alerta.

#### Scenario: Resolución de alerta conserva valores del momento de apertura
- **WHEN** un insumo con alerta `ACTIVA` aumenta su stock por encima del mínimo
- **THEN** la alerta cambia a `RESUELTA` manteniendo intactos `stock_actual_momento` y `stock_minimo_momento` originales

### Requirement: Paginación acotada compatible en el listado de alertas
`GET /api/alertas` SHALL aceptar `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`) además de `estado`, devolviendo un JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de alertas
- **WHEN** el cliente consulta `GET /api/alertas?estado=TODAS&page=0&size=2` existiendo más de 2 alertas
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de paginación fuera de rango en alertas
- **WHEN** el cliente consulta `GET /api/alertas?page=-1` o `GET /api/alertas?size=101`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Carga acotada de insumos y logging estructurado en Alertas
`AlertaService` SHALL enriquecer las alertas consultando únicamente los insumos referenciados por la página o listado activo (sin *full-table scan*), y SHALL emitir logs estructurados `SLF4J` al crear una alerta `ACTIVA` o resolverla a `RESUELTA`.

#### Scenario: Transición de alerta registrada en logs
- **WHEN** la evaluación de un insumo crea o resuelve una alerta en `alertas_stock`
- **THEN** `AlertaService` registra un evento estructurado `SLF4J` con `alertaId` e `insumoId` manteniendo la invariante `activa_insumo_id`
