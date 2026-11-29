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
