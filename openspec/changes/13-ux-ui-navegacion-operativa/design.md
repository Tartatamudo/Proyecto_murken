# Design: Mejora Integral UX/UI, Navegación Sidebar y Jerarquía Operativa

## Context

Ver `proposal.md` para la motivación y prioridades UX/UI. Toda la lógica de negocio y contratos REST del backend permanecen intactos; los cambios se concentran en el shell global (`App.vue`), utilidades compartidas de presentación (`frontend/src/utils/`), componentes transversales (`Sidebar`, `Topbar`, `ToastContainer`), el router (`frontend/src/router/index.ts`) y las vistas de los 11 módulos permitidos en `frontend/src/modules/`.

## Goals / Non-Goals

**Goals:**
- Sustituir la barra superior sobrecargada por un shell Sidebar agrupado (3 bloques para los 11 módulos) + Topbar delgado (`h-14`) + contenedor `max-w-7xl`.
- Aplicar pirámide invertida y escaneo en F en `DashboardView.vue` (KPIs clicables, 4 accesos de acción rápida, alertas activas prioritarias con barra visual de nivel y enlace directo a `/compras?insumoId=...`, mejor proporción de saldos globales).
- Unificar formato numérico (`es-CL` adaptativo, `tabular-nums`), etiquetas legibles de Kardex, semántica de colores y badge neutro de solo lectura en los 11 módulos.
- Mejorar ergonomía en vistas transaccionales (2 columnas en desktop), reducir parpadeo con `debounce` (`250ms`) + carga estable/skeletons, añadir toasts globales y estados vacíos accionables.
- Preservar compatibilidad de `data-testid` existentes y mantener toda la suite Vitest y `vue-tsc` en verde.

**Non-Goals:**
- No agregar rutas nuevas fuera de las 11 rutas canónicas ni modificar endpoints backend.
- No introducir gráficos complejos pesados, modo oscuro completo ni librerías de componentes pesadas (solo `lucide-vue-next` para iconografía ligera).
- No eliminar `HomeView.vue` / `HomeView.spec.ts` si continúan cubiertos en tests.

## Decisions

1. **Shell de aplicación y agrupación en 3 bloques (Ley de Hick + *chunking*)**:
   - *Grupos en Sidebar (`240px` expandido / `64px` colapsado en `lg+`, drawer overlay en `<lg`)*:
     - **Visión general**: `Dashboard` (`/`), `Stock` (`/stock`), `Alertas` (`/alertas` + badge), `Kardex` (`/kardex`)
     - **Operación diaria**: `Compras` (`/compras`), `Producción` (`/produccion`), `Barriles` (`/barriles`), `Ventas` (`/ventas`)
     - **Catálogos**: `Insumos` (`/insumos`), `Cervezas` (`/cervezas`), `Recetas` (`/recetas`)
   - *Topbar (`56px`)*: botón toggle sidebar, marca **Murken ERP** + título dinámico de ruta (leído desde `route.meta.title`), indicador compacto de salud (`app-backend-status`, `app-database-status`, `app-health-refresh` dentro de `system-health-indicator`) y acceso rápido a `/alertas` (`alertas-badge`).
   - *Contenedor principal*: `max-w-7xl mx-auto w-full px-4 sm:px-6 lg:px-8 py-6`.

2. **Iconografía con `lucide-vue-next`**:
   - Paquete ligero tree-shakeable compatible con Vue 3 y Vite (`npm install lucide-vue-next`).
   - Iconos `16px–18px` (`stroke-width="1.75"`) en navegación lateral, KPIs, botones principales, avisos y badges informativos.

3. **Utilidades compartidas de formato y etiquetas (`frontend/src/utils/formatters.ts`)**:
   - `formatCantidad(value, maxDecimals = 3)`: formatea en `Intl.NumberFormat('es-CL', { minimumFractionDigits: 0, maximumFractionDigits: maxDecimals })`, de modo que `40.000` se muestre como `40`, `2.500` como `2,5` y `0.125` como `0,125` (evitando confundir `40.000 L` con cuarenta mil litros).
   - `formatMoneda(value)`: `Intl.NumberFormat('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 2 })` o equivalente legible con `$` y separador de miles, más decimales solo si existen centavos distintos de cero.
   - `formatOrigenKardex(origenTipo)` y `formatItemTipoKardex(itemTipo)`: fuente única reutilizada por `KardexView.vue` y `DashboardView.vue`.

4. **Semántica de colores unificada y estilo de solo lectura**:
   - `amber-600/700` reservado para CTA primario e ítem activo de navegación.
   - `red-*` para cualquier alerta de stock mínimo (`InsumosView`, `StockView`, `AlertasView`, `DashboardView`), errores y salidas/anulaciones.
   - `emerald-*` para estados `OK`, `UP`, stock suficiente y entradas.
   - `stone-*` neutro con icono `Eye`/`Lock` para badge `Solo lectura` (`Dashboard`, `Stock`, `Kardex`, `Alertas`), evitando que compita visualmente con el color ámbar de acciones primarias.

5. **Divulgación progresiva, debounce y toasts (`frontend/src/stores/toast.ts`)**:
   - *Layout 2 columnas en desktop (`xl:grid-cols-12`)* en `ComprasView`, `VentasView` y `BarrilesView` (`xl:col-span-5` formulario / `xl:col-span-7` stock + historial) manteniendo apilamiento limpio en pantallas menores.
   - *Debounce (`250ms`)* mediante helper composable o utilidad simple en los `@input` de búsqueda (`StockView`, `InsumosView`, `CervezasView`, `RecetasView`), limpiando timers en `onUnmounted`.
   - *Skeletons / carga no destructiva*: cuando `items.length > 0` y ocurre una recarga por filtro, mantener visible la tabla con opacidad sutil (`opacity-60`) y mostrar filas skeleton únicamente en la carga inicial vacía.
   - *Toast store*: cola reactiva simple en `frontend/src/stores/toast.ts` con auto-cierre (`4000ms`), preservando además atributos `role="status"` / `data-testid="create-success"` o equivalente donde los tests existentes los verifiquen.

## Risks / Trade-offs

- **Impacto en tests unitarios existentes que verifican `.toFixed(3)` o clases/selectores de `App.vue`** → Al cambiar el formato numérico de `40.000` a `40` / `es-CL` y migrar la navegación al Sidebar, actualizar en paralelo las aserciones de formato en los `.spec.ts` afectados manteniendo intacta la cobertura funcional de cada módulo y `data-testid` clave (`alertas-badge`, `system-health-indicator`, `app-backend-status`, `app-database-status`, `app-health-refresh`).
- **Tests existentes que montan `App.vue` con mocks parciales (`AlertasView.spec.ts`)** → Asegurar que el Sidebar/Topbar funcione limpiamente cuando se monte `App.vue` en tests unitarios sin requerir plugins externos no registrados.
