# Spec Canónica — `produccion`

## Purpose

Ejecuta en un clic («Preparar») la producción atómica de cerveza a granel desde una receta en `producciones` y `produccion_insumos`, validando en bloque todos los insumos y abortando sin mover stock si falta cualquiera.

## Requirements

### Requirement: Ejecución atómica de «Preparar» con validación en bloque
El sistema MUST validar en bloque todos los insumos de la receta en `POST /api/producciones/preparar`; si todos alcanzan, descuenta cada insumo, suma `litrosRendimiento` a la cerveza a granel, registra salidas/entrada en Kardex y evalúa alertas dentro de la misma `@Transactional`.

#### Scenario: Preparación exitosa desde receta
- **WHEN** el usuario ejecuta `POST /api/producciones/preparar` y todos los insumos tienen saldo suficiente
- **THEN** el sistema responde HTTP `201 Created`, descuenta insumos, suma los litros de la receta a la cerveza y registra todos los movimientos en Kardex

### Requirement: Aborto total y detalle exacto de faltantes ante stock insuficiente
Si uno o más insumos de la receta tienen saldo disponible menor al requerido, el sistema MUST abortar sin modificar ningún saldo, sin crear producción ni movimientos en Kardex, devolviendo HTTP `409 Conflict` con la lista completa `faltantes[]`.

#### Scenario: Falta uno o más insumos al presionar «Preparar»
- **WHEN** al menos un insumo requerido supera su `stock_actual` al invocar `POST /api/producciones/preparar`
- **THEN** el sistema responde HTTP `409 Conflict` indicando cada insumo faltante (`insumoId`, `nombre`, `unidadMedida`, `requerido`, `disponible`, `faltante`) y los saldos permanecen intactos

### Requirement: Previsualización de disponibilidad e historial de preparaciones
El sistema SHALL exponer `GET /api/producciones` (filtrable por `recetaId`, `cervezaId`, `desde`, `hasta`), `GET /api/producciones/{id}` y `GET /api/producciones/previsualizar/{recetaId}` para consultar disponibilidad sin modificar stock.

#### Scenario: Previsualización detecta faltantes antes de preparar
- **WHEN** se consulta `GET /api/producciones/previsualizar/{recetaId}` y faltan ingredientes
- **THEN** el sistema responde HTTP `200 OK` con `puedePreparar = false` y el detalle completo `faltantes[]`

### Requirement: Botón «Preparar» y despliegue claro de faltantes en frontend
La vista `/produccion` SHALL mostrar recetas activas con su botón «Preparar»; ante HTTP `409` debe renderizar una tabla con cada insumo faltante (`requerido`, `disponible`, `faltante`) y ante `201` actualizar historial y alertas activas.

#### Scenario: Visualización de faltantes tras respuesta 409 en «Preparar»
- **WHEN** el usuario hace clic en «Preparar» y el backend retorna `409 Conflict` con `faltantes[]`
- **THEN** la interfaz muestra la tabla de faltantes sin recargar ni perder la selección de receta

### Requirement: Flujo guiado de «Preparar», estado vacío accionable y feedback en Producción
La vista `/produccion` SHALL destacar el flujo secuencial de selección de receta, verificación previa de disponibilidad de insumos y botón primario «Preparar» con el rendimiento esperado, ofrecer enlace directo a `/recetas` cuando no existan recetas activas y notificar cocciones exitosas vía toast manteniendo el historial de preparaciones actualizado.

#### Scenario: Estado sin recetas activas disponibles para preparar
- **WHEN** no existen recetas activas cargadas en `/produccion`
- **THEN** la vista muestra una guía clara con enlace directo hacia `/recetas` para configurar una fórmula antes de producir

### Requirement: Contrato único, ProblemDetail tipado y navegación reactiva en Producción
El tipo `Produccion` SHALL usar únicamente `stockCervezaResultante`, `produccion/store.ts` SHALL consumir `ProblemDetail` tipado con `faltantes` sin casts y limpiar `error` al iniciar `previsualizar`/`fetchHistorial`, y `ProduccionView.vue` SHALL observar `route.query.recetaId` y sincronizar filtros al remontar.

#### Scenario: Cambio de query param recetaId estando ya en Producción
- **WHEN** el usuario navega a `/produccion?recetaId=<otroId>` sin desmontar la vista
- **THEN** `ProduccionView.vue` detecta el cambio mediante `watch` y ejecuta la previsualización de la nueva receta

### Requirement: Coherencia de previsualización, bloqueo de receta e integridad en Producción
El sistema SHALL validar que receta, cerveza e insumos estén activos tanto en `previsualizar()` como en `preparar()`, bloquear la receta en preparación, imponer `UNIQUE (produccion_id, insumo_id)` en BD y registrar `created_by`.

#### Scenario: Previsualización de receta con cerveza inactiva
- **WHEN** el usuario previsualiza una receta activa cuya cerveza está inactiva
- **THEN** `puedePreparar` es `false`, coincidiendo con el rechazo de `POST /api/producciones/preparar`

### Requirement: Paginación acotada compatible en el historial de producciones
`GET /api/producciones` SHALL aceptar `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo un JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada del historial de producciones
- **WHEN** el cliente consulta `GET /api/producciones?page=0&size=2` existiendo más de 2 producciones
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de parámetros de paginación inválidos en producciones
- **WHEN** el cliente consulta `GET /api/producciones?size=101`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Carga en lote sin N+1 ni full-table scans en Producción
`ProduccionService.previsualizar()` SHALL obtener los insumos de la receta en una sola consulta en lote por IDs (sin invocar `obtenerPorId` en bucle), y `ProduccionService.listar()` SHALL cargar únicamente las recetas, cervezas e insumos referenciados por la página resultante.

#### Scenario: Previsualización de receta con múltiples insumos sin N+1
- **WHEN** el usuario consulta `GET /api/producciones/previsualizar/{recetaId}` para una receta con varios insumos
- **THEN** el servicio resuelve los saldos actuales mediante una única carga por lote y devuelve la misma evaluación de faltantes e inactividad

### Requirement: Logging estructurado en preparación y faltantes de Producción
`ProduccionService.preparar()` SHALL registrar con `SLF4J` un evento estructurado informativo al completar una producción y un evento de advertencia cuando se rechace por faltantes de insumos, sin alterar el rollback atómico ni filtrar datos sensibles.

#### Scenario: Registro de advertencia ante producción rechazada por faltantes
- **WHEN** `POST /api/producciones/preparar` falla por falta de uno o más insumos
- **THEN** el sistema responde HTTP `409 Conflict` con `faltantes[]`, no modifica stock ni Kardex y emite un log estructurado `WARN` con la receta y cantidad de faltantes
