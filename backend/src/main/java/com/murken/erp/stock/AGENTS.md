# Módulo Backend: `stock`

## Fuente Única de Verdad
- Lee [openspec/specs/stock/spec.md](../../../../../../../openspec/specs/stock/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — Medium**.

## Territorio Permitido
- Código: `com.murken.erp.stock.{service,dto,web}`
- Tests: `src/test/java/com/murken/erp/stock/`

## Reglas de Aislamiento y Dominio
- **Tablas propias**: ninguna (solo lectura).
- **Consume**: `InsumoService`, `CervezaService`, `BarrilService`.
- **Expone**: `StockService` (para `dashboard`).
- **Endpoints**: `GET /api/stock`, `GET /api/stock/insumos`, `GET /api/stock/cervezas`, `GET /api/stock/barriles`.
- **Invariantes**: único stock global; prohibido filtrar o particionar por locales, bodegas o lotes.
