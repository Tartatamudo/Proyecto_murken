# Módulo Backend: `compras`

## Fuente Única de Verdad
- Lee [openspec/specs/compras/spec.md](../../../../../../../openspec/specs/compras/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High** (lógica `@Transactional` con Kardex, alertas y anulación).

## Territorio Permitido
- Código: `com.murken.erp.compras.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/compras/`

## Reglas de Aislamiento y Dominio
- **Tabla propia**: `compras`.
- **Consume** (dentro de la misma `@Transactional`): `InsumoService`, `KardexService`, `AlertaService`.
- **Prohibido**: acceder directamente a `InsumoRepository`, `KardexRepository` o `AlertaRepository`.
- **Endpoints**: `GET /api/compras`, `GET /api/compras/{id}`, `POST /api/compras`, `POST /api/compras/{id}/anular`.
- **Invariantes**: registra `costo_unitario` y `costo_total`; al anular valida que `stock_actual >= cantidad` para evitar saldo negativo y registra `SALIDA` (`ANULACION_COMPRA`) en Kardex + reevalúa alerta.
