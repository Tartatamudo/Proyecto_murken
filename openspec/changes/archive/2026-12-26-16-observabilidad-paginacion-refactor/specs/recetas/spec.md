# Spec Delta

## ADDED Requirements

### Requirement: Filtro por texto de recetas ejecutado en base de datos
`RecetaService.listar(activa, cervezaId, q)` SHALL aplicar el filtro `q` (búsqueda parcial insensible a mayúsculas sobre `nombre`) directamente en la consulta SQL de `RecetaRepository` en lugar de filtrar en memoria.

#### Scenario: Búsqueda case-insensitive de recetas por texto
- **WHEN** el cliente consulta `GET /api/recetas?q=ipa`
- **THEN** el sistema devuelve únicamente las recetas cuyo nombre contiene `ipa` sin importar mayúsculas, filtradas desde la base de datos y enriquecidas solo con las cervezas e insumos referenciados
