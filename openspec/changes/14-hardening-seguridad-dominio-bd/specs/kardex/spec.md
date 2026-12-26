# Spec Delta — `kardex`

## ADDED Requirements

### Requirement: Aislamiento SQL estricto de Kardex sin JOINs a módulos ajenos
`KardexQueryRepository` SHALL consultar exclusivamente la tabla `kardex_movimientos` (sin `LEFT JOIN` directo a `insumos`, `cervezas` ni `barriles_stock`), resolviendo nombres, unidades y filtros derivados mediante APIs públicas de servicio/SPI.

#### Scenario: Consulta paginada de movimientos manteniendo enriquecimiento
- **WHEN** el cliente consulta `GET /api/kardex` filtrando por `cervezaId` o `capacidadBarrilLitros`
- **THEN** el sistema responde con los nombres, unidades y paginación esperados sin acoplamiento SQL cruzado
