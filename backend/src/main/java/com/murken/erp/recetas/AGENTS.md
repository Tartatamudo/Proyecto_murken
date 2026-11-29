# Módulo Backend: `recetas`

## Fuente Única de Verdad
- Lee [openspec/specs/recetas/spec.md](../../../../../../../openspec/specs/recetas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — Medium**.

## Territorio Permitido
- Código: `com.murken.erp.recetas.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/recetas/`

## Reglas de Aislamiento y Dominio
- **Tablas propias**: `recetas`, `receta_insumos`.
- **Consume**: `CervezaService` e `InsumoService` (validación de existencia).
- **Expone**: `RecetaService.obtenerRecetaParaProduccion(recetaId)` (solo lectura para `produccion`).
- **Endpoints**: `GET /api/recetas`, `GET /api/recetas/{id}`, `POST /api/recetas`, `PUT /api/recetas/{id}`, `PATCH /api/recetas/{id}/estado`.
- **Invariantes**: mínimo 1 insumo, sin insumos duplicados, cantidades `> 0`, `litros_rendimiento > 0`.
