# Módulo Frontend: `dashboard`

## Fuente Única de Verdad
- Lee [openspec/specs/dashboard/spec.md](../../../../openspec/specs/dashboard/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/dashboard/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/` (cuando se implemente este módulo).

## Contratos y UX
- Consume `GET /api/dashboard` via `src/api/client.ts`.
- Muestra avisos activos, saldos globales (insumos críticos, cervezas en litros, barriles llenos) y operaciones recientes del Kardex.
- Pruebas requeridas en `__tests__/`: renderizado de avisos activos, saldos globales y operaciones recientes.
