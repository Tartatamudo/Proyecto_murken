# Módulo Frontend: `recetas`

## Fuente Única de Verdad
- Lee [openspec/specs/recetas/spec.md](../../../../openspec/specs/recetas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `frontend-dev` con **Gemini 4 Neon — Medium** (**Low** para ajustes visuales menores).

## Territorio Permitido
- Archivos propios: `frontend/src/modules/recetas/{api.ts,types.ts,store.ts,views/,components/,__tests__/}`
- Ruta Vue permitida: `/recetas`.

## Contratos y UX
- Consume `/api/recetas` (más `/api/cervezas?activo=true` e `/api/insumos?activo=true`) via `src/api/client.ts`.
- Editor dinámico de líneas de insumos (sin duplicados, cantidades `> 0`) y rendimiento en litros; botón de acceso directo a «Preparar» en Producción.
- Pruebas requeridas en `__tests__/`: creación/edición de receta con múltiples insumos y validación de duplicados.
