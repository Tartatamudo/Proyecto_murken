# Reglas Frontend — Murken ERP (`murken_def/frontend`)

Stack: **Vue 3.5**, **TypeScript estricto**, **Vite**, **Tailwind CSS v4**, **Pinia**, **Vue Router**, **Vitest**.

## 1. Comunicación HTTP

- Todas las llamadas HTTP pasan exclusivamente por **`src/api/client.ts`**.
- `client.ts` gestiona cancelación con **`AbortController`**, respuestas **`204 No Content`** de forma segura y errores de red / `ProblemDetail` (RFC 7807).
- Prohibido usar `fetch` directo o clientes HTTP paralelos desde vistas, componentes o stores.

## 2. TypeScript, Plantillas y Estado Pinia

- Prohibido `any` y `@ts-ignore` (usar tipos explícitos, `unknown` + narrowing cuando corresponda).
- Prohibido `v-html` en cualquier plantilla Vue.
- Prohibido mutar directamente el estado de otro store Pinia; comunicarse mediante acciones públicas.
- En handlers de envío/formularios, aplicar guard contra doble envío: **`if (store.saving) return`**.
- Mantener la búsqueda/paginación sincronizada con **`store.filters`**.

## 3. Fechas, Rutas y Accesibilidad

- Formatear y calcular fechas locales usando la zona horaria **`America/Santiago`**.
- **Prohibido** usar `.toISOString().slice(0, 10)` (o `.slice(0, 10)` sobre timestamps UTC) para fechas operativas locales.
- Todas las rutas de módulos en Vue Router deben usar carga diferida (**lazy routes**: `() => import(...)`).
- Los modales deben ser accesibles: cierre con tecla **`Escape`**, atributos ARIA apropiados y gestión/retorno de foco.

## 4. Verificación Obligatoria

Antes de cerrar cambios en `frontend/`:
- `npm run type-check`
- `npx vitest run`
- `npm run build`
