# Tasks — Mejora Integral UX/UI, Navegación Sidebar y Jerarquía Operativa (`13-ux-ui-navegacion-operativa`)

## 1. Fase 1 — Shell Global: Sidebar Agrupado, Topbar Delgado e Iconografía

- [x] 1.1 Instalar `lucide-vue-next` en `frontend/` y agregar metadatos (`title`, `group`) a las 11 rutas permitidas en `frontend/src/router/index.ts`, verificando compilación con `npm run type-check`.
- [x] 1.2 Implementar el shell de navegación en `frontend/src/App.vue` (y componentes de layout en `frontend/src/components/` si aplica) con Topbar delgado (`h-14`, toggle de sidebar, logo **Murken ERP**, título de sección activa, indicador compacto de salud `Backend`/`BD` + botón `↻` y acceso rápido de campana con `alertas-badge`), Sidebar lateral agrupado en 3 bloques (*Visión general*, *Operación diaria*, *Catálogos*) colapsable en escritorio y drawer en móvil, y área principal ampliada a `max-w-7xl`, verificando tests en Vitest.

## 2. Fase 2 — Pirámide Invertida en Dashboard, Formato `es-CL` y Semántica de Color

- [x] 2.1 Crear `frontend/src/utils/formatters.ts` con formateo numérico localizado `es-CL` adaptativo (`formatCantidad`, `formatMoneda` con `tabular-nums`, sin `.000` innecesarios como `40 L`) y mapa legible compartido de `origenTipo`/`itemTipo` de Kardex, verificando pruebas unitarias en Vitest.
- [x] 2.2 Rediseñar `DashboardView.vue` aplicando pirámide invertida: 4 tarjetas KPI clicables, barra compacta de 4 acciones operativas rápidas (eliminando la repetición de las 11 tarjetas de módulos), sección prioritaria de **Avisos activos** con barra de nivel (`stockActual / stockMinimo`) y botón directo *"Comprar"* (`/compras?insumoId=...`), proporción mejorada para **Saldos globales**, badge discreto de solo lectura y etiquetas legibles en Operaciones recientes, verificando `DashboardView.spec.ts`.
- [x] 2.3 Aplicar `formatters.ts`, `tabular-nums`, badge discreto neutro para `Solo lectura` y semántica unificada de color (rojo para `En alerta`, verde para `OK`/`ENTRADA`, ámbar reservado para CTA primario) en `StockView.vue`, `InsumosView.vue`, `AlertasView.vue`, `CervezasView.vue`, `RecetasView.vue` y `KardexView.vue`, verificando sus tests en Vitest.

## 3. Fase 3 — Flujos Operativos en 2 Columnas, Debounce, Skeletons y Toasts

- [x] 3.1 Crear store ligero de notificaciones `frontend/src/stores/toast.ts` y componente `ToastContainer` integrado en `App.vue`, además de utilidades de `debounce` (`250ms`) y estados de carga tipo *skeleton* sin desmontar tablas ya cargadas en `StockView.vue`, `InsumosView.vue`, `CervezasView.vue` y `RecetasView.vue`, verificando tests en Vitest.
- [x] 3.2 Optimizar `ComprasView.vue`, `VentasView.vue`, `BarrilesView.vue` y `ProduccionView.vue` con disposición desktop en 2 columnas (`xl:grid-cols-12`) en las vistas transaccionales, soporte `?insumoId=` en `/compras`, flujo guiado destacado de «Preparar» en Producción, confirmaciones vía toast y estados vacíos accionables dentro de los 11 módulos (Barriles → `/produccion`, Producción → `/recetas`, Recetas → `/insumos` y `/cervezas`), verificando todos los `.spec.ts` correspondientes.

## 4. Fase 4 — Verificación Integral Frontend, Backend y QA

- [x] 4.1 Ejecutar `cd frontend && npm run type-check && npx vitest run && npm run build` y `cd backend && .\mvnw.cmd test`, auditando cumplimiento estricto de los 11 módulos y ausencia de regresiones en `openspec/changes/13-ux-ui-navegacion-operativa/`.
