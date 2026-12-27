# Spec Canónica — `kardex`

## Purpose

Registra y expone de forma inmutable todas las entradas y salidas de inventario (`INSUMO`, `CERVEZA` a granel y `BARRIL` lleno) generadas por compras, ventas, producción, embarrilados y sus anulaciones.

## Requirements

### Requirement: Bitácora inmutable de movimientos con referencia exclusiva
El sistema MUST registrar cada movimiento en `kardex_movimientos` con exactamente una referencia válida (`insumo_id`, `cerveza_id` o `barril_stock_id`), `tipo_movimiento` (`ENTRADA` | `SALIDA`), `origen_tipo` permitido y `saldo_resultante >= 0`, sin permitir edición ni eliminación.

#### Scenario: Registro de entrada y salida desde servicios internos
- **WHEN** un módulo transaccional invoca `KardexService` dentro de su transacción
- **THEN** se inserta el movimiento con `saldo_resultante` coherente y referencia exclusiva al ítem afectado

### Requirement: Consulta paginada y filtrable de movimientos
El módulo `kardex` SHALL exponer `GET /api/kardex` en modo solo lectura paginado y filtrable por `itemTipo`, `insumoId`, `cervezaId`, `capacidadBarrilLitros`, `tipoMovimiento`, `origenTipo` y rango de fechas.

#### Scenario: Consulta filtrada por origen y rango de fechas
- **WHEN** el usuario consulta `GET /api/kardex` aplicando filtros de tipo e intervalo temporal
- **THEN** el sistema responde HTTP `200 OK` con la página ordenada cronológicamente en orden descendente

### Requirement: API interna de registro en Kardex para los 3 tipos de ítem
El módulo `kardex` SHALL exponer `KardexService` (`registrarEntradaInsumo`, `registrarSalidaInsumo`, `registrarEntradaCerveza`, `registrarSalidaCerveza`, `registrarEntradaBarril`, `registrarSalidaBarril` y `listarRecientes`) para ejecutarse dentro de las transacciones de otros módulos.

#### Scenario: Rechazo de registro con origen o referencia inválida
- **WHEN** se intenta registrar un movimiento con `cantidad <= 0` o más de un identificador de ítem
- **THEN** el sistema rechaza la operación sin persistir el movimiento

### Requirement: Vista paginada de movimientos en frontend
El sistema SHALL presentar en `/kardex` una tabla paginada con filtros por `itemTipo`, `tipoMovimiento`, `origenTipo` y rango de fechas, mostrando fecha, ítem, unidad, movimiento, origen, cantidad y saldo resultante.

#### Scenario: Cambio de filtro y paginación en Kardex
- **WHEN** el usuario selecciona `origenTipo = PRODUCCION` en la vista `/kardex`
- **THEN** la aplicación consulta `GET /api/kardex?origenTipo=PRODUCCION&page=0&size=25` y actualiza la tabla

### Requirement: Etiquetas legibles de origen y formato numérico consistente en Kardex
Las vistas que muestran movimientos de Kardex (`/kardex` y sección de operaciones recientes en `/`) SHALL mostrar etiquetas legibles compartidas para `origenTipo` (por ejemplo, `Anulación embarrilado` en lugar de `ANULACION_EMBARRILADO`), cantidades en formato localizado `es-CL` con alineación tabular (`tabular-nums`) y badge discreto neutro para modo de solo lectura.

#### Scenario: Lectura homogénea de movimientos en Dashboard y Kardex
- **WHEN** existe un movimiento `ANULACION_EMBARRILADO` visible tanto en `/` como en `/kardex`
- **THEN** ambas vistas presentan la misma etiqueta legible y el mismo formato numérico localizado

### Requirement: Filtros sincronizados, guards numéricos y cancelación out-of-order en Kardex
`kardex/api.ts` SHALL validar IDs numéricos con `Number.isFinite`, `KardexView.vue` SHALL sincronizar sus controles con `store.filters` al remontar, y `kardex/store.ts` SHALL cancelar/descartar respuestas *out-of-order* vía `AbortController`.

#### Scenario: IDs NaN son omitidos de la query de Kardex
- **WHEN** `fetchKardexPage` recibe `insumoId: NaN` o `cervezaId: Infinity`
- **THEN** el query string omite dichos parámetros inválidos

### Requirement: Aislamiento SQL estricto de Kardex sin JOINs a módulos ajenos
`KardexQueryRepository` SHALL consultar exclusivamente la tabla `kardex_movimientos` (sin `LEFT JOIN` directo a `insumos`, `cervezas` ni `barriles_stock`), resolviendo nombres, unidades y filtros derivados mediante APIs públicas de servicio/SPI.

#### Scenario: Consulta paginada de movimientos manteniendo enriquecimiento
- **WHEN** el cliente consulta `GET /api/kardex` filtrando por `cervezaId` o `capacidadBarrilLitros`
- **THEN** el sistema responde con los nombres, unidades y paginación esperados sin acoplamiento SQL cruzado

### Requirement: Escritura ligera de Kardex sin consulta posterior descartada
`KardexService.registrarMovimiento()` SHALL retornar la respuesta directamente desde la entidad persistida sin ejecutar un `SELECT` adicional ni *full-table scans* de catálogos tras `saveAndFlush`.

#### Scenario: Registro de movimiento desde módulo transaccional sin SELECT extra
- **WHEN** un servicio transaccional registra una entrada o salida mediante `KardexService`
- **THEN** se inserta exactamente la fila en `kardex_movimientos` y se retorna el DTO sin consultas redundantes de lectura posterior

### Requirement: Enriquecimiento acotado por IDs y parseo centralizado en Kardex
`KardexService.consultar()` y `KardexService.listarRecientes()` SHALL enriquecer nombres y unidades consultando únicamente los `insumoIds`, `cervezaIds` y `barrilStockIds` presentes en la página obtenida, y `KardexController` SHALL reutilizar la utilidad compartida de parseo de fechas.

#### Scenario: Consulta paginada de Kardex sin escaneo completo de catálogos
- **WHEN** el cliente consulta `GET /api/kardex?page=0&size=25`
- **THEN** el sistema enriquece únicamente los identificadores presentes en esos registros manteniendo intactos los nombres, unidades y metadatos de paginación
