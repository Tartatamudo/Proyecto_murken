# Módulo Frontend: `ventas`

## Fuente Única de Verdad
- Lee [openspec/specs/ventas/spec.md](../../../../openspec/specs/ventas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/ventas/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/ventas`.

## Contratos y UX
- Consume `/api/ventas` (plus `/api/cervezas?activo=true` y `/api/barriles/stock`) via `src/api/client.ts`.
- Selector obligatorio de modalidad: **A granel (litros)** o **Barriles llenos (`20 / 30 / 50 L`)**, con cálculo asistido `precioUnitario` ↔ `precioTotal`.
- Muestra error claro cuando el backend devuelve `409` por falta de litros o barriles; soporta anulación con motivo (`POST /api/ventas/{id}/anular`).
- Pruebas requeridas en `__tests__/`: venta a granel, venta en barril, error `409` por stock insuficiente y anulación.
