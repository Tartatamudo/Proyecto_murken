# Spec Canónica — `recetas`

## Purpose

Define las recetas de producción en `recetas` y `receta_insumos`, indicando la cerveza a granel objetivo, los insumos con sus cantidades requeridas y cuántos litros rinde cada preparación.

## Requirements

### Requirement: Integridad estructural de recetas e ingredientes
El sistema MUST garantizar que cada receta pertenezca a una cerveza existente, tenga `litros_rendimiento > 0`, incluya al menos un insumo con `cantidad > 0` y no repita el mismo `insumo_id` dentro de una misma receta.

#### Scenario: Rechazo de receta sin insumos o con insumo repetido
- **WHEN** se envía `POST /api/recetas` o `PUT /api/recetas/{id}` con lista de insumos vacía o con `insumoId` duplicado
- **THEN** el sistema responde HTTP `400 Bad Request` sin persistir cambios

### Requirement: Contratos REST y consulta interna para producción
El módulo `recetas` SHALL exponer `/api/recetas` (`GET`, `GET /{id}`, `POST`, `PUT`, `PATCH /estado`) y proveer `RecetaService.obtenerRecetaParaProduccion(recetaId)` para el módulo `produccion`.

#### Scenario: Consulta de receta con sus insumos detallados
- **WHEN** se consulta `GET /api/recetas` o `GET /api/recetas/{id}`
- **THEN** el sistema devuelve HTTP `200 OK` incluyendo `cervezaNombre`, `litrosRendimiento` y la lista `insumos[]`

### Requirement: Gestión CRUD de recetas con reemplazo transaccional de ingredientes
El sistema SHALL permitir crear y editar recetas con múltiples insumos en una sola operación `@Transactional`, validando existencia de cerveza e insumos mediante sus servicios públicos.

#### Scenario: Edición exitosa reemplazando líneas de ingredientes
- **WHEN** el usuario envía `PUT /api/recetas/{id}` con una lista actualizada de insumos válidos
- **THEN** el sistema responde HTTP `200 OK` reflejando las nuevas líneas en `receta_insumos` sin afectar producciones históricas

### Requirement: Editor dinámico de ingredientes y acceso a producción en UI
La vista `/recetas` SHALL permitir agregar y quitar filas de insumos impidiendo seleccionar insumos repetidos y ofrecer acceso directo al flujo de preparación en `/produccion`.

#### Scenario: Prevención de insumo duplicado en el formulario de receta
- **WHEN** el usuario intenta añadir un insumo ya seleccionado en otra línea de la receta
- **THEN** la interfaz bloquea el duplicado e informa al usuario antes de enviar

### Requirement: Guard de doble envío, toasts y A11y en Recetas
`RecetasView.vue` SHALL aplicar `if (store.saving) return` al inicio de cada submit, mostrar toasts consistentes en creación/edición/cambio de estado y proveer modal accesible (`Escape`, backdrop, foco) junto con `role="alert"`, `aria-invalid`/`aria-describedby` y `scope="col"`.

#### Scenario: Cierre accesible del modal de receta con Escape
- **WHEN** el modal de receta está abierto y el usuario presiona `Escape`
- **THEN** el modal se cierra y devuelve el foco al control que lo abrió

### Requirement: Unicidad case-insensitive y control de concurrencia en recetas
La tabla `recetas` SHALL imponer un índice único sobre `LOWER(nombre)` y una columna `version` (`@Version`), y las modificaciones concurrentes SHALL protegerse con bloqueo optimista y pesimista (`findByIdForUpdate`).

#### Scenario: Actualización concurrente de la misma receta
- **WHEN** dos operaciones intentan modificar o preparar la misma receta en paralelo
- **THEN** se serializa el acceso sin *lost updates* ni estado inconsistente

### Requirement: Filtro por texto de recetas ejecutado en base de datos
`RecetaService.listar(activa, cervezaId, q)` SHALL aplicar el filtro `q` (búsqueda parcial insensible a mayúsculas sobre `nombre`) directamente en la consulta SQL de `RecetaRepository` en lugar de filtrar en memoria.

#### Scenario: Búsqueda case-insensitive de recetas por texto
- **WHEN** el cliente consulta `GET /api/recetas?q=ipa`
- **THEN** el sistema devuelve únicamente las recetas cuyo nombre contiene `ipa` sin importar mayúsculas, filtradas desde la base de datos y enriquecidas solo con las cervezas e insumos referenciados
