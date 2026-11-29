# Módulo Frontend: `compras`

## Fuente Única de Verdad
- Lee [openspec/specs/compras/spec.md](../../../../openspec/specs/compras/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/compras/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/compras`.

## Contratos y UX
- Consume `/api/compras` (y `/api/insumos?activo=true` para selector) via `src/api/client.ts`.
- Formulario con cálculo asistido `costoUnitario` ↔ `costoTotal`, historial con filtros y modal/acción de anulación con motivo (`POST /api/compras/{id}/anular`).
- Tras registrar o anular una compra, refrescar el store de alertas activas.
- Pruebas requeridas en `__tests__/`: registro exitoso, anulación y manejo de `409` por stock insuficiente al anular.
