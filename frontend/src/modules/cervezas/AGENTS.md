# Módulo Frontend: `cervezas`

## Fuente Única de Verdad
- Lee [openspec/specs/cervezas/spec.md](../../../../openspec/specs/cervezas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/cervezas/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/cervezas`.

## Contratos y UX
- Consume `/api/cervezas` via `src/api/client.ts`.
- Muestra catálogo a granel en litros (saldo inicial `0`, solo lectura). Prohibido incluir botellas o latas.
- Pruebas requeridas en `__tests__/`: listado, creación/edición y manejo de error `409` por nombre duplicado.
