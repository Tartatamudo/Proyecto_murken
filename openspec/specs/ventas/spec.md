# Spec Canónica — `ventas`

## Purpose

Registra las ventas de cerveza en las dos modalidades permitidas (`GRANEL` en litros y `BARRIL` lleno de `20`, `30` o `50 L`) guardando precio unitario y precio total en `ventas`, descontando stock y soportando anulación atómica.

## Requirements

### Requirement: Registro atómico de ventas a granel y en barriles llenos
El sistema MUST permitir registrar ventas en `POST /api/ventas` soportando `tipoVenta = GRANEL` (descuenta `cervezas.stock_litros` y registra `SALIDA` de `CERVEZA`) y `tipoVenta = BARRIL` (descuenta `barriles_stock.cantidad_llenos` y registra `SALIDA` de `BARRIL`), guardando `precioUnitario` y `precioTotal` dentro de `@Transactional`.

#### Scenario: Rechazo de venta por saldo insuficiente
- **WHEN** los litros a granel o la cantidad de barriles llenos solicitados superan el stock disponible
- **THEN** el sistema responde HTTP `409 Conflict` con detalle de disponibilidad sin modificar stock ni Kardex

### Requirement: Anulación de venta con devolución de stock
El sistema SHALL permitir anular una venta `ACTIVA` mediante `POST /api/ventas/{id}/anular` con `motivo` obligatorio, devolviendo los litros a granel o los barriles llenos según `tipoVenta` y registrando `ENTRADA` (`ANULACION_VENTA`) en Kardex.

#### Scenario: Anulación exitosa de venta en barril
- **WHEN** se anula una venta `ACTIVA` de modalidad `BARRIL` con motivo válido
- **THEN** el sistema devuelve `cantidad_barriles` a `barriles_stock` y registra `ENTRADA` en `kardex_movimientos`

### Requirement: Consulta filtrable y consistencia de modalidad en ventas
El sistema SHALL permitir consultar ventas por `cervezaId`, `tipoVenta`, `estado` y fechas mediante `GET /api/ventas` y `GET /api/ventas/{id}`, validando en `POST /api/ventas` que `BARRIL` use capacidad en `{20, 30, 50}` y calcule `litros = capacidadBarrilLitros * cantidadBarriles`.

#### Scenario: Rechazo de venta ya anulada
- **WHEN** se invoca `POST /api/ventas/{id}/anular` sobre una venta cuyo `estado` ya es `ANULADA`
- **THEN** el sistema responde HTTP `409 Conflict` sin volver a devolver stock

### Requirement: Formulario dual (granel / barriles) e historial en frontend
La vista `/ventas` SHALL ofrecer selector de modalidad (`GRANEL` | `BARRIL`), cálculo asistido de `precioUnitario` ↔ `precioTotal`, errores claros ante `409` y botón de anulación con motivo.

#### Scenario: Cambio de modalidad entre granel y barriles en formulario
- **WHEN** el usuario selecciona modalidad `BARRIL` en `/ventas`
- **THEN** el formulario solicita capacidad (`20 / 30 / 50 L`) y cantidad de barriles en lugar de litros libres

### Requirement: Validación matemática del precio total en ventas a granel y en barriles
Al registrar una venta (`POST /api/ventas`), el sistema SHALL validar que `precioTotal` coincida con `litros × precioUnitario` (para `tipoVenta = GRANEL`) o `cantidadBarriles × precioUnitario` (para `tipoVenta = BARRIL`), redondeado con `RoundingMode.HALF_UP` a 2 decimales dentro de una tolerancia máxima de `±0.01`.

#### Scenario: Rechazo de venta con precioTotal inconsistente
- **WHEN** el cliente envía `POST /api/ventas` con `tipoVenta = GRANEL`, `litros = 15.000`, `precioUnitario = 2500.00` y `precioTotal = 1.00`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail` informando el error sobre `precioTotal` sin descontar stock ni registrar en Kardex

### Requirement: Flujo operativo en dos columnas y confirmación toast en Ventas
La vista `/ventas` SHALL organizar el formulario de venta (`GRANEL` / `BARRIL`) e historial en disposición de dos columnas en pantallas amplias para facilitar la consulta simultánea, mostrar montos y litros en formato localizado `es-CL` (`tabular-nums`) y confirmar ventas o anulaciones mediante notificación toast sin desplazar el formulario.

#### Scenario: Registro exitoso en escritorio manteniendo historial visible
- **WHEN** el usuario registra o anula una venta en `/ventas`
- **THEN** el historial permanece inmediatamente visible junto al formulario y la confirmación aparece mediante notificación toast no intrusiva

### Requirement: Filtros sincronizados, guard saving y cálculo bidireccional en Ventas
`VentasView.vue` SHALL sincronizar sus refs de filtro con `store.filters` al remontar, aplicar `if (store.saving) return` en submits, resolver cálculo bidireccional al ingresar `precioTotal` antes que `cantidad` y usar el modal de anulación accesible compartido.

#### Scenario: Remontar Ventas preserva los controles alineados al store
- **WHEN** el usuario aplica filtros, navega a otra vista y vuelve a `/ventas`
- **THEN** los controles de filtro muestran exactamente el estado activo de `store.filters`

### Requirement: Bloqueo de cerveza y validación de estado en Ventas
Al registrar una venta `GRANEL` o `BARRIL`, el sistema SHALL bloquear la cerveza (`PESSIMISTIC_WRITE`) y validar `activo == true` dentro del lock, registrando `created_by` y `anulado_por`.

#### Scenario: Venta de barril sobre cerveza desactivada concurrentemente
- **WHEN** una venta `BARRIL` coincide con la desactivación de su cerveza
- **THEN** el sistema rechaza la venta dentro del lock sin descontar barriles ni registrar Kardex

### Requirement: Validación estricta de litros y tope de barriles en Ventas
Cuando `tipoVenta` sea `BARRIL`, el sistema SHALL rechazar `litros != null` con HTTP `400 Bad Request` y SHALL acotar `cantidadBarriles` a un máximo de `10000`.

#### Scenario: Venta en modalidad BARRIL con litros explícitos
- **WHEN** el cliente envía una venta `BARRIL` incluyendo `litros: 50`
- **THEN** el sistema responde HTTP `400 Bad Request` indicando que `litros` solo aplica a `GRANEL`

### Requirement: Paginación acotada compatible en el historial de ventas
`GET /api/ventas` SHALL aceptar los parámetros opcionales `page` (por defecto `0`, mínimo `0`) y `size` (por defecto `50`, entre `1` y `100`), devolviendo el cuerpo como JSON array compatible y exponiendo los encabezados `X-Page`, `X-Size`, `X-Total-Count` y `X-Total-Pages`.

#### Scenario: Consulta paginada de ventas con encabezados de paginación
- **WHEN** el cliente consulta `GET /api/ventas?page=0&size=2` existiendo más de 2 ventas registradas
- **THEN** el sistema responde HTTP `200 OK` con un arreglo JSON de tamaño `2` y los headers `X-Page: 0`, `X-Size: 2`, `X-Total-Count` y `X-Total-Pages`

#### Scenario: Rechazo de tamaño de página excesivo en ventas
- **WHEN** el cliente envía `GET /api/ventas?size=200`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`

### Requirement: Parseo centralizado de fechas y logging estructurado en Ventas
`GET /api/ventas` SHALL interpretar `desde` y `hasta` mediante la utilidad compartida de fechas, y `VentaService` SHALL registrar eventos estructurados `SLF4J` al registrar ventas (`GRANEL` o `BARRIL`) y al anularlas, sin datos sensibles.

#### Scenario: Fecha inválida en filtro de ventas
- **WHEN** el cliente consulta `GET /api/ventas?hasta=no-es-fecha`
- **THEN** el sistema responde HTTP `400 Bad Request` en formato `ProblemDetail`
