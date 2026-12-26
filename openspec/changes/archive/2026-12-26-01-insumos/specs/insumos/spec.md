# Spec Delta — `insumos`

## ADDED Requirements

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
