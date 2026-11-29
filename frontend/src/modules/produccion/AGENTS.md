# Módulo Frontend: `produccion`

## Fuente Única de Verdad
- Lee [openspec/specs/produccion/spec.md](../../../../openspec/specs/produccion/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/produccion/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/produccion`.

## Contratos y UX
- Consume `/api/producciones` (`/previsualizar/{recetaId}` y `POST /api/producciones/preparar`) via `src/api/client.ts`.
- Botón principal **«Preparar»** desde la receta: si el backend responde `409`, renderizar tabla clara con cada insumo faltante (`requerido`, `disponible`, `faltante`); si responde `201`, actualizar historial y store de alertas activas.
- Pruebas requeridas en `__tests__/`: preparación exitosa y renderizado detallado de faltantes en respuesta `409`.
