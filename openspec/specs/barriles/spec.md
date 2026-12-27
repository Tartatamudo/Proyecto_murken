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

### Requirement: Disposición paralela, estado vacío guiado y formato uniforme en Barriles
La vista `/barriles` SHALL presentar en escritorio el formulario de embarrilado junto al stock de barriles llenos (`20 / 30 / 50 L`) e historial, incluir en su estado vacío de stock un acceso directo al módulo de Producción para generar cerveza a granel y emitir confirmación por toast tras embarrilar o anular.

#### Scenario: Estado vacío accionable sin barriles llenos registrados
- **WHEN** no existen registros en `barriles_stock` al abrir `/barriles`
- **THEN** el estado vacío informa que aún no hay barriles llenos e incluye un enlace directo hacia `/produccion`

### Requirement: Filtros sincronizados, guard saving y modal accesible en Barriles
`BarrilesView.vue` SHALL sincronizar sus refs de filtro con `store.filters` al remontar, aplicar `if (store.saving) return` en submits, reutilizar `CAPACIDADES_BARRIL` y usar el modal de anulación accesible compartido (`Escape`, backdrop, foco).

#### Scenario: Reutilización del modal de anulación con teclado
- **WHEN** el usuario abre el modal de anulación en `/barriles` y presiona `Escape`
- **THEN** el modal se cierra sin ejecutar la anulación

### Requirement: Consulta individual de embarrilado y cota de cantidad
El módulo `barriles` SHALL exponer `GET /api/barriles/embarrilados/{id}` (alineado con el header `Location` de `POST /api/barriles/embarrilar`), acotar `cantidadBarriles` a `@Max(10000)` y registrar `created_by` y `anulado_por`.

#### Scenario: Consulta del embarrilado recién creado vía Location
- **WHEN** el cliente crea un embarrilado y realiza `GET /api/barriles/embarrilados/{id}`
- **THEN** el sistema responde HTTP `200 OK` con el detalle del embarrilado, o `404 Not Found` si no existe

### Requirement: Paginación acotada compatible en el historial de embarrilados
`GET /api/barriles/embarrilados` SHALL aceptar `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo un JSON array compatible y los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de embarrilados
- **WHEN** el cliente consulta `GET /api/barriles/embarrilados?page=0&size=2` existiendo más de 2 registros
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de hasta `2` elementos y los headers `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de paginación inválida en embarrilados
- **WHEN** el cliente solicita `GET /api/barriles/embarrilados?page=-1` o `size=0`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Consulta de stock por conjunto de cervezas y logging estructurado en Barriles
`BarrilService` SHALL permitir filtrar stock de barriles llenos por un conjunto de `cervezaIds` directamente en consulta SQL (manteniendo el aislamiento sin `JOIN` inter-módulo) y SHALL emitir logs estructurados `SLF4J` al embarrilar y anular embarrilados.

#### Scenario: Consulta de stock con filtro vacío de cervezas
- **WHEN** otro módulo consulta stock de barriles pasando una colección vacía de `cervezaIds`
- **THEN** `BarrilService` devuelve una lista vacía sin ejecutar escaneo completo de `barriles_stock`
