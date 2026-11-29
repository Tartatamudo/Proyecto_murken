# Módulo Frontend: `alertas`

## Fuente Única de Verdad
- Lee [openspec/specs/alertas/spec.md](../../../../openspec/specs/alertas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/alertas/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/alertas`.

## Contratos y UX
- Consume `GET /api/alertas` y `GET /api/alertas/resumen` via `src/api/client.ts`.
- El store Pinia `useAlertasStore` expone `totalActivas` para el badge global en `App.vue` y se refresca tras Compras, Producción o cambios de Insumos.
- Pruebas requeridas en `__tests__/`: listado de alertas activas/resueltas y actualización del resumen.
