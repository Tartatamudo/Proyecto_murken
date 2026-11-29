# Módulo Frontend: `insumos`

## Fuente Única de Verdad
- Lee [openspec/specs/insumos/spec.md](../../../../openspec/specs/insumos/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/insumos/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/insumos` (registrar en `src/router/index.ts` y navegación principal).

## Contratos y UX
- Consume `/api/insumos` via `src/api/client.ts`.
- Selector cerrado de unidad de medida (`kg`, `g`, `L`, `mL`, `unidad`); nunca permitir edición directa del stock actual (nace en `0`).
- Al editar `stockMinimo`, refrescar el store compartido de alertas activas.
- Pruebas requeridas en `__tests__/`: listado, creación, validación y toggle de estado.
