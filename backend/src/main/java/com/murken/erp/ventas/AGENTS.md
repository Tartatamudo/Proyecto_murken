# Módulo Backend: `ventas`

## Fuente Única de Verdad
- Lee [openspec/specs/ventas/spec.md](../../../../../../../openspec/specs/ventas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High** (lógica `@Transactional` para ventas `GRANEL` y `BARRIL`, Kardex y anulación).

## Territorio Permitido
- Código: `com.murken.erp.ventas.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/ventas/`

## Reglas de Aislamiento y Dominio
- **Tabla propia**: `ventas`.
- **Consume** (dentro de la misma `@Transactional`): `CervezaService` (cuando `tipo_venta = GRANEL`), `BarrilService` (cuando `tipo_venta = BARRIL`), `KardexService`.
- **Prohibido**: importar repositorios de `cervezas`, `barriles` o `kardex`.
- **Endpoints**: `GET /api/ventas`, `GET /api/ventas/{id}`, `POST /api/ventas`, `POST /api/ventas/{id}/anular`.
- **Invariantes**: soporta `GRANEL` (litros) y `BARRIL` (`20 | 30 | 50 L`), guardando `precio_unitario` y `precio_total`; devuelve `409 Conflict` si falta stock; al anular devuelve stock y registra `ANULACION_VENTA` en Kardex.
