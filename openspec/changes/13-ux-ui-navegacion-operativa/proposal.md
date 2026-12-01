# Proposal: Mejora Integral UX/UI, Navegación Sidebar y Jerarquía Operativa

## Why

Al completar los 11 módulos del ERP, la barra superior actual (`App.vue`) concentra el logo, 11 enlaces planos, el badge de alertas y el indicador de salud dentro de `max-w-5xl`, generando saltos de línea, sobrecarga cognitiva (Ley de Hick) y compresión horizontal en tablas densas. Además, `DashboardView.vue` duplica los 11 accesos del menú empujando las alertas activas hacia abajo, existen inconsistencias de color semántico entre módulos (por ejemplo, alertas en ámbar vs. rojo), decimales rígidos `.000` difíciles de leer (como `40.000 L` frente a `40 L`) y búsquedas sin `debounce` que provocan parpadeo al cargar.

Aplicar un shell de navegación moderno con **sidebar agrupado + topbar delgado**, pirámide invertida en el Dashboard, formato numérico localizado (`es-CL`) y divulgación progresiva en formularios e historiales mejora de inmediato la legibilidad, el escaneo visual y la velocidad operativa sin alterar la lógica de negocio.

## What Changes

- **Fase 1 — Shell global (`App.vue` + layout)**:
  - Reemplazar la navegación plana superior por un **Topbar delgado** (botón colapsar/menú móvil, logo **Murken ERP**, título/contexto de la vista actual, indicador compacto de conexión `Backend`/`BD` con recomprobación y campana de alertas con badge) y un **Sidebar izquierdo agrupado** (`240px`, colapsable a iconos `64px` en desktop y drawer en móvil) con iconos `lucide-vue-next` organizado en 3 bloques para los 11 módulos permitidos (*Visión general*, *Operación diaria* y *Catálogos*).
  - Ampliar el área útil del contenido principal de `max-w-5xl` a `max-w-7xl` para evitar compresión en tablas y grillas.
- **Fase 2 — Jerarquía visual del Dashboard, formato localizado y semántica unificada**:
  - Reestructurar `DashboardView.vue` bajo el principio de pirámide invertida: 4 KPIs clicables, barra compacta de 4 acciones operativas rápidas (eliminando la repetición de las 11 tarjetas de navegación ya cubiertas por el sidebar), sección destacada de **Avisos activos** en el primer pantallazo con barra de nivel (`stockActual / stockMinimo`) y enlace directo *"Comprar"* (`/compras?insumoId=...`), proporción mejorada para **Saldos globales** y etiquetas legibles de origen en **Operaciones recientes**.
  - Introducir utilidades compartidas de presentación en `frontend/src/utils/` (formateo `es-CL` con separador de miles, decimales adaptativos `40 L`, `2,5 kg`, moneda `$30.000`, `tabular-nums`, etiquetas legibles de origen Kardex) y unificar la semántica de colores (`amber-600` solo para CTA primario e ítem activo, `red` para alertas/errores/salidas, `emerald` para OK/UP/entradas, `stone` neutro para badges informativos como `Solo lectura`).
- **Fase 3 — Flujos operativos, estabilidad visual y feedback sin saltos**:
  - Optimizar el layout de las vistas transaccionales (`Compras`, `Ventas`, `Barriles`) en desktop mediante distribución en 2 columnas (`xl:grid-cols-12`: formulario compacto + historial/stock visible sin scroll excesivo) manteniendo `Producción` guiada en torno a «Preparar».
  - Agregar `debounce` (`250ms`) en búsquedas de texto (`Stock`, `Insumos`, `Cervezas`, `Recetas`) y estados de carga tipo *skeleton* sin desmontar la tabla existente cuando ya hay datos (*zero layout shift*).
  - Agregar componente global ligero de notificaciones *Toast* para confirmaciones exitosas y estados vacíos accionables con enlace al paso previo del flujo dentro de los 11 módulos.
- **Confirmación de alcance cerrado**: este cambio modifica exclusivamente la experiencia visual y navegación frontend sobre los **11 módulos permitidos** y **no** introduce rutas ocultas, locales/sucursales, bodegas, lotes, botellas, latas, barriles vacíos/préstamos ni órdenes de producción.

## Capabilities

### New Capabilities

- *(Ninguna — se mejoran el shell y las interfaces de las capacidades existentes bajo `openspec/specs/`)*

### Modified Capabilities

- `dashboard`: Sustituir la navegación plana superior por Sidebar agrupado en 3 bloques + Topbar delgado con logo, salud del backend y campana de alertas; aplicar pirámide invertida (KPIs clicables, 4 acciones rápidas, alertas prioritarias con nivel visual y enlace directo a compra) y formato `es-CL`.
- `stock`: Aplicar `debounce` en búsqueda unificada, skeletons de carga sin desmontaje brusco, semántica uniforme de alertas en rojo y formato `es-CL` legible.
- `insumos`: Unificar badge `En alerta` a semántica roja consistente con `Stock`/`Dashboard`, agregar `debounce` en buscador y formato numérico `es-CL`.
- `kardex`: Centralizar etiquetas legibles de origen y formato `es-CL` con `tabular-nums` en tablas e historial.
- `compras`: Soportar preselección opcional por `?insumoId=` desde alertas del Dashboard, layout desktop en 2 columnas (formulario + historial visible), toast de confirmación y formato `es-CL`.
- `ventas`: Aplicar layout desktop en 2 columnas (formulario + historial visible), toast de confirmación y formato `es-CL` en litros y montos.
- `barriles`: Aplicar layout desktop en 2 columnas (embarrilado + stock/historial visibles), estado vacío guiado hacia Producción, toast de confirmación y formato `es-CL`.
- `produccion`: Mejorar jerarquía del flujo «Preparar» con resumen accionable, estado vacío guiado hacia Recetas, toast de confirmación y formato `es-CL`.

## Impact

- **Frontend global**: `frontend/package.json` (`lucide-vue-next`), `frontend/src/App.vue`, `frontend/src/components/` (Sidebar/Topbar/Toasts/Skeletons si aplica), `frontend/src/utils/` (formateadores `es-CL` y etiquetas Kardex), `frontend/src/stores/toast.ts` (o equivalente) y `frontend/src/router/index.ts` (metadatos de título/grupo para breadcrumb y sidebar).
- **Módulos frontend**: `dashboard`, `stock`, `insumos`, `cervezas`, `recetas`, `compras`, `ventas`, `barriles`, `produccion`, `kardex`, `alertas` y sus pruebas Vitest (`__tests__/`).
- **Backend**: sin cambios en endpoints, DTOs ni esquema de base de datos.
