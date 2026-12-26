# Spec Delta — `produccion`

## ADDED Requirements

### Requirement: Previsualización de disponibilidad e historial de preparaciones
El sistema SHALL exponer `GET /api/producciones` (filtrable por `recetaId`, `cervezaId`, `desde`, `hasta`), `GET /api/producciones/{id}` y `GET /api/producciones/previsualizar/{recetaId}` para consultar disponibilidad sin modificar stock.

#### Scenario: Previsualización detecta faltantes antes de preparar
- **WHEN** se consulta `GET /api/producciones/previsualizar/{recetaId}` y faltan ingredientes
- **THEN** el sistema responde HTTP `200 OK` con `puedePreparar = false` y el detalle completo `faltantes[]`

### Requirement: Botón «Preparar» y despliegue claro de faltantes en frontend
La vista `/produccion` SHALL mostrar recetas activas con su botón «Preparar»; ante HTTP `409` debe renderizar una tabla con cada insumo faltante (`requerido`, `disponible`, `faltante`) y ante `201` actualizar historial y alertas activas.

#### Scenario: Visualización de faltantes tras respuesta 409 en «Preparar»
- **WHEN** el usuario hace clic en «Preparar» y el backend retorna `409 Conflict` con `faltantes[]`
- **THEN** la interfaz muestra la tabla de faltantes sin recargar ni perder la selección de receta
