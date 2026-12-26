# Spec Delta — `kardex`

## ADDED Requirements

### Requirement: Etiquetas legibles de origen y formato numérico consistente en Kardex
Las vistas que muestran movimientos de Kardex (`/kardex` y sección de operaciones recientes en `/`) SHALL mostrar etiquetas legibles compartidas para `origenTipo` (por ejemplo, `Anulación embarrilado` en lugar de `ANULACION_EMBARRILADO`), cantidades en formato localizado `es-CL` con alineación tabular (`tabular-nums`) y badge discreto neutro para modo de solo lectura.

#### Scenario: Lectura homogénea de movimientos en Dashboard y Kardex
- **WHEN** existe un movimiento `ANULACION_EMBARRILADO` visible tanto en `/` como en `/kardex`
- **THEN** ambas vistas presentan la misma etiqueta legible y el mismo formato numérico localizado
