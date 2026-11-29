# Módulo Backend: `barriles`

## Fuente Única de Verdad
- Lee [openspec/specs/barriles/spec.md](../../../../../../../openspec/specs/barriles/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High** (embarrilado atómico desde granel, Kardex y anulación).

## Territorio Permitido
- Código: `com.murken.erp.barriles.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/barriles/`

## Reglas de Aislamiento y Dominio
- **Tablas propias**: `barriles_stock`, `embarrilados`.
- **Consume**: `CervezaService`, `KardexService`.
- **Expone**: `BarrilService` (lectura de stock de barriles llenos, `descontarBarrilesLlenos` y `devolverBarrilesLlenos` con `FOR UPDATE` para `ventas`).
- **Endpoints**: `GET /api/barriles/stock`, `GET /api/barriles/embarrilados`, `POST /api/barriles/embarrilar`, `POST /api/barriles/embarrilados/{id}/anular`.
- **Invariantes**: únicamente barriles llenos en capacidades cerradas `20`, `30`, `50` L; prohibido agregar barriles vacíos, préstamos a clientes, series individuales o botellas/latas.
