# Spec Canónica — `dashboard`

## Purpose

Consolida en la pantalla principal del ERP los avisos activos de stock mínimo, los saldos globales (insumos, cervezas a granel y barriles llenos) y las operaciones recientes registradas en Kardex.

## Requirements

### Requirement: Consolidación de avisos, saldos y operaciones recientes
El módulo `dashboard` SHALL exponer `GET /api/dashboard?limiteOperaciones=` agregando en modo solo lectura los datos provenientes de `AlertaService`, `StockService` y `KardexService`.

#### Scenario: Consulta del resumen operativo principal
- **WHEN** el cliente solicita `GET /api/dashboard?limiteOperaciones=10`
- **THEN** el sistema responde HTTP `200 OK` con `totalAlertasActivas`, `alertasActivas[]`, `saldos` (`insumos`, `cervezas`, `barriles`) y `operacionesRecientes[]`

### Requirement: Presentación operativa en ruta raíz
La aplicación SHALL mostrar en la ruta `/` (`DashboardView`) los avisos activos destacados, el resumen de saldos globales y las últimas operaciones del Kardex con enlaces directos a los 11 módulos permitidos.

#### Scenario: Visibilidad inmediata de alerta activa en el Dashboard
- **WHEN** existe al menos una alerta activa al cargar `/`
- **THEN** el Dashboard destaca el listado de insumos bajo mínimo junto a los saldos globales y movimientos recientes

### Requirement: Límite acotado de operaciones recientes en Dashboard
El endpoint `GET /api/dashboard` SHALL aceptar `limiteOperaciones` (por defecto `10`, validado entre `1` y `50`) devolviendo las últimas entradas/salidas del Kardex ordenadas cronológicamente en orden descendente.

#### Scenario: Respeto del límite de operaciones recientes
- **WHEN** se consulta `GET /api/dashboard?limiteOperaciones=5` y existen más de 5 movimientos en Kardex
- **THEN** el campo `operacionesRecientes` contiene exactamente los 5 movimientos más recientes

### Requirement: Actualización sincronizada del estado de alertas y saldos en `/`
La vista `DashboardView.vue` SHALL cargar `GET /api/dashboard` al montarse, sincronizar `useAlertasStore` y permitir recargar manualmente los datos sin perder la navegación de los 11 módulos.

#### Scenario: Recarga manual de datos en Dashboard
- **WHEN** el usuario hace clic en «Actualizar» en `/`
- **THEN** el Dashboard vuelve a consultar `GET /api/dashboard` y muestra los valores actualizados

### Requirement: Instantánea única en lectura consolidada del Dashboard
`DashboardService` SHALL ejecutar la consolidación de alertas activas, saldos globales y operaciones recientes bajo aislamiento transaccional `REPEATABLE_READ` de solo lectura para mantener coherencia entre contadores, saldos y movimientos del Kardex frente a escrituras concurrentes.

#### Scenario: Coherencia entre saldos y operaciones recientes bajo concurrencia
- **WHEN** se consulta `GET /api/dashboard` de forma concurrente con una compra, producción, embarrilado o venta que confirma durante la lectura
- **THEN** `alertasActivas`, `saldos` y `operacionesRecientes` reflejan exactamente la misma instantánea confirmada de base de datos

### Requirement: Sidebar lateral agrupado para los 11 módulos permitidos
La aplicación SHALL organizar la navegación global de los 11 módulos permitidos en un Sidebar lateral colapsable en escritorio y accesible como panel deslizable en móvil, agrupado en tres bloques funcionales (*Resumen*, *Día a día* y *Productos y recetas*).

#### Scenario: Navegación completa a los 11 módulos desde Sidebar agrupado
- **WHEN** el usuario navega por el Sidebar en escritorio o móvil
- **THEN** visualiza únicamente los 11 módulos agrupados en *Resumen* (Inicio, Inventario, Alertas, Movimientos), *Día a día* (Compras, Producción, Barriles, Ventas) y *Productos y recetas* (Insumos, Cervezas, Recetas)

### Requirement: Barra superior delgada con contexto y alertas
La aplicación SHALL mantener una barra superior delgada con el botón de menú/colapso, logo de la marca (Murken), título de la vista activa y acceso rápido de alertas con badge numérico.

#### Scenario: Barra superior sin desbordamiento horizontal ni enlaces duplicados
- **WHEN** el usuario abre cualquier ruta del ERP en escritorio o móvil
- **THEN** la barra superior permanece limpia en una sola línea sin repetir los 11 enlaces del Sidebar y mantiene visible el contador global de alertas

### Requirement: Jerarquía visual de pirámide invertida en Dashboard
La vista / (DashboardView.vue) SHALL priorizar los KPIs accionables clicables y una barra compacta de cuatro accesos operativos rápidos (*Registrar compra*, *Preparar cerveza*, *Embarrilar*, *Registrar venta*), presentar los avisos activos de stock mínimo inmediatamente visibles con nivel visual (stockActual / stockMinimo) y enlace directo a comprar el insumo, y evitar duplicar la lista completa de 11 módulos del Sidebar.

#### Scenario: Acceso directo a compra desde un aviso activo en /
- **WHEN** existe un insumo en alerta activa en / y el usuario hace clic en su acción directa de compra
- **THEN** la aplicación navega a /compras preseleccionando el insumo correspondiente para facilitar su reposición inmediata

### Requirement: Cliente HTTP endurecido, lazy routes y ruta 404
El cliente `src/api/client.ts` SHALL preservar `Accept`/`Content-Type` ante `init.headers`, manejar `204`/cuerpo vacío/JSON inválido sin `SyntaxError`, soportar `AbortController`/timeout y normalizar fallos de red a `ApiError`; `src/router/index.ts` SHALL cargar las 11 vistas con lazy loading y ofrecer ruta catch-all `404`.

#### Scenario: Respuesta 204 o error de red en cliente HTTP
- **WHEN** `apiRequest` recibe HTTP `204 No Content` o un fallo de red (`TypeError`)
- **THEN** devuelve `undefined` en `204` o lanza `ApiError` legible en español sin `SyntaxError`

### Requirement: Sincronización desacoplada con Alertas y accesibilidad global
`dashboard/store.ts` SHALL sincronizar alertas mediante acción explícita en `alertas/store.ts` (sin mutar estado ajeno), `AppTopbar.vue` SHALL reflejar `:aria-expanded` correcto en móvil y escritorio, y `ToastContainer.vue` SHALL ajustarse a pantallas menores a `400px`.

#### Scenario: Toggle de menú en móvil con aria-expanded coherente
- **WHEN** el usuario alterna el menú lateral en viewport móvil
- **THEN** el botón de `AppTopbar.vue` actualiza `aria-expanded` según `mobileMenuOpen`

### Requirement: Seguridad HTTP base, CORS saneado y manejo global de 409 Conflict
La API SHALL proteger `/api/**` mediante autenticación HTTP Basic stateless manteniendo `/api/health`, `/actuator/health` y `OPTIONS` públicos, aplicar `.trim()` en orígenes CORS sin exponer `DELETE`, y traducir `DataIntegrityViolationException` a HTTP `409 Conflict`.

#### Scenario: Acceso sin credenciales a endpoint protegido vs salud pública
- **WHEN** un cliente sin credenciales invoca `GET /api/dashboard` y `GET /api/health`
- **THEN** `/api/dashboard` responde HTTP `401 Unauthorized` y `/api/health` responde HTTP `200 OK`

### Requirement: Consolidación del Dashboard sin lecturas redundantes de catálogos
`DashboardService.obtenerResumen()` SHALL evitar *full-table scans* redundantes al componer `alertasActivas`, `saldos` y `operacionesRecientes`, manteniendo el aislamiento transaccional `REPEATABLE_READ` de solo lectura y la misma estructura de respuesta.

#### Scenario: Resumen consistente del Dashboard reutilizando saldos ya cargados
- **WHEN** el cliente consulta `GET /api/dashboard?limiteOperaciones=10`
- **THEN** el sistema devuelve `totalAlertasActivas`, `alertasActivas`, `saldos` y `operacionesRecientes` bajo una instantánea consistente sin consultar repetidamente las tablas completas de insumos, cervezas y barriles

### Requirement: Versión dinámica en health check y manejo global RFC 7807
`GET /api/health` SHALL reportar la versión de compilación desde `BuildProperties` (con fallback configurable `${app.version}`) sin hardcodear la versión en código, y `GlobalExceptionHandler` SHALL responder en formato `ProblemDetail` RFC 7807 para errores transversales incluyendo fallback `500 Internal Server Error` sin exponer stacktraces ni secretos.

#### Scenario: Respuesta de salud con versión configurada o de compilación
- **WHEN** el cliente consulta `GET /api/health`
- **THEN** la respuesta incluye el campo `version` proveniente de `BuildProperties` o de la propiedad `app.version`

#### Scenario: Error inesperado traducido a ProblemDetail 500
- **WHEN** ocurre una excepción no controlada en un controlador REST
- **THEN** `GlobalExceptionHandler` registra el error en `SLF4J` y responde HTTP `500 Internal Server Error` en formato `ProblemDetail` sin filtrar detalles internos ni credenciales
