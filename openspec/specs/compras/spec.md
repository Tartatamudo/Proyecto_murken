# Spec Canónica — `compras`

## Purpose

Registra las compras de insumos con cantidad, costo unitario y costo total en `compras`, aumentando el saldo global del insumo, registrando la entrada en Kardex y reevaluando alertas; soporta anulación con reversión atómica.

## Requirements

### Requirement: Registro atómico de compras de insumos
El sistema MUST permitir registrar una compra válida mediante `POST /api/compras` aumentando `insumos.stock_actual`, insertando una `ENTRADA` en `kardex_movimientos` (`origen_tipo = COMPRA`) y reevaluando la alerta del insumo dentro de la misma `@Transactional`.

#### Scenario: Compra exitosa aumenta stock y resuelve alerta
- **WHEN** el usuario registra `POST /api/compras` con `insumoId` activo, `cantidad > 0`, `costoUnitario >= 0` y `costoTotal >= 0`
- **THEN** el sistema responde HTTP `201 Created` con el `stockResultante` actualizado, movimiento `COMPRA` en Kardex y alerta reevaluada

### Requirement: Anulación de compra con protección contra saldo negativo
El sistema SHALL permitir anular una compra `ACTIVA` mediante `POST /api/compras/{id}/anular` con `motivo` obligatorio solo si `insumos.stock_actual >= compra.cantidad`, descontando el stock, registrando `SALIDA` (`ANULACION_COMPRA`) en Kardex y reevaluando alertas.

#### Scenario: Rechazo de anulación cuando el stock ya fue consumido
- **WHEN** se intenta anular una compra cuya `cantidad` supera el `stock_actual` disponible del insumo
- **THEN** el sistema responde HTTP `409 Conflict` sin modificar la compra, el stock ni el Kardex

### Requirement: Consulta filtrable e historial de compras
El sistema SHALL permitir consultar compras mediante `GET /api/compras` (filtros `insumoId`, `estado`, `desde`, `hasta`) y `GET /api/compras/{id}` ordenadas por `fecha DESC`, exponiendo `costoUnitario`, `costoTotal`, `estado` y datos de anulación.

#### Scenario: Rechazo de compra sobre insumo inactivo o inexistente
- **WHEN** se envía `POST /api/compras` con un `insumoId` inexistente o inactivo
- **THEN** el sistema responde HTTP `404 Not Found` o `409 Conflict` sin alterar inventarios

### Requirement: Interfaz de registro y anulación de compras
La vista `/compras` SHALL ofrecer un formulario con selector de insumos activos, cálculo asistido entre `costoUnitario` y `costoTotal`, historial filtrable y diálogo de anulación con motivo, refrescando el badge global de alertas tras cada operación.

#### Scenario: Anulación exitosa desde la interfaz de compras
- **WHEN** el usuario confirma la anulación de una compra activa ingresando el `motivo`
- **THEN** la aplicación llama a `POST /api/compras/{id}/anular`, actualiza el listado a `ANULADA` y refresca `useAlertasStore`

### Requirement: Validación matemática del costo total en compras
Al registrar una compra (`POST /api/compras`), el sistema SHALL validar que `costoTotal` coincida con `cantidad × costoUnitario` redondeado con `RoundingMode.HALF_UP` a 2 decimales dentro de una tolerancia máxima de `±0.01`, rechazando discrepancias mayores sin alterar inventarios.

#### Scenario: Rechazo de compra con costoTotal inconsistente
- **WHEN** el cliente envía `POST /api/compras` con `cantidad = 10.000`, `costoUnitario = 1200.00` y `costoTotal = 1.00`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail` informando el error sobre `costoTotal` sin modificar stock ni Kardex

### Requirement: Flujo operativo de dos columnas, preselección y feedback no intrusivo en Compras
La vista `/compras` SHALL presentar en escritorio una disposición balanceada que mantenga visible el formulario de registro junto al historial reciente sin empujar la tabla fuera de pantalla, aceptar el query param opcional `?insumoId=` para preseleccionar un insumo activo desde el Dashboard, y confirmar operaciones mediante notificación tipo toast además de formato monetario `es-CL`.

#### Scenario: Preselección automática desde enlace de alerta en Dashboard
- **WHEN** el usuario navega a `/compras?insumoId=<id>` para un insumo activo existente
- **THEN** el selector del formulario inicializa automáticamente ese insumo para registrar su compra

### Requirement: Fechas locales Chile, filtros sincronizados y cálculo bidireccional en Compras
`compras/store.ts` SHALL evaluar `matchesCurrentFilter` usando fecha local `America/Santiago` (nunca `.slice(0, 10)` sobre UTC), `ComprasView.vue` SHALL sincronizar sus filtros con `store.filters` al remontar, aplicar `if (store.saving) return`, resolver cálculo bidireccional al ingresar `costoTotal` antes que `cantidad` y usar el modal de anulación accesible compartido.

#### Scenario: Compra tardía en UTC comparada contra filtro local Chile
- **WHEN** una compra tiene timestamp UTC del día siguiente pero corresponde al día actual en `America/Santiago`
- **THEN** `matchesCurrentFilter` la clasifica con su fecha local en `America/Santiago`

### Requirement: Bloqueo atómico de insumo y validación de estado en Compras
Al registrar una compra, el sistema SHALL bloquear el insumo (`PESSIMISTIC_WRITE`) y validar `activo == true` dentro del mismo bloqueo, registrando además `created_by` y `anulado_por` al anular.

#### Scenario: Desactivación concurrente del insumo al registrar compra
- **WHEN** una compra intenta registrarse mientras otra transacción desactiva el insumo
- **THEN** si el insumo queda inactivo antes de adquirir el lock, la compra es rechazada sin alterar stock ni Kardex

### Requirement: Evaluación de alertas desacoplada por evento en Compras
El módulo `compras` SHALL delegar la evaluación de alertas exclusivamente al evento `InsumoStockModificadoEvent` sin invocar manualmente `AlertaService.evaluarInsumo` de forma duplicada.

#### Scenario: Registro de compra dispara una única evaluación de alerta
- **WHEN** se confirma o anula una compra
- **THEN** el cambio de stock del insumo dispara una sola evaluación de alerta vía evento dentro de la transacción

### Requirement: Paginación acotada compatible en el historial de compras
`GET /api/compras` SHALL aceptar los parámetros opcionales `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo el cuerpo como JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de compras con encabezados de paginación
- **WHEN** el cliente consulta `GET /api/compras?page=0&size=2` existiendo más de 2 compras registradas
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page: 0`, `X-Size: 2`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de parámetros de paginación fuera de rango en compras
- **WHEN** el cliente envía `GET /api/compras?page=-1` o `GET /api/compras?size=101`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Parseo centralizado de fechas y logging estructurado en Compras
`GET /api/compras` SHALL interpretar los filtros `desde` y `hasta` usando la utilidad compartida de fechas (ISO-8601 o `YYYY-MM-DD`), y `CompraService` SHALL registrar eventos estructurados `SLF4J` al registrar y anular compras sin incluir secretos ni datos sensibles.

#### Scenario: Filtro de fecha inválido en compras
- **WHEN** el cliente consulta `GET /api/compras?desde=fecha-invalida`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail` emitido por el manejador global
