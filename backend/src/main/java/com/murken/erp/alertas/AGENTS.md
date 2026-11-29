# Módulo Backend: `alertas`

## Fuente Única de Verdad
- Lee [openspec/specs/alertas/spec.md](../../../../../../../openspec/specs/alertas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High**.

## Territorio Permitido
- Código: `com.murken.erp.alertas.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/alertas/`

## Reglas de Aislamiento y Dominio
- **Tabla propia**: `alertas_stock`.
- **Consume**: lectura de saldos/mínimos desde `InsumoService`.
- **Expone**: `AlertaService.evaluarInsumo(insumoId)`, `listarActivas()`, `contarActivas()`.
- **Endpoints**: `GET /api/alertas`, `GET /api/alertas/resumen` (solo lectura hacia cliente; ciclo de vida 100% automático).
- **Invariantes**: máximo 1 alerta `ACTIVA` por `insumo_id` (`activa_insumo_id` único); activa cuando `stock_actual <= stock_minimo` y resuelta cuando `stock_actual > stock_minimo`.
