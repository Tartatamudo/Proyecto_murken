# Módulo Backend: `kardex`

## Fuente Única de Verdad
- Lee [openspec/specs/kardex/spec.md](../../../../../../../openspec/specs/kardex/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High**.

## Territorio Permitido
- Código: `com.murken.erp.kardex.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/kardex/`

## Reglas de Aislamiento y Dominio
- **Tabla propia**: `kardex_movimientos` (bitácora inmutable; nunca `UPDATE` ni `DELETE`).
- **Expone**: `KardexService` (`registrarEntrada*`, `registrarSalida*` para Insumo, Cerveza y Barril; `listarRecientes` para `dashboard`).
- **Endpoints**: `GET /api/kardex` (solo lectura paginada).
- **Invariantes**: constraint XOR estricto (`INSUMO`, `CERVEZA` o `BARRIL`); `origen_tipo` limitado a `COMPRA`, `ANULACION_COMPRA`, `VENTA`, `ANULACION_VENTA`, `PRODUCCION`, `EMBARRILADO`, `ANULACION_EMBARRILADO`.
