# Módulo Frontend: `kardex`

## Fuente Única de Verdad
- Lee [openspec/specs/kardex/spec.md](../../../../openspec/specs/kardex/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/kardex/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/kardex`.

## Contratos y UX
- Consume `GET /api/kardex` (paginado y filtrable) via `src/api/client.ts`.
- Filtros por `itemTipo` (`INSUMO | CERVEZA | BARRIL`), `tipoMovimiento` (`ENTRADA | SALIDA`), `origenTipo` y rango de fechas, mostrando cantidad y saldo resultante.
- Pruebas requeridas en `__tests__/`: renderizado paginado y aplicación de filtros.
