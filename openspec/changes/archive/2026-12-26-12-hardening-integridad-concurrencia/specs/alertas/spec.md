# Spec Delta — `alertas`

## ADDED Requirements

### Requirement: Garantía estricta de no-nulidad en restricción SQL de alertas activas
El esquema de base de datos de `alertas_stock` MUST exigir explícitamente `activa_insumo_id IS NOT NULL` cuando `estado = 'ACTIVA'`, además de `activa_insumo_id = insumo_id` y restricción `UNIQUE(activa_insumo_id)`, cerrando cualquier resquicio de lógica trivaluada SQL con valores nulos.

#### Scenario: Rechazo directo en PostgreSQL de alerta ACTIVA con activa_insumo_id nulo
- **WHEN** se intenta insertar en `alertas_stock` una fila con `estado = 'ACTIVA'` y `activa_insumo_id = NULL`
- **THEN** la base de datos rechaza la inserción por violación del constraint `chk_alertas_estado`
