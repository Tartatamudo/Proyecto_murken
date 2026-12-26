# Spec Canónica — `cervezas`

## Purpose

Gestiona el catálogo maestro de cervezas a granel medidas en litros y su saldo global único en la tabla `cervezas`, excluyendo botellas, latas u otros formatos de envasado.

## Requirements

### Requirement: Saldo global a granel e inicialización en cero
El sistema MUST mantener un único saldo global a granel en litros (`stock_litros`) por cada cerveza, inicializado en `0.000` al momento de su creación y sin permitir valores negativos.

#### Scenario: Cerveza nace con stock cero litros
- **WHEN** se registra una nueva cerveza válida mediante `POST /api/cervezas`
- **THEN** la cerveza se persiste con `stock_litros = 0.000` y `activo = true`

### Requirement: Aislamiento modular y contratos REST de cervezas
El módulo `cervezas` SHALL exponer su catálogo únicamente por `/api/cervezas` (`GET`, `POST`, `PUT`, `PATCH /estado`) y proveer `CervezaService` para actualizar litros dentro de `@Transactional`.

#### Scenario: Prohibición de editar litros manualmente en CRUD
- **WHEN** se actualiza una cerveza mediante `PUT /api/cervezas/{id}`
- **THEN** el sistema actualiza `nombre` y `estilo` manteniendo intacto `stock_litros`

### Requirement: Gestión CRUD de cervezas a granel vía API REST y UI
El sistema SHALL permitir listar (con filtros `activo` y `q`), obtener detalle por `id`, crear (`POST /api/cervezas`), editar (`PUT /api/cervezas/{id}`) y activar/desactivar (`PATCH /api/cervezas/{id}/estado`) cervezas en `/api/cervezas` y `/cervezas`.

#### Scenario: Alta exitosa de cerveza a granel
- **WHEN** el usuario envía `POST /api/cervezas` con `nombre` único y `estilo` opcional
- **THEN** el sistema responde HTTP `201 Created` con `stockLitros = 0.000` y `activo = true`

#### Scenario: Rechazo por nombre duplicado
- **WHEN** se envía `POST /api/cervezas` o `PUT /api/cervezas/{id}` con un `nombre` ya existente
- **THEN** el sistema responde HTTP `409 Conflict` con formato `ProblemDetail`

### Requirement: Servicio interno de litros a granel con bloqueo pesimista
El módulo `cervezas` SHALL exponer `CervezaService` con `aumentarStockLitros` y `descontarStockLitros` usando bloqueo `FOR UPDATE` para consumo transaccional de `produccion`, `ventas` y `barriles`.

#### Scenario: Rechazo de descuento cuando faltan litros a granel
- **WHEN** otro módulo invoca `descontarStockLitros` con una cantidad superior a `stockLitros`
- **THEN** la operación lanza excepción de dominio sin alterar `stockLitros`

### Requirement: Exclusión mutua en edición y cambio de estado concurrente de cervezas
El módulo `cervezas` MUST adquirir bloqueo exclusivo (`FOR UPDATE`) sobre el registro de la cerveza al actualizar metadatos (`PUT /api/cervezas/{id}`) o cambiar estado (`PATCH /api/cervezas/{id}/estado`) para evitar sobrescribir `stock_litros` ante producciones, embarrilados o ventas simultáneas.

#### Scenario: Edición concurrente de estilo durante una venta a granel simultánea
- **WHEN** una transacción actualiza metadatos vía `CervezaService.actualizar` mientras otra transacción descuenta litros vía `CervezaService.descontarStockLitros` sobre la misma cerveza
- **THEN** las escrituras se serializan mediante bloqueo de fila, manteniendo `stockLitros` exactamente igual al saldo reflejado en Kardex

### Requirement: Guard de doble envío, toasts y A11y en Cervezas
`CervezasView.vue` SHALL aplicar `if (store.saving) return` al inicio de cada submit, mostrar toasts consistentes en creación/edición/cambio de estado y proveer modal accesible (`Escape`, backdrop, foco) junto con `role="alert"`, `aria-invalid`/`aria-describedby` y `scope="col"`.

#### Scenario: Doble clic en guardar cerveza no duplica la petición
- **WHEN** el formulario de cerveza se envía mientras `store.saving` es `true`
- **THEN** el handler aborta inmediatamente sin emitir una segunda petición HTTP

### Requirement: Unicidad case-insensitive en BD para nombres de cervezas
La tabla `cervezas` SHALL imponer un índice único sobre `LOWER(nombre)`, y cualquier colisión concurrente SHALL responder HTTP `409 Conflict` en formato `ProblemDetail`.

#### Scenario: Alta concurrente de cerveza con nombre duplicado case-insensitive
- **WHEN** dos solicitudes intentan crear `"Amber Ale"` y `"amber ale"` simultáneamente
- **THEN** la restricción única impide el duplicado y la solicitud en conflicto recibe HTTP `409 Conflict`
