# Spec Canónica — `produccion`

## Purpose

Ejecuta en un clic («Preparar») la producción atómica de cerveza a granel desde una receta en `producciones` y `produccion_insumos`, validando en bloque todos los insumos y abortando sin mover stock si falta cualquiera.

## Requirements

### Requirement: Ejecución atómica de «Preparar» con validación en bloque
El sistema MUST validar en bloque todos los insumos de la receta en `POST /api/producciones/preparar`; si todos alcanzan, descuenta cada insumo, suma `litrosRendimiento` a la cerveza a granel, registra salidas/entrada en Kardex y evalúa alertas dentro de la misma `@Transactional`.

#### Scenario: Preparación exitosa desde receta
- **WHEN** el usuario ejecuta `POST /api/producciones/preparar` y todos los insumos tienen saldo suficiente
- **THEN** el sistema responde HTTP `201 Created`, descuenta insumos, suma los litros de la receta a la cerveza y registra todos los movimientos en Kardex

### Requirement: Aborto total y detalle exacto de faltantes ante stock insuficiente
Si uno o más insumos de la receta tienen saldo disponible menor al requerido, el sistema MUST abortar sin modificar ningún saldo, sin crear producción ni movimientos en Kardex, devolviendo HTTP `409 Conflict` con la lista completa `faltantes[]`.

#### Scenario: Falta uno o más insumos al presionar «Preparar»
- **WHEN** al menos un insumo requerido supera su `stock_actual` al invocar `POST /api/producciones/preparar`
- **THEN** el sistema responde HTTP `409 Conflict` indicando cada insumo faltante (`insumoId`, `nombre`, `unidadMedida`, `requerido`, `disponible`, `faltante`) y los saldos permanecen intactos
