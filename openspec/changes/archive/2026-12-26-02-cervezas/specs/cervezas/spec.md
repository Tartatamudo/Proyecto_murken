# Spec Delta — `cervezas`

## ADDED Requirements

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
