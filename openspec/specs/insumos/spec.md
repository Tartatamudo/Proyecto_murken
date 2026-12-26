# Spec Canónica — `insumos`

## Purpose

Gestiona el catálogo maestro de materias primas e insumos cerveceros con su unidad de medida cerrada, stock mínimo configurable y saldo global único en la tabla `insumos`.

## Requirements

### Requirement: Saldo global único e inicialización de insumos
El sistema MUST mantener un único saldo global por insumo (`stock_actual`) inicializado en `0` y expresado únicamente en una unidad de medida cerrada (`kg`, `g`, `L`, `mL`, `unidad`).

#### Scenario: Insumo nace con stock cero
- **WHEN** se registra un nuevo insumo válido mediante `POST /api/insumos`
- **THEN** el insumo se persiste con `stock_actual = 0.000` y `activo = true`

### Requirement: Aislamiento modular y contratos REST de insumos
El módulo `insumos` SHALL exponer su catálogo únicamente mediante `/api/insumos` (`GET`, `POST`, `PUT`, `PATCH /estado`) y proveer `InsumoService` para que otros módulos actualicen saldos dentro de `@Transactional`.

#### Scenario: Rechazo de unidad de medida fuera de lista cerrada
- **WHEN** se intenta registrar o actualizar un insumo con una unidad distinta de `kg`, `g`, `L`, `mL` o `unidad`
- **THEN** el sistema responde HTTP `400 Bad Request` con detalle de validación en `ProblemDetail`

### Requirement: Gestión CRUD de insumos vía API REST y UI
El sistema SHALL permitir listar (con filtros `activo` y `q`), consultar por `id`, crear (`POST /api/insumos`), actualizar (`PUT /api/insumos/{id}`) y activar o desactivar (`PATCH /api/insumos/{id}/estado`) insumos desde `/api/insumos` y la vista `/insumos`.

#### Scenario: Creación exitosa de insumo con saldo cero
- **WHEN** el usuario envía `POST /api/insumos` con `nombre`, `unidadMedida` válida y `stockMinimo >= 0`
- **THEN** el sistema responde HTTP `201 Created` con `stockActual = 0.000`, `activo = true` y el campo calculado `enAlerta`

#### Scenario: Nombre duplicado al crear o actualizar
- **WHEN** se envía `POST /api/insumos` o `PUT /api/insumos/{id}` con un `nombre` ya existente en otro registro
- **THEN** el sistema responde HTTP `409 Conflict` con formato `ProblemDetail`

### Requirement: Evaluación automática de alerta al modificar stock mínimo
El sistema SHALL evaluar la condición de alerta (`stock_actual <= stock_minimo`) al crear un insumo o actualizar su `stockMinimo`, invocando el servicio de alertas cuando esté disponible sin permitir editar `stock_actual` directamente.

#### Scenario: Edición de stock mínimo sin alterar saldo actual
- **WHEN** el usuario actualiza un insumo mediante `PUT /api/insumos/{id}` enviando un nuevo `stockMinimo`
- **THEN** el sistema conserva intacto `stockActual`, actualiza `stockMinimo` y recalcula `enAlerta`

### Requirement: Servicio interno de saldo con bloqueo pesimista
El módulo `insumos` SHALL exponer `InsumoService` con operaciones `aumentarStock` y `descontarStock` usando bloqueo `FOR UPDATE` para que otros módulos modifiquen saldos de forma atómica sin quedar negativos.

#### Scenario: Rechazo de descuento que dejaría saldo negativo
- **WHEN** otro módulo invoca `descontarStock` por una cantidad mayor a `stockActual`
- **THEN** la operación lanza excepción de dominio sin modificar `stockActual`

### Requirement: Exclusión mutua en edición y cambio de estado concurrente de insumos
El módulo `insumos` MUST adquirir bloqueo exclusivo (`FOR UPDATE`) sobre el registro del insumo al actualizar metadatos (`PUT /api/insumos/{id}`) o cambiar estado (`PATCH /api/insumos/{id}/estado`) para evitar sobrescribir `stock_actual` ante compras, anulaciones o producciones simultáneas.

#### Scenario: Edición concurrente de stock mínimo durante una compra simultánea
- **WHEN** una transacción actualiza `stockMinimo` vía `InsumoService.actualizar` mientras otra transacción ejecuta `InsumoService.aumentarStock` sobre el mismo insumo
- **THEN** las escrituras se serializan mediante bloqueo de fila, conservando el incremento exacto de `stockActual` consistente con Kardex y reevaluando la alerta con ambos cambios aplicados

### Requirement: Semántica uniforme de alertas y búsqueda con debounce en Insumos
La vista `/insumos` SHALL mostrar el badge `En alerta` con semántica roja consistente con `Stock`, `Alertas` y `Dashboard`, aplicar `debounce` en la búsqueda por nombre y formatear `stockActual` y `stockMinimo` con formato localizado legible (`es-CL`, `tabular-nums`).

#### Scenario: Insumo bajo mínimo con indicador visual consistente
- **WHEN** un insumo cumple `stockActual <= stockMinimo` en la tabla de `/insumos`
- **THEN** su badge `En alerta` se renderiza con estilo rojo uniforme en todo el sistema

### Requirement: Sincronización de alertas, guard de doble envío y A11y en Insumos
`insumos/store.ts` SHALL invocar `useAlertasStore().refrescarResumen()` tras `toggleEstado()`, y `InsumosView.vue` SHALL aplicar `if (store.saving) return` en submits, emitir toasts consistentes y garantizar modal accesible (`Escape`, backdrop, foco) con `role="alert"`, `aria-invalid`/`aria-describedby` y `scope="col"`.

#### Scenario: Desactivación de insumo refresca contador global de alertas
- **WHEN** el usuario cambia el estado de un insumo en `/insumos`
- **THEN** la aplicación refresca el resumen de alertas y muestra confirmación vía toast

### Requirement: Unicidad case-insensitive en BD para nombres de insumos
La tabla `insumos` SHALL imponer un índice único sobre `LOWER(nombre)`, y las colisiones concurrentes de unicidad SHALL responder HTTP `409 Conflict` en formato `ProblemDetail`.

#### Scenario: Alta concurrente con distinto uso de mayúsculas
- **WHEN** dos solicitudes intentan registrar simultáneamente `"Malta Pale"` y `"malta pale"`
- **THEN** solo una persiste y la otra recibe HTTP `409 Conflict` con `ProblemDetail`

### Requirement: Inmutabilidad de unidad de medida con stock o historial
El servicio de insumos SHALL rechazar el cambio de `unidadMedida` en `actualizar` cuando el insumo tenga `stockActual > 0` o referencias en compras, recetas o movimientos de Kardex.

#### Scenario: Intento de cambio de unidad en insumo ya utilizado
- **WHEN** el usuario intenta cambiar `unidadMedida` de un insumo con stock positivo o historial operativo
- **THEN** el sistema rechaza la operación con HTTP `409 Conflict` sin modificar la unidad

### Requirement: Política de alertas al desactivar o reactivar un insumo
Al desactivar un insumo, el sistema SHALL resolver su alerta activa preservando el snapshot original; al reactivarlo, SHALL reevaluar su condición de stock mínimo.

#### Scenario: Desactivación de insumo en alerta activa
- **WHEN** se desactiva un insumo que mantiene una alerta `ACTIVA`
- **THEN** la alerta pasa a `RESUELTA` conservando su snapshot original de creación
