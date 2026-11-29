# Módulo Frontend: `stock`

## Fuente Única de Verdad
- Lee [openspec/specs/stock/spec.md](../../../../openspec/specs/stock/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/stock/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/stock`.

## Contratos y UX
- Consume `/api/stock`, `/api/stock/insumos`, `/api/stock/cervezas`, `/api/stock/barriles` via `src/api/client.ts`.
- Muestra el único stock global dividido en Insumos (con filtro «Solo en alerta»), Cervezas a granel (litros) y Barriles llenos (`20/30/50 L`).
- Pruebas requeridas en `__tests__/`: renderizado de las tres secciones de stock global y filtro por alerta.
