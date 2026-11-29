# Módulo Frontend: `barriles`

## Fuente Única de Verdad
- Lee [openspec/specs/barriles/spec.md](../../../../openspec/specs/barriles/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/barriles/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/barriles`.

## Contratos y UX
- Consume `/api/barriles/stock`, `/api/barriles/embarrilados`, `POST /api/barriles/embarrilar` y `POST /api/barriles/embarrilados/{id}/anular` via `src/api/client.ts`.
- Selector cerrado de capacidad (`20 L`, `30 L`, `50 L`), cálculo en tiempo real de litros requeridos vs. saldo a granel disponible, tabla de barriles llenos e historial con anulación.
- Prohibido incluir barriles vacíos, devoluciones, préstamos, botellas o latas.
- Pruebas requeridas en `__tests__/`: listado de stock de barriles, embarrilado exitoso, error `409` por litros insuficientes y anulación.
