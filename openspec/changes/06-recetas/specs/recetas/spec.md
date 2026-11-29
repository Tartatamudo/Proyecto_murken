# Spec Delta — `recetas`

## ADDED Requirements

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
