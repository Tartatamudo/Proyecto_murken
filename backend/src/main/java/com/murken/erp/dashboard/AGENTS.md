# Módulo Backend: `dashboard`

## Fuente Única de Verdad
- Lee [openspec/specs/dashboard/spec.md](../../../../../../../openspec/specs/dashboard/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High** (agregador consolidado de alertas, saldos globales y Kardex).

## Territorio Permitido
- Código: `com.murken.erp.dashboard.{service,dto,web}`
- Tests: `src/test/java/com/murken/erp/dashboard/`

## Reglas de Aislamiento y Dominio
- **Tablas propias**: ninguna (solo lectura).
- **Consume**: `AlertaService`, `StockService`, `KardexService`.
- **Endpoints**: `GET /api/dashboard`.
- **Invariantes**: expone únicamente avisos activos, saldos globales (insumos, cervezas a granel, barriles llenos) y operaciones recientes del Kardex.
